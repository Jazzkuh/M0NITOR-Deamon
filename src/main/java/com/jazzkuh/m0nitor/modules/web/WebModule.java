package com.jazzkuh.m0nitor.modules.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.objects.Module;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.modules.web.server.WebServer;
import com.jazzkuh.modulemanager.generic.GenericModule;
import com.jazzkuh.modulemanager.generic.GenericModuleManager;
import lombok.Getter;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.api.WriteCallback;
import spark.Request;
import spark.Response;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class WebModule extends GenericModule {

    @Getter
    private final Set<Session> sessions = ConcurrentHashMap.newKeySet();

    @Getter
    private final Set<Session> busySessions = ConcurrentHashMap.newKeySet();

    private final ScheduledExecutorService broadcastScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "web-broadcast");
        thread.setDaemon(true);
        return thread;
    });

    private final AtomicBoolean broadcastQueued = new AtomicBoolean(false);

    private AuronModule auronModule;

    public WebModule(GenericModuleManager owningManager, AuronModule auronModule) {
        super(owningManager);
    }

    @Override
    public void onLoad() {
        this.auronModule = this.getOwningManager().get(AuronModule.class);
    }

    @Override
    public void onEnable() {
        if (Deamon.getDefaultConfiguration().getWebApiKey().isBlank()) {
            this.getLogger().warn("No web API key configured, set web.api-key in config.yml to use the API");
        }

        new WebServer(this, Deamon.getDefaultConfiguration().getWebPort());
    }

    @Override
    public void onDisable() {
        this.broadcastScheduler.shutdownNow();
    }

    public JsonObject getJson() {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("success", true);

        JsonArray faders = new JsonArray();
        for (int i = 1; i <= 10; i++) {
            JsonObject faderObject = new JsonObject();
            Module module = this.auronModule.getModules().get(i);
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
        for (String key : this.auronModule.getMeteringValues().keySet()) {
            meteringValues.addProperty(key, this.auronModule.getMeteringValues().get(key));
        }

        if (this.auronModule.getMeteringValues().isEmpty()) {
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

        jsonObject.addProperty("microphone_on", this.auronModule.getMicrophoneOn() != -1);

        SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm:ss");
        jsonObject.addProperty("time", dateFormat.format(new Date()));

        dateFormat.setTimeZone(TimeZone.getTimeZone("Etc/GMT+0"));
        jsonObject.addProperty("microphone_on_since", this.auronModule.getMicrophoneOn());

        Date elapsed = new Date(System.currentTimeMillis() - this.auronModule.getMicrophoneOn());
        jsonObject.addProperty("microphone_on_time", dateFormat.format(elapsed));

        jsonObject.addProperty("on_air", this.auronModule.getModules().values().stream().anyMatch(Module::isActive));
        jsonObject.addProperty("auto_cue_crm", false);
        jsonObject.addProperty("auto_cue_announcer", false);
        jsonObject.addProperty("cue_enabled", false);
        jsonObject.addProperty("cue_aux", false);
        jsonObject.addProperty("cue_air", false);

        jsonObject.add("spotify", this.auronModule.getSpotifyJson());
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
                this.getLogger().warn("Failed to broadcast state: {}", exception.getMessage());
            }
        }, 50, TimeUnit.MILLISECONDS);
    }

    public void sendToSocket(JsonObject jsonObject) {
        String message = jsonObject.toString();
        for (Session session : this.sessions) {
            if (!session.isOpen()) {
                this.sessions.remove(session);
                this.busySessions.remove(session);
                continue;
            }

            if (!this.busySessions.add(session)) continue;

            try {
                session.getRemote().sendString(message, new WriteCallback() {
                    @Override
                    public void writeSuccess() {
                        WebModule.this.busySessions.remove(session);
                    }

                    @Override
                    public void writeFailed(Throwable throwable) {
                        WebModule.this.sessions.remove(session);
                        WebModule.this.busySessions.remove(session);
                    }
                });
            } catch (Exception exception) {
                this.sessions.remove(session);
                this.busySessions.remove(session);
            }
        }
    }

    public boolean authorized(Request request, Response response) {
        String apiKey = request.headers("X-API-Key");
        String configuredApiKey = Deamon.getDefaultConfiguration().getWebApiKey();

        if (apiKey == null || configuredApiKey.isBlank() || !apiKey.equals(configuredApiKey)) {
            response.body(this.getError("You are not authorized to access this route.").toString());
            return false;
        }

        return true;
    }

    public JsonObject getError(String message) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("success", false);
        jsonObject.addProperty("message", message);
        return jsonObject;
    }

    public JsonObject getSuccess(String message) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("success", true);
        jsonObject.addProperty("message", message);
        return jsonObject;
    }
}
