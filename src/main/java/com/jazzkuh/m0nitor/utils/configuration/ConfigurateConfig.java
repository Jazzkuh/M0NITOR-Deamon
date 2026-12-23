package com.jazzkuh.m0nitor.utils.configuration;

import com.jazzkuh.m0nitor.Deamon;
import lombok.Getter;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.loader.HeaderMode;
import org.spongepowered.configurate.yaml.NodeStyle;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.File;
import java.io.IOException;

@Getter
public abstract class ConfigurateConfig {
    protected final YamlConfigurationLoader loader;
    protected ConfigurationNode rootNode;

    public ConfigurateConfig(File file) {
        this.loader = YamlConfigurationLoader.builder()
                .file(file)
                .indent(2)
                .nodeStyle(NodeStyle.BLOCK)
                .headerMode(HeaderMode.PRESET)
                .build();

        try {
            this.rootNode = this.loader.load();
        } catch (IOException exception) {
            Deamon.getLogger().warn("An error occurred while loading this configuration: {}", exception.getMessage());
        }
    }

    public void saveConfiguration() {
        try {
            this.loader.save(this.rootNode);
        } catch (Exception exception) {
            Deamon.getLogger().warn("Unable to save the configuration: {}", exception.getMessage());
        }
    }
}
