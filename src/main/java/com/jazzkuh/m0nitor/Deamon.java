package com.jazzkuh.m0nitor;

import ch.qos.logback.classic.Level;
import com.jazzkuh.m0nitor.configuration.DefaultConfiguration;
import com.jazzkuh.m0nitor.utils.MacCaffeinate;
import com.jazzkuh.modulemanager.generic.GenericModuleManager;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

public final class Deamon {

    @Getter @Setter(AccessLevel.PRIVATE)
    private static Logger logger;

    @Getter @Setter(AccessLevel.PRIVATE)
    private static Deamon instance;

    @Getter @Setter(AccessLevel.PRIVATE)
    private static DefaultConfiguration defaultConfiguration;

    @Getter @Setter(AccessLevel.PRIVATE)
    private static GenericModuleManager moduleManager;

    public Deamon() {
        setInstance(this);
        setLogger(LoggerFactory.getLogger(getClass().getSimpleName()));
        ((ch.qos.logback.classic.Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME)).setLevel(Level.INFO);

        MacCaffeinate.start();

        setDefaultConfiguration(new DefaultConfiguration(this.getDataFolder()));
        defaultConfiguration.saveConfiguration();

        setModuleManager(new GenericModuleManager(logger));
        moduleManager.scanModules(getClass());
        moduleManager.load();
        moduleManager.enable();

        Runtime.getRuntime().addShutdownHook(new Thread(this::onShutdown, "deamon-shutdown"));
        getLogger().info("Deamon started with configuration from {}", this.getDataFolder().getAbsolutePath());
    }

    public void onShutdown() {
        try {
            moduleManager.disable();
            MacCaffeinate.stop();
            getLogger().info("Deamon has been shutdown.");
        } catch (Exception exception) {
            getLogger().error("Failed to shutdown deamon.", exception);
        }
    }

    public File getDataFolder() {
        File dataFolder = new File(System.getProperty("user.home"), ".m0nitor");
        if (!dataFolder.exists()) dataFolder.mkdirs();
        return dataFolder;
    }
}
