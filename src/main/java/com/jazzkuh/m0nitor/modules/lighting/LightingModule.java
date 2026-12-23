package com.jazzkuh.m0nitor.modules.lighting;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.lighting.objects.Bulb;
import com.jazzkuh.modulemanager.generic.GenericModule;
import com.jazzkuh.modulemanager.generic.GenericModuleManager;
import lombok.Getter;

import java.awt.*;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;

@Getter
public final class LightingModule extends GenericModule {

    private Bulb studioLed;

    public LightingModule(GenericModuleManager owningManager) {
        super(owningManager);
    }

    @Override
    public void onLoad() {
        String studioLedIp = Deamon.getDefaultConfiguration().getStudioLedIp();
        if (studioLedIp.isBlank()) return;

        this.studioLed = new Bulb("studio_led", studioLedIp);
    }

    @Override
    public void onEnable() {
        if (this.studioLed == null) return;

        this.setRGBColor(this.studioLed, Color.RED, 100);
        this.setState(this.studioLed, false);
    }

    public void setRGBColor(Bulb bulb, Color color, int brightness) {
        this.sendMessage(bulb, String.format("{\"method\":\"setPilot\",\"params\":{\"r\":%d,\"g\":%d,\"b\":%d,\"dimming\":%d}}", color.getRed(), color.getGreen(), color.getBlue(), brightness));
    }

    public void setState(Bulb bulb, boolean on) {
        this.sendMessage(bulb, "{\"method\":\"setPilot\",\"params\":{\"state\":" + on + "}}");
    }

    private void sendMessage(Bulb bulb, String message) {
        try (DatagramSocket socket = new DatagramSocket()) {
            byte[] data = message.getBytes(StandardCharsets.UTF_8);
            socket.send(new DatagramPacket(data, data.length, InetAddress.getByName(bulb.getIp()), 38899));
            this.getLogger().info("Sent to {}: {}", bulb.getName(), message);
        } catch (IOException exception) {
            this.getLogger().warn("Failed to send message to {}: {}", bulb.getName(), exception.getMessage());
        }
    }
}
