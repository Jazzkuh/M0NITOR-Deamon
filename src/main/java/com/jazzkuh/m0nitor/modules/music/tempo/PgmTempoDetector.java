package com.jazzkuh.m0nitor.modules.music.tempo;

import lombok.Getter;

import java.util.Arrays;

public class PgmTempoDetector {
    private final float[] onsets = new float[160];
    private final float[] window = new float[160];
    private final double[] accumulated = new double[111];

    private int onsetIndex = 0;
    private int samples = 0;
    private int silentSamples = 0;
    private double previousLevel = Double.NaN;

    private double candidate = 0;
    private int candidateCount = 0;

    @Getter
    private volatile double bpm = 0;

    public synchronized void addLevel(double left, double right) {
        double level = 10 * Math.log10((Math.pow(10, left / 10) + Math.pow(10, right / 10)) / 2);

        if (level < -45) {
            this.silentSamples++;
        } else {
            this.silentSamples = 0;
        }

        if (this.silentSamples > 40) {
            this.bpm = 0;
            this.samples = 0;
            this.candidateCount = 0;
            this.previousLevel = Double.NaN;
            Arrays.fill(this.accumulated, 0);
            return;
        }

        if (!Double.isNaN(this.previousLevel)) {
            this.onsets[this.onsetIndex] = (float) Math.max(0, level - this.previousLevel);
            this.onsetIndex = (this.onsetIndex + 1) % this.onsets.length;
            this.samples++;
        }
        this.previousLevel = level;

        if (this.samples < this.onsets.length || this.samples % 10 != 0) return;

        double mean = 0;
        for (int i = 0; i < this.onsets.length; i++) {
            this.window[i] = this.onsets[(this.onsetIndex + i) % this.onsets.length];
            mean += this.window[i];
        }
        mean /= this.onsets.length;

        double zeroLag = 0;
        for (int i = 0; i < this.window.length; i++) {
            this.window[i] -= (float) mean;
            zeroLag += this.window[i] * this.window[i];
        }
        zeroLag /= this.window.length;
        if (zeroLag <= 0) return;

        int bestIndex = 0;
        for (int i = 0; i < this.accumulated.length; i++) {
            double lag = 6.5 + i * 0.1;
            double score = this.correlation(lag);
            if (lag * 2 < this.window.length / 2.0) {
                score += 0.5 * this.correlation(lag * 2);
            }
            if (lag * 3 < this.window.length / 2.0) {
                score += 0.33 * this.correlation(lag * 3);
            }
            if (lag * 4 < this.window.length / 2.0) {
                score += 0.25 * this.correlation(lag * 4);
            }

            this.accumulated[i] = this.accumulated[i] * 0.85 + score / zeroLag;
            if (this.accumulated[i] > this.accumulated[bestIndex]) {
                bestIndex = i;
            }
        }

        double found = 1200 / (6.5 + bestIndex * 0.1);
        if (this.bpm <= 0) {
            this.bpm = found;
            return;
        }

        double ratio = Math.log(found / this.bpm) / Math.log(2);
        if (Math.abs(ratio - Math.round(ratio)) < 0.04) {
            double target = found * Math.pow(2, -Math.round(ratio));
            this.bpm += (target - this.bpm) * 0.3;
            this.candidateCount = 0;
            return;
        }

        double currentScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < this.accumulated.length; i++) {
            double lagRatio = Math.log((1200 / (6.5 + i * 0.1)) / this.bpm) / Math.log(2);
            if (Math.abs(lagRatio - Math.round(lagRatio)) < 0.03) {
                currentScore = Math.max(currentScore, this.accumulated[i]);
            }
        }

        if (this.accumulated[bestIndex] <= currentScore * 1.1) {
            this.candidateCount = 0;
            return;
        }

        double candidateRatio = 1;
        if (this.candidate > 0) {
            candidateRatio = Math.log(found / this.candidate) / Math.log(2);
        }

        if (this.candidate > 0 && Math.abs(candidateRatio - Math.round(candidateRatio)) < 0.04) {
            this.candidateCount++;
        } else {
            this.candidate = found;
            this.candidateCount = 1;
        }

        if (this.candidateCount >= 6) {
            this.bpm = found;
            this.candidateCount = 0;
        }
    }

    private double correlation(double lag) {
        int wholeLag = (int) Math.floor(lag);
        double fraction = lag - wholeLag;

        double sum = 0;
        int count = 0;
        for (int i = wholeLag + 1; i < this.window.length; i++) {
            sum += this.window[i] * (this.window[i - wholeLag] * (1 - fraction) + this.window[i - wholeLag - 1] * fraction);
            count++;
        }

        if (count == 0) return 0;
        return sum / count;
    }
}
