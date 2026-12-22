package com.jazzkuh.m0nitor.modules.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.Module;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.modules.web.server.WebServer;
import com.jazzkuh.m0nitor.utils.FileUtils;
import com.jazzkuh.modulemanager.generic.GenericModule;
import com.jazzkuh.modulemanager.generic.GenericModuleManager;
import lombok.Getter;
import lombok.SneakyThrows;
import org.eclipse.jetty.websocket.api.Session;
import spark.Request;
import spark.Response;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class WebModule extends GenericModule {
    @Getter
    private final Set<Session> sessions = ConcurrentHashMap.newKeySet();

    private final ScheduledExecutorService broadcastScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "web-broadcast");
        thread.setDaemon(true);
        return thread;
    });

    private final AtomicBoolean broadcastQueued = new AtomicBoolean(false);

    private String apiKey;

    @Getter
    private WebServer webServer;

    private AuronModule auronModule;

    public WebModule(GenericModuleManager owningManager, AuronModule auronModule) {
        super(owningManager);
    }

    @Override
    public void onEnable() {
        this.auronModule = getOwningManager().get(AuronModule.class);
        this.webServer = new WebServer(this, 8082);
    }

    @Override
    public void onDisable() {
        this.broadcastScheduler.shutdownNow();
        Deamon.getLogger().info("WebModule disabled");
    }

    public JsonObject getJson() {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("success", true);

        JsonArray faders = new JsonArray();
        for (int i = 1; i <= 10; i++) {
            JsonObject faderObject = new JsonObject();
            Module module = auronModule.getModules().get(i);
            faderObject.addProperty("name", module.getName());
            faderObject.addProperty("channel_id", module.getChannelId());
            faderObject.addProperty("fader_active", module.isFaderActive());
            faderObject.addProperty("channel_on", module.isActive());
            faderObject.addProperty("cue_active", module.isCue());
            faderObject.addProperty("fader_level", module.getFaderLevel());
            faderObject.addProperty("left", module.getLeft());
            faderObject.addProperty("right", module.getRight());
            faders.add(faderObject);
        }
        jsonObject.add("faders", faders);

        JsonObject meteringValues = new JsonObject();
        for (String key : auronModule.getMeteringValues().keySet()) {
            double value = auronModule.getMeteringValues().get(key);
            meteringValues.addProperty(key, value);
        }

        if (auronModule.getMeteringValues().isEmpty()) {
            meteringValues.addProperty("program_left", 0);
            meteringValues.addProperty("program_right", 0);
            meteringValues.addProperty("phones_left", 0);
            meteringValues.addProperty("phones_right", 0);
            meteringValues.addProperty("crm_left", 0);
            meteringValues.addProperty("crm_right", 0);
            meteringValues.addProperty("aux_left", 0);
            meteringValues.addProperty("aux_right", 0);
            meteringValues.addProperty("master_left", 0);
            meteringValues.addProperty("master_right", 0);
            meteringValues.addProperty("sub_left", 0);
            meteringValues.addProperty("sub_right", 0);
            meteringValues.addProperty("studio_left", 0);
            meteringValues.addProperty("studio_right", 0);
            meteringValues.addProperty("vt_left", 0);
            meteringValues.addProperty("vt_right", 0);
        }
        jsonObject.add("metering", meteringValues);

        jsonObject.addProperty("microphone_on", auronModule.getMicrophoneOn() != -1);

        SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("HH:mm:ss");
        jsonObject.addProperty("time", dateFormat.format(new Date()));

        dateFormat.setTimeZone(TimeZone.getTimeZone("Etc/GMT+0"));
        jsonObject.addProperty("microphone_on_since", auronModule.getMicrophoneOn());

        Date elapsed = new Date(System.currentTimeMillis() - auronModule.getMicrophoneOn());
        jsonObject.addProperty("microphone_on_time", dateFormat.format(elapsed));

        jsonObject.addProperty("on_air", auronModule.getModules().values().stream().anyMatch(Module::isActive));
        jsonObject.addProperty("auto_cue_crm", auronModule.isAutoCueCrm());
        jsonObject.addProperty("auto_cue_announcer", auronModule.isAutoCueAnnouncer());
        jsonObject.addProperty("cue_enabled", auronModule.isCueAux());
        jsonObject.addProperty("cue_aux", auronModule.isCueAux());
        jsonObject.addProperty("cue_air", auronModule.isCueAir());

        jsonObject.add("spotify", auronModule.getSpotifyJson());
        return jsonObject;
    }

    public void queueBroadcast() {
        if (this.sessions.isEmpty()) return;
        if (!this.broadcastQueued.compareAndSet(false, true)) return;

        this.broadcastScheduler.schedule(() -> {
            this.broadcastQueued.set(false);
            try {
                this.sendToSocket(this.getJson());
            } catch (Exception exception) {
                Deamon.getLogger().warn("Failed to broadcast state: " + exception.getMessage());
            }
        }, 50, TimeUnit.MILLISECONDS);
    }

    public void sendToSocket(JsonObject jsonObject) {
        String message = jsonObject.toString();
        for (Session session : this.sessions) {
            if (!session.isOpen()) {
                this.sessions.remove(session);
                continue;
            }

            try {
                session.getRemote().sendString(message);
            } catch (Exception exception) {
                this.sessions.remove(session);
            }
        }
    }

    @SneakyThrows
    public boolean authorized(Request request, Response response) {
        String apiKey = request.headers("X-API-Key");

        if (this.apiKey == null) {
            this.apiKey = FileUtils.readFileFromResources("api-key.txt");
        }

        if (apiKey == null || !apiKey.equals(this.apiKey)) {
            JsonObject object = new JsonObject();
            object.addProperty("success", false);
            object.addProperty("message", "You are not authorized to access this route.");
            response.body(object.toString());
            return false;
        }

        return true;
    }
}
