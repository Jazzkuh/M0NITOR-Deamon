package com.jazzkuh.m0nitor;

import lombok.SneakyThrows;

import java.util.Properties;

public class DeamonBootstrap {
    @SneakyThrows
    static void main(String[] args) {
        Properties properties = System.getProperties();

        properties.setProperty("apple.awt.enableTemplateImages", "true");
        properties.setProperty("SPOTIFY_API_DEBUG", "false");
        properties.setProperty("sun.net.client.defaultConnectTimeout", "3000");
        properties.setProperty("sun.net.client.defaultReadTimeout", "5000");

        new Deamon();
    }
}
