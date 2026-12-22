package com.jazzkuh.m0nitor.modules.auron.tasks;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.button.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.button.ControlLedColor;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.m0nitor.utils.hue.HueController;
import com.jazzkuh.m0nitor.utils.hue.HueEntertainment;
import com.jazzkuh.modulemanager.generic.handlers.tasks.TaskInfo;
import io.github.zeroone3010.yahueapi.v2.Group;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.awt.*;
import java.util.Arrays;
import java.util.Random;
import java.util.TimerTask;

@RequiredArgsConstructor
@TaskInfo(period = 40, delay = 1000, repeating = true)
public class LightEffectTask extends TimerTask {
    private final AuronModule auronModule;

    private final Random random = new Random();

    @Getter
    private volatile String effect;

    @Getter
    private volatile boolean held = false;

    private boolean running = false;
    private int tick = 0;
    private Color flashColor = Color.WHITE;
    private float[] levels = new float[0];
    private int restrikeTick = -1;
    private int restrikeChannel = 0;
    private float sweepHue = 0;
    private float flashLevel = 0;
    private int holdTicks = 0;

    public synchronized void start(String effect, boolean held) {
        this.effect = effect;
        this.held = held;
        this.tick = 0;
        this.restrikeTick = -1;
        this.sweepHue = this.random.nextFloat();
    }

    public synchronized void hold() {
        this.held = true;
        this.holdTicks = 0;
    }

    public synchronized void release() {
        this.held = false;
    }

    public synchronized void stop() {
        this.effect = null;
        this.held = false;

        if (!this.running) return;
        this.running = false;

        if (this.auronModule.getEnabledButtons().contains("party_mode")) return;

        HueController hueController = Deamon.getInstance().getHueController();
        Group room = hueController.getRoomByName("Studio");
        if (room == null) {
            hueController.getEntertainment().stop();
            return;
        }

        hueController.restoreSceneInstant(room, hueController.getLastScene());
    }

    @Override
    public synchronized void run() {
        try {
            if (this.effect == null) return;

            HueEntertainment entertainment = Deamon.getInstance().getHueController().getEntertainment();
            if (this.running && !entertainment.isStreaming()) {
                this.running = false;
            }

            if (!this.running) {
                if (!entertainment.start()) return;
                this.running = true;
            }

            int size = entertainment.getChannelCount();
            Color[] colors = new Color[size];

            if (this.effect.equals("strobe")) {
                if (this.tick % 4 < 2) {
                    Arrays.fill(colors, Color.WHITE);
                } else {
                    Arrays.fill(colors, Color.BLACK);
                }
            } else if (this.effect.equals("color_strobe")) {
                if (this.tick % 4 == 0) {
                    this.flashColor = Color.getHSBColor(this.random.nextFloat(), 1f, 1f);
                }

                if (this.tick % 4 < 2) {
                    Arrays.fill(colors, this.flashColor);
                } else {
                    Arrays.fill(colors, Color.BLACK);
                }
            } else if (this.effect.equals("lightning")) {
                if (this.levels.length != size) {
                    this.levels = new float[size];
                }

                for (int i = 0; i < size; i++) {
                    this.levels[i] *= 0.5f;
                }

                if (this.restrikeTick == this.tick && this.restrikeChannel < size) {
                    this.levels[this.restrikeChannel] = 1f;
                }

                if (this.random.nextFloat() < 0.12f) {
                    int channel = this.random.nextInt(size);
                    this.levels[channel] = 1f;
                    if (this.random.nextBoolean()) {
                        this.levels[this.random.nextInt(size)] = 0.8f;
                    }

                    if (this.random.nextFloat() < 0.6f) {
                        this.restrikeChannel = channel;
                        this.restrikeTick = this.tick + 2 + this.random.nextInt(3);
                    }
                }

                for (int i = 0; i < size; i++) {
                    colors[i] = new Color(
                            Math.round(4 + 216 * this.levels[i]),
                            Math.round(4 + 226 * this.levels[i]),
                            Math.round(12 + 243 * this.levels[i]));
                }
            } else if (this.effect.equals("sweep")) {
                int crossingTicks = 14;
                int pass = this.tick / crossingTicks;
                float progress = (float) (this.tick % crossingTicks) / crossingTicks;

                float position = progress * (size - 1);
                if (pass % 2 == 1) {
                    position = (1f - progress) * (size - 1);
                }

                Color barColor = Color.getHSBColor(this.sweepHue + pass * 0.08f, 0.6f, 1f);
                for (int i = 0; i < size; i++) {
                    float level = Math.max(0f, 1f - Math.abs(i - position) / 1.3f);
                    colors[i] = new Color(
                            Math.round(barColor.getRed() * level),
                            Math.round(barColor.getGreen() * level),
                            Math.round(barColor.getBlue() * level));
                }
            } else if (this.effect.equals("blinder")) {
                Arrays.fill(colors, Color.WHITE);
            } else if (this.effect.equals("finisher")) {
                if (this.held) {
                    this.holdTicks++;
                    if (this.holdTicks >= 10) {
                        this.effect = "blinder";
                        this.tick = 0;
                    }
                }

                if (this.effect.equals("blinder")) {
                    Arrays.fill(colors, Color.WHITE);
                } else if (this.tick >= 100) {
                    HueController hueController = Deamon.getInstance().getHueController();

                    for (ControlButton button : this.auronModule.getHueButtons()) {
                        if (button == hueController.getLastButton()) {
                            EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.YELLOW);
                            continue;
                        }

                        EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.OFF);
                    }

                    for (ControlButton button : this.auronModule.getLightEffectButtons()) {
                        EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.OFF);
                    }

                    this.auronModule.getEnabledButtons().remove("party_mode");
                    this.auronModule.getPartyModeTask().stop();
                    this.stop();
                    return;
                } else if (this.tick < 35) {
                    float progress = this.tick / 34f;
                    float position = progress * (size - 1) / 2f;
                    Color comet = Color.getHSBColor(this.sweepHue + progress * 0.3f, 1f, 0.4f + progress * 0.6f);

                    for (int i = 0; i < size; i++) {
                        float distance = Math.min(Math.abs(i - position), Math.abs(i - (size - 1 - position)));
                        float level = Math.max(0f, 1f - distance / 1.2f);
                        colors[i] = new Color(
                                Math.round(comet.getRed() * level),
                                Math.round(comet.getGreen() * level),
                                Math.round(comet.getBlue() * level));
                    }
                } else if (this.tick < 60) {
                    if (this.tick % 4 < 2) {
                        Arrays.fill(colors, Color.WHITE);
                    } else {
                        Arrays.fill(colors, Color.BLACK);
                    }
                } else if (this.tick < 63) {
                    Arrays.fill(colors, Color.WHITE);
                    this.flashLevel = 1f;
                } else {
                    this.flashLevel *= 0.88f;
                    int value = Math.round(255 * this.flashLevel);
                    Arrays.fill(colors, new Color(value, value, value));
                }
            }

            entertainment.setColors(colors);
            this.tick++;
        } catch (Exception exception) {
            Deamon.getLogger().warn("Error in light effect task: " + exception.getMessage());
        }
    }
}
