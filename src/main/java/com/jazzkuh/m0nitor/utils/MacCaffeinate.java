package com.jazzkuh.m0nitor.utils;

import com.jazzkuh.m0nitor.Deamon;
import lombok.experimental.UtilityClass;

@UtilityClass
public class MacCaffeinate {
    private static Process caffeinateProcess;

    public static void start() {
        if (!System.getProperty("os.name").toLowerCase().contains("mac")) return;

        try {
            caffeinateProcess = new ProcessBuilder("/usr/bin/caffeinate", "-i", "-s", "-w", String.valueOf(ProcessHandle.current().pid())).start();
            Deamon.getLogger().info("Caffeinate started");
        } catch (Exception exception) {
            Deamon.getLogger().warn("Failed to start caffeinate: {}", exception.getMessage());
        }
    }

    public static void stop() {
        if (caffeinateProcess == null) return;
        caffeinateProcess.destroy();
    }
}
