package com.jazzkuh.m0nitor.configuration;

import com.jazzkuh.m0nitor.utils.configuration.ConfigurateConfig;
import lombok.Getter;

import java.io.File;

@Getter
public class DefaultConfiguration extends ConfigurateConfig {
    private final String auronUrl;

    private final int webPort;
    private final String webApiKey;

    private final String hueBridgeIp;
    private final String hueBridgeToken;
    private final String hueClientKey;

    private final String studioLedIp;

    public DefaultConfiguration(File dataFolder) {
        super(new File(dataFolder, "config.yml"));

        this.auronUrl = this.rootNode.node("auron", "url").getString("ws://192.168.1.47/AURON");

        this.webPort = this.rootNode.node("web", "port").getInt(8082);
        this.webApiKey = this.rootNode.node("web", "api-key").getString("");

        this.hueBridgeIp = this.rootNode.node("hue", "bridge-ip").getString("");
        this.hueBridgeToken = this.rootNode.node("hue", "bridge-token").getString("");
        this.hueClientKey = this.rootNode.node("hue", "client-key").getString("");

        this.studioLedIp = this.rootNode.node("lighting", "studio-led").getString("192.168.1.48");
    }
}
