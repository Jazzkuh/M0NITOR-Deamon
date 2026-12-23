package com.jazzkuh.m0nitor.modules.hue.manager;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.configuration.DefaultConfiguration;
import com.jazzkuh.m0nitor.modules.hue.HueModule;
import lombok.Getter;
import org.bouncycastle.tls.BasicTlsPSKIdentity;
import org.bouncycastle.tls.CipherSuite;
import org.bouncycastle.tls.DTLSClientProtocol;
import org.bouncycastle.tls.DTLSTransport;
import org.bouncycastle.tls.PSKTlsClient;
import org.bouncycastle.tls.ProtocolVersion;
import org.bouncycastle.tls.UDPTransport;
import org.bouncycastle.tls.crypto.impl.bc.BcTlsCrypto;
import org.bouncycastle.util.encoders.Hex;

import java.awt.*;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class EntertainmentManager {
    private final HueModule hueModule;

    private final List<Integer> channels = new ArrayList<>();
    private volatile Color[] colors = new Color[0];

    private String configurationId;
    private DatagramSocket socket;
    private DTLSTransport transport;
    private Thread streamThread;
    private long lastFailedStart = 0;

    @Getter
    private volatile boolean streaming = false;

    public EntertainmentManager(HueModule hueModule) {
        this.hueModule = hueModule;
    }

    public synchronized boolean start() {
        if (this.streaming) return true;
        if (System.currentTimeMillis() - this.lastFailedStart < 10000) return false;

        try {
            DefaultConfiguration defaultConfiguration = Deamon.getDefaultConfiguration();
            if (defaultConfiguration.getHueClientKey().isBlank()) throw new Exception("No Hue client key configured, set hue.client-key in config.yml");

            String response = this.hueModule.requestResource("GET", "entertainment_configuration", null, "entertainment configurations");
            if (response == null) throw new Exception("Could not fetch entertainment configurations");

            JsonArray data = JsonParser.parseString(response).getAsJsonObject().getAsJsonArray("data");
            if (data == null || data.isEmpty()) throw new Exception("No entertainment area found, create one in the Hue app");

            JsonObject configuration = data.get(0).getAsJsonObject();
            for (JsonElement element : data) {
                JsonObject candidate = element.getAsJsonObject();
                if (candidate.getAsJsonObject("metadata").get("name").getAsString().equalsIgnoreCase("Studio")) {
                    configuration = candidate;
                    break;
                }
            }

            this.configurationId = configuration.get("id").getAsString();

            List<JsonObject> channelObjects = new ArrayList<>();
            for (JsonElement channel : configuration.getAsJsonArray("channels")) {
                channelObjects.add(channel.getAsJsonObject());
            }
            channelObjects.sort(Comparator.comparingDouble((JsonObject channel) -> channel.getAsJsonObject("position").get("x").getAsDouble())
                    .thenComparingDouble(channel -> channel.getAsJsonObject("position").get("y").getAsDouble()));

            this.channels.clear();
            for (JsonObject channel : channelObjects) {
                this.channels.add(channel.get("channel_id").getAsInt());
            }
            if (this.channels.isEmpty()) throw new Exception("Entertainment area has no lights");

            JsonObject action = new JsonObject();
            action.addProperty("action", "start");
            if (this.hueModule.requestResource("PUT", "entertainment_configuration/" + this.configurationId, action, "entertainment start") == null) {
                throw new Exception("Bridge refused to start the entertainment area");
            }

            this.socket = new DatagramSocket();
            this.socket.connect(InetAddress.getByName(defaultConfiguration.getHueBridgeIp()), 2100);

            PSKTlsClient client = new PSKTlsClient(new BcTlsCrypto(new SecureRandom()), new BasicTlsPSKIdentity(defaultConfiguration.getHueBridgeToken(), Hex.decode(defaultConfiguration.getHueClientKey()))) {
                @Override
                protected ProtocolVersion[] getSupportedVersions() {
                    return ProtocolVersion.DTLSv12.only();
                }

                @Override
                protected int[] getSupportedCipherSuites() {
                    return new int[]{CipherSuite.TLS_PSK_WITH_AES_128_GCM_SHA256};
                }

                @Override
                public int getHandshakeTimeoutMillis() {
                    return 5000;
                }
            };
            this.transport = new DTLSClientProtocol().connect(client, new UDPTransport(this.socket, 1500));

            Color[] blackColors = new Color[this.channels.size()];
            Arrays.fill(blackColors, Color.BLACK);
            this.colors = blackColors;
            this.streaming = true;

            this.streamThread = new Thread(() -> {
                byte[] configurationBytes = this.configurationId.getBytes(StandardCharsets.US_ASCII);
                byte[] protocolBytes = "HueStream".getBytes(StandardCharsets.US_ASCII);
                int sequence = 0;
                int failures = 0;

                while (this.streaming) {
                    Color[] frameColors = this.colors;
                    byte[] message = new byte[52 + this.channels.size() * 7];
                    System.arraycopy(protocolBytes, 0, message, 0, 9);
                    message[9] = 0x02;
                    message[10] = 0x00;
                    message[11] = (byte) sequence;
                    System.arraycopy(configurationBytes, 0, message, 16, 36);

                    for (int i = 0; i < this.channels.size(); i++) {
                        Color color = Color.BLACK;
                        if (i < frameColors.length && frameColors[i] != null) {
                            color = frameColors[i];
                        }

                        int offset = 52 + i * 7;
                        message[offset] = (byte) this.channels.get(i).intValue();
                        message[offset + 1] = (byte) color.getRed();
                        message[offset + 2] = (byte) color.getRed();
                        message[offset + 3] = (byte) color.getGreen();
                        message[offset + 4] = (byte) color.getGreen();
                        message[offset + 5] = (byte) color.getBlue();
                        message[offset + 6] = (byte) color.getBlue();
                    }

                    try {
                        this.transport.send(message, 0, message.length);
                        failures = 0;
                    } catch (Exception exception) {
                        failures++;
                        if (failures == 1) {
                            this.hueModule.getLogger().warn("Failed to send Hue entertainment frame: {}", exception.getMessage());
                        }

                        if (failures >= 25) {
                            this.hueModule.getLogger().warn("Hue entertainment stream lost, restarting");
                            new Thread(this::stop, "hue-entertainment-stop").start();
                            break;
                        }
                    }

                    try {
                        Thread.sleep(20);
                    } catch (InterruptedException exception) {
                        break;
                    }
                    sequence = (sequence + 1) % 256;
                }
            }, "hue-entertainment");
            this.streamThread.setDaemon(true);
            this.streamThread.start();

            this.hueModule.getLogger().info("Hue entertainment streaming started with {} channels", this.channels.size());
            return true;
        } catch (Exception exception) {
            this.hueModule.getLogger().warn("Failed to start Hue entertainment: {}", exception.getMessage());
            this.lastFailedStart = System.currentTimeMillis();
            this.close();
            return false;
        }
    }

    public synchronized void stop() {
        if (!this.streaming) return;
        this.close();
    }

    private void close() {
        this.streaming = false;

        if (this.streamThread != null) {
            this.streamThread.interrupt();
            try {
                this.streamThread.join(200);
            } catch (InterruptedException ignored) {
            }
            this.streamThread = null;
        }

        if (this.transport != null) {
            try {
                this.transport.close();
            } catch (Exception ignored) {
            }
            this.transport = null;
        }

        if (this.socket != null) {
            this.socket.close();
            this.socket = null;
        }

        if (this.configurationId != null) {
            JsonObject action = new JsonObject();
            action.addProperty("action", "stop");
            this.hueModule.requestResource("PUT", "entertainment_configuration/" + this.configurationId, action, "entertainment stop");
        }
    }

    public int getChannelCount() {
        return this.channels.size();
    }

    public void setColors(Color[] colors) {
        this.colors = colors;
    }
}
