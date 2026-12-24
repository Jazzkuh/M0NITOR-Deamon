package com.jazzkuh.m0nitor.modules.auron;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.enums.ModuleSource;
import com.jazzkuh.m0nitor.framework.auron.objects.Module;
import com.jazzkuh.m0nitor.framework.auron.triggers.ButtonTrigger;
import com.jazzkuh.m0nitor.modules.auron.registry.ButtonTriggerRegistry;
import com.jazzkuh.m0nitor.modules.auron.socket.AuronSocket;
import com.jazzkuh.m0nitor.modules.auron.tasks.LightEffectTask;
import com.jazzkuh.m0nitor.modules.auron.tasks.PartyModeTask;
import com.jazzkuh.m0nitor.modules.hue.HueModule;
import com.jazzkuh.m0nitor.modules.lighting.LightingModule;
import com.jazzkuh.m0nitor.modules.music.MusicModule;
import com.jazzkuh.m0nitor.modules.web.WebModule;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.modulemanager.generic.GenericModule;
import com.jazzkuh.modulemanager.generic.GenericModuleManager;
import de.labystudio.spotifyapi.SpotifyAPI;
import de.labystudio.spotifyapi.model.Track;
import lombok.Getter;
import lombok.Setter;

import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Getter
public final class AuronModule extends GenericModule {

    private final Map<Integer, Module> modules = new HashMap<>();
    private final List<String> enabledButtons = new ArrayList<>();

    @Setter
    private Map<String, Double> meteringValues = new HashMap<>();

    @Setter
    private long microphoneOn = -1;

    private final ControlButton[] hueButtons = new ControlButton[]{
            ControlButton.LED_1B, ControlButton.LED_2B, ControlButton.LED_3B,
            ControlButton.LED_4B, ControlButton.LED_5B, ControlButton.LED_6B
    };

    private final ControlButton[] lightEffectButtons = new ControlButton[]{
            ControlButton.LED_4A, ControlButton.LED_5A, ControlButton.LED_6A, ControlButton.LED_7A, ControlButton.LED_8A
    };

    private final ScheduledExecutorService pingScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "auron-ping");
        thread.setDaemon(true);
        return thread;
    });

    private HueModule hueModule;
    private MusicModule musicModule;
    private LightingModule lightingModule;
    private WebModule webModule;

    private AuronSocket auronSocket;
    private PartyModeTask partyModeTask;
    private LightEffectTask lightEffectTask;

    public AuronModule(GenericModuleManager owningManager, HueModule hueModule, MusicModule musicModule, LightingModule lightingModule) {
        super(owningManager);
    }

    @Override
    public void onLoad() {
        this.hueModule = this.getOwningManager().get(HueModule.class);
        this.musicModule = this.getOwningManager().get(MusicModule.class);
        this.lightingModule = this.getOwningManager().get(LightingModule.class);

        for (int i = 1; i <= 10; i++) {
            this.modules.put(i, new Module(i, false, 0, false));
        }

        this.partyModeTask = new PartyModeTask(this);
        this.registerComponent(this.partyModeTask);

        this.lightEffectTask = new LightEffectTask(this);
        this.registerComponent(this.lightEffectTask);
    }

    @Override
    public void onEnable() {
        this.webModule = this.getOwningManager().get(WebModule.class);

        this.auronSocket = new AuronSocket(this);
        this.auronSocket.connect();

        this.pingScheduler.scheduleAtFixedRate(() -> {
            try {
                if (this.auronSocket.isOpen()) {
                    this.auronSocket.send("{\"msg\":\"ping\"}");
                } else {
                    this.auronSocket.recover();
                }
            } catch (Exception exception) {
                this.getLogger().warn("Failed to ping AURON: {}", exception.getMessage());
            }
        }, 15, 15, TimeUnit.SECONDS);
    }

    @Override
    public void onDisable() {
        this.hueModule.getEntertainmentManager().stop();

        EmberLedUtil.writeAll(this, ControlLedColor.OFF);
        EmberLedUtil.writeAllModuleButtons(this, ControlLedColor.OFF);

        this.pingScheduler.shutdownNow();
        if (this.auronSocket != null) {
            this.auronSocket.shutdown();
        }
    }

    public void restoreButtonLeds() {
        Set<ControlButton> restoredButtons = new HashSet<>();
        for (ButtonTrigger buttonTrigger : ButtonTriggerRegistry.getTriggers().keySet()) {
            ControlButton controlButton = buttonTrigger.getControlButton();
            if (!restoredButtons.add(controlButton)) continue;

            EmberLedUtil.writeStaticLed(this, controlButton, controlButton.getDefaultLedColor());

            TriggerAction triggerAction = ButtonTriggerRegistry.getAction(buttonTrigger);
            if (triggerAction == null) continue;
            triggerAction.startActions();
        }
    }

    public void sendToSocket(String command, JsonElement param) {
        if (this.auronSocket == null || !this.auronSocket.isOpen()) return;

        JsonObject base = new JsonObject();
        base.addProperty("msg", command);
        base.add("param", param);

        try {
            this.auronSocket.send(base.toString());
        } catch (Exception exception) {
            this.getLogger().warn("Failed to send {} to AURON: {}", command, exception.getMessage());
        }
    }

    public JsonObject getSpotifyJson() {
        JsonObject spotify = new JsonObject();
        SpotifyAPI spotifyAPI = this.musicModule.getSpotifyAPI();
        Track currentTrack = spotifyAPI.getTrack();

        if (currentTrack != null) {
            spotify.addProperty("track", currentTrack.getName());
            spotify.addProperty("artist", currentTrack.getArtist());
            spotify.addProperty("track_id", currentTrack.getId());
            spotify.addProperty("length", currentTrack.getLength());
        }

        if (spotifyAPI.hasPosition()) {
            spotify.addProperty("position", spotifyAPI.getPosition());
        }

        spotify.addProperty("playing", this.musicModule.isPlaying());
        return spotify;
    }

    public ModuleSource getModuleSource(int moduleNumber) {
        Module module = this.modules.get(moduleNumber);
        if (module == null) return ModuleSource.NONE;
        return module.getSources();
    }

    public void setModuleSource(int moduleNumber, ModuleSource source) {
        JsonObject param = new JsonObject();
        param.addProperty("module_" + moduleNumber, source.getApiValue());
        this.sendToSocket("set_config_source", param);
    }
}
