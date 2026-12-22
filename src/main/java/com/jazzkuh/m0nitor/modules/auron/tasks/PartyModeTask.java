package com.jazzkuh.m0nitor.modules.auron.tasks;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.utils.hue.HueController;
import com.jazzkuh.m0nitor.utils.hue.HueEntertainment;
import com.jazzkuh.m0nitor.utils.music.MusicEngine;
import com.jazzkuh.modulemanager.generic.handlers.tasks.TaskInfo;
import io.github.zeroone3010.yahueapi.v2.Group;
import lombok.RequiredArgsConstructor;

import java.awt.*;
import java.util.Random;
import java.util.TimerTask;

@RequiredArgsConstructor
@TaskInfo(period = 40, delay = 1000, repeating = true)
public class PartyModeTask extends TimerTask {
    private final AuronModule auronModule;

    private final Random random = new Random();

    private float[] levels = new float[0];
    private float[] whiteLevels = new float[0];

    private boolean running = false;
    private int tick = 0;
    private int effect = 0;
    private int effectTicks = 0;
    private float hue = 0;

    private int step = 0;
    private float phase = 0;
    private float speed = 1;

    public synchronized void stop() {
        if (!this.running) return;
        this.running = false;

        if (this.auronModule.getLightEffectTask().getEffect() != null) return;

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
            if (!this.auronModule.getEnabledButtons().contains("party_mode")) {
                this.stop();
                return;
            }

            if (this.auronModule.getLightEffectTask().getEffect() != null) return;

            HueEntertainment entertainment = Deamon.getInstance().getHueController().getEntertainment();
            if (this.running && !entertainment.isStreaming()) {
                this.running = false;
            }

            if (!this.running) {
                if (!entertainment.start()) return;

                this.levels = new float[entertainment.getChannelCount()];
                this.whiteLevels = new float[entertainment.getChannelCount()];
                this.running = true;
                this.tick = 0;
                this.effectTicks = 0;
                this.effect = this.random.nextInt(7);
                this.hue = this.random.nextFloat();
            }

            int size = this.levels.length;
            if (size == 0) return;

            MusicEngine musicEngine = Deamon.getInstance().getMusicEngine();
            double bpm = 0;
            if (musicEngine.isPlaying()) {
                bpm = musicEngine.getTrackBpm();
            }
            if (bpm <= 0) {
                bpm = this.auronModule.getPgmTempoDetector().getBpm();
            }

            float targetSpeed = 1f;
            if (bpm > 0) {
                while (bpm < 85) {
                    bpm *= 2;
                }
                while (bpm > 170) {
                    bpm /= 2;
                }
                targetSpeed = (float) (bpm / 120);
            }
            this.speed += (targetSpeed - this.speed) * 0.05f;

            if (this.effectTicks >= 200) {
                int nextEffect = this.random.nextInt(6);
                if (nextEffect >= this.effect) nextEffect++;

                this.effect = nextEffect;
                this.effectTicks = 0;
                this.step = 0;
                this.hue = (this.hue + 0.25f + this.random.nextFloat() * 0.5f) % 1f;
            }

            float previousPhase = this.phase;
            this.phase += this.speed;

            Color[] colors = new Color[size];

            if (this.effect == 0) {
                for (int i = 0; i < size; i++) {
                    this.levels[i] *= 0.7f;
                }

                if ((int) (this.phase / 3) != (int) (previousPhase / 3)) {
                    this.step++;
                    this.levels[this.step % size] = 1f;
                }

                float lapHue = this.hue + (this.step / size) * 0.15f;
                for (int i = 0; i < size; i++) {
                    colors[i] = Color.getHSBColor(lapHue, 1f, this.levels[i]);
                }
            } else if (this.effect == 1) {
                for (int i = 0; i < size; i++) {
                    this.levels[i] *= 0.75f;
                }

                if ((int) (this.phase / 2) != (int) (previousPhase / 2)) {
                    this.step++;
                    int period = Math.max(1, size * 2 - 2);
                    int position = this.step % period;
                    if (position >= size) {
                        position = period - position;
                    }
                    this.levels[position] = 1f;
                }

                for (int i = 0; i < size; i++) {
                    Color head = Color.getHSBColor(this.hue + this.phase * 0.004f, 1f, 1f);
                    Color background = Color.getHSBColor(this.hue + 0.5f, 1f, 0.12f);
                    colors[i] = new Color(
                            Math.round(background.getRed() + (head.getRed() - background.getRed()) * this.levels[i]),
                            Math.round(background.getGreen() + (head.getGreen() - background.getGreen()) * this.levels[i]),
                            Math.round(background.getBlue() + (head.getBlue() - background.getBlue()) * this.levels[i]));
                }
            } else if (this.effect == 2) {
                boolean flipped = ((int) (this.phase / 6)) % 2 == 1;
                Color first = Color.getHSBColor(this.hue, 1f, 1f);
                Color second = Color.getHSBColor(this.hue + 0.5f, 1f, 1f);
                for (int i = 0; i < size; i++) {
                    if ((i % 2 == 0) != flipped) {
                        colors[i] = first;
                    } else {
                        colors[i] = second;
                    }
                }
            } else if (this.effect == 3) {
                for (int i = 0; i < size; i++) {
                    this.whiteLevels[i] *= 0.55f;
                }

                if ((int) (this.phase / 2) != (int) (previousPhase / 2)) {
                    this.whiteLevels[this.random.nextInt(size)] = 1f;
                }

                Color base = Color.getHSBColor(this.hue, 1f, 0.3f);
                for (int i = 0; i < size; i++) {
                    colors[i] = new Color(
                            Math.round(base.getRed() + (255 - base.getRed()) * this.whiteLevels[i]),
                            Math.round(base.getGreen() + (255 - base.getGreen()) * this.whiteLevels[i]),
                            Math.round(base.getBlue() + (255 - base.getBlue()) * this.whiteLevels[i]));
                }
            } else if (this.effect == 4) {
                for (int i = 0; i < size; i++) {
                    colors[i] = Color.getHSBColor(this.hue + (float) i / size + this.phase * 0.01f, 1f, 1f);
                }
            } else if (this.effect == 5) {
                if ((int) (this.phase / 12) != (int) (previousPhase / 12)) {
                    this.hue = (this.hue + 0.13f) % 1f;
                    for (int i = 0; i < size; i++) {
                        this.levels[i] = 1f;
                    }
                }

                for (int i = 0; i < size; i++) {
                    this.levels[i] *= 0.82f;
                    colors[i] = Color.getHSBColor(this.hue, 1f, Math.max(0.05f, this.levels[i]));
                }
            } else {
                for (int i = 0; i < size; i++) {
                    this.levels[i] *= 0.7f;
                    this.whiteLevels[i] *= 0.6f;
                }

                if ((int) (this.phase / 2) != (int) (previousPhase / 2)) {
                    this.step++;
                    int half = (size + 1) / 2;
                    int position = this.step % half;
                    this.levels[position] = 1f;
                    this.levels[size - 1 - position] = 1f;

                    if (position == half - 1) {
                        this.hue = (this.hue + 0.15f) % 1f;
                        for (int i = 0; i < size; i++) {
                            this.whiteLevels[i] = 1f;
                        }
                    }
                }

                for (int i = 0; i < size; i++) {
                    Color comet = Color.getHSBColor(this.hue, 1f, this.levels[i]);
                    colors[i] = new Color(
                            Math.round(comet.getRed() + (255 - comet.getRed()) * this.whiteLevels[i] * 0.6f),
                            Math.round(comet.getGreen() + (255 - comet.getGreen()) * this.whiteLevels[i] * 0.6f),
                            Math.round(comet.getBlue() + (255 - comet.getBlue()) * this.whiteLevels[i] * 0.6f));
                }
            }

            entertainment.setColors(colors);

            this.tick++;
            this.effectTicks++;
        } catch (Exception exception) {
            Deamon.getLogger().warn("Error in party mode task: " + exception.getMessage());
        }
    }
}
