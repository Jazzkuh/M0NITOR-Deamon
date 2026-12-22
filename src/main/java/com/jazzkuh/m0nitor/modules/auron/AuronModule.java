package com.jazzkuh.m0nitor.modules.auron;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.Module;
import com.jazzkuh.m0nitor.framework.auron.ModuleSource;
import com.jazzkuh.m0nitor.framework.auron.button.*;
import com.jazzkuh.m0nitor.framework.auron.trigger.TriggerAction;
import com.jazzkuh.m0nitor.modules.auron.listeners.AuronSocket;
import com.jazzkuh.m0nitor.modules.auron.registry.ButtonTriggerRegistry;
import com.jazzkuh.m0nitor.modules.auron.registry.ModuleButtonTriggerRegistry;
import com.jazzkuh.m0nitor.modules.auron.tasks.PartyModeTask;
import com.jazzkuh.m0nitor.modules.auron.tasks.LightEffectTask;
import com.jazzkuh.m0nitor.modules.web.WebModule;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.m0nitor.utils.hue.HueController;
import com.jazzkuh.m0nitor.utils.lighting.PhilipsWizLightController;
import com.jazzkuh.m0nitor.utils.music.PgmTempoDetector;
import com.jazzkuh.m0nitor.utils.lighting.bulb.Bulb;
import com.jazzkuh.m0nitor.utils.lighting.bulb.BulbRegistry;
import com.jazzkuh.modulemanager.generic.GenericModule;
import com.jazzkuh.modulemanager.generic.GenericModuleManager;
import de.labystudio.spotifyapi.SpotifyAPI;
import de.labystudio.spotifyapi.model.Track;
import io.github.zeroone3010.yahueapi.v2.Group;
import io.github.zeroone3010.yahueapi.v2.Scene;
import lombok.Getter;
import lombok.Setter;

import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Getter
@Setter
public class AuronModule extends GenericModule {
    private Map<Integer, Module> modules = new HashMap<>();

    @Getter @Setter
    private Map<String, Double> meteringValues = new HashMap<>();

    private boolean cueAux = false;
    private boolean autoCueCrm = false;
    private boolean autoCueAnnouncer = false;
    private boolean cueAir = false;

    private long microphoneOn = -1;

    private final List<String> enabledButtons = new ArrayList<>();

    private final PgmTempoDetector pgmTempoDetector = new PgmTempoDetector();

    private final ControlButton[] hueButtons = new ControlButton[]{
            ControlButton.LED_1B, ControlButton.LED_2B, ControlButton.LED_3B,
            ControlButton.LED_4B, ControlButton.LED_5B, ControlButton.LED_6B
    };

    private final ControlButton[] lightEffectButtons = new ControlButton[]{
            ControlButton.LED_4A, ControlButton.LED_5A, ControlButton.LED_6A, ControlButton.LED_7A, ControlButton.LED_8A
    };

    @Getter
    private AuronSocket auronSocket;

    private WebModule webModule;

    private PartyModeTask partyModeTask;

    private LightEffectTask lightEffectTask;

    private final ScheduledExecutorService pingScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "auron-ping");
        thread.setDaemon(true);
        return thread;
    });

    public AuronModule(GenericModuleManager owningManager) {
        super(owningManager);
    }

    @Override
    public void onLoad() {
        for (int i = 1; i <= 10; i++) {
            modules.put(i, new Module(i, false, 0, false));
        }

        EmberLedUtil.writeAll(this, ControlLedColor.OFF);
        EmberLedUtil.writeAllModuleButtons(this, ControlLedColor.OFF);
    }

    @Override
    public void onEnable() {
        this.webModule = getOwningManager().get(WebModule.class);

        this.auronSocket = new AuronSocket(this, webModule);
        this.auronSocket.connect();

        this.partyModeTask = new PartyModeTask(this);
        registerComponent(this.partyModeTask);

        this.lightEffectTask = new LightEffectTask(this);
        registerComponent(this.lightEffectTask);

        Bulb ledBulb = BulbRegistry.getBulbByName("studio_led");
        if (ledBulb != null) {
            PhilipsWizLightController.setRGBColor(ledBulb, Color.RED, 100);
            PhilipsWizLightController.setState(ledBulb, false);
        }
        
        this.pingScheduler.scheduleAtFixedRate(() -> {
            try {
                if (this.auronSocket != null && this.auronSocket.isOpen()) {
                    this.auronSocket.send("{\"msg\":\"ping\"}");
                }
            } catch (Exception exception) {
                Deamon.getLogger().warn("Failed to ping AURON: " + exception.getMessage());
            }
        }, 15, 15, TimeUnit.SECONDS);
    }

    @Override
    public void onDisable() {
        Deamon.getInstance().getHueController().getEntertainment().stop();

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
        if (auronSocket == null || !auronSocket.isOpen()) return;

        JsonObject base = new JsonObject();
        base.addProperty("msg", command);
        base.add("param", param);

        try {
            this.auronSocket.send(base.toString());
        } catch (Exception exception) {
            Deamon.getLogger().warn("Failed to send " + command + " to AURON: " + exception.getMessage());
        }
    }

    public JsonObject getSpotifyJson() {
        JsonObject spotify = new JsonObject();
        SpotifyAPI spotifyAPI = Deamon.getInstance().getMusicEngine().getSpotifyAPI();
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

        spotify.addProperty("playing", Deamon.getInstance().getMusicEngine().isPlaying());
        return spotify;
    }

    public ModuleSource getModuleSource(int moduleNumber) {
        Module module = modules.get(moduleNumber);
        if (module == null) return ModuleSource.NONE;
        return module.getSources();
    }

    public void setModuleSource(int moduleNumber, ModuleSource source) {
        JsonObject param = new JsonObject();
        param.addProperty("module_" + moduleNumber, source.getApiValue());
        sendToSocket("set_config_source", param);
    }
}
