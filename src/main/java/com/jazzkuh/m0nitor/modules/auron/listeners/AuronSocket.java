package com.jazzkuh.m0nitor.modules.auron.listeners;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.modules.auron.processing.AuronProcessor;
import com.jazzkuh.m0nitor.modules.web.WebModule;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.slf4j.Logger;

import java.net.URI;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AuronSocket extends WebSocketClient {
    private static final Logger LOGGER = Deamon.getLogger();
    private static final List<String> SUBSCRIPTIONS = List.of(
            "ctrl_key",
            "module_active",
            "on_air",
            "cue",
            "fader",
            "on",
            "config_route",
            "value_changed",
            "metering:master"
    );

    private final AuronModule auronModule;
    private final WebModule webModule;
    private final AuronProcessor auronProcessor = new AuronProcessor();
    private final ExecutorService processingExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "auron-processing");
        thread.setDaemon(true);
        return thread;
    });
    private final ScheduledExecutorService reconnectScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "auron-reconnect");
        thread.setDaemon(true);
        return thread;
    });

    private volatile boolean reconnecting = false;
    private volatile boolean shuttingDown = false;
    private int reconnectAttempts = 0;

    public AuronSocket(AuronModule auronModule, WebModule webModule) {
        super(URI.create("ws://192.168.1.47/AURON"));
        this.auronModule = auronModule;
        this.webModule = webModule;
        setConnectionLostTimeout(30);
    }

    @Override
    public void onOpen(ServerHandshake handshakedata) {
        LOGGER.info("Connected to the AURON WebSocket server.");
        this.reconnectAttempts = 0;

        JsonArray paramArray = new JsonArray();
        SUBSCRIPTIONS.forEach(paramArray::add);

        auronModule.sendToSocket("subscribe", paramArray);
        auronModule.sendToSocket("get_all", new JsonArray());
    }

    @Override
    public void onMessage(String data) {
        this.processingExecutor.execute(() -> {
            try {
                JsonObject jsonObject = JsonParser.parseString(data).getAsJsonObject();
                String msg = jsonObject.get("msg").getAsString();
                JsonElement paramElement = jsonObject.get("param");

                if (paramElement != null && paramElement.isJsonObject()) {
                    auronProcessor.process(msg, paramElement.getAsJsonObject());
                }

                if (webModule.isEnabled()) {
                    webModule.queueBroadcast();
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to process message: {}", data, e);
            }
        });
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        if (this.shuttingDown || this.reconnecting) return;
        this.reconnecting = true;

        long delay = Math.min(30, 1L << Math.min(this.reconnectAttempts, 5));
        this.reconnectAttempts++;
        LOGGER.warn("Disconnected (code={}, reason={}), reconnecting in {}s...", code, reason, delay);

        this.reconnectScheduler.schedule(() -> {
            try {
                this.reconnectBlocking();
            } catch (Exception exception) {
                LOGGER.warn("Reconnect to AURON failed: {}", exception.getMessage());
            } finally {
                this.reconnecting = false;
            }

            if (!this.isOpen() && !this.shuttingDown) {
                this.onClose(-1, "reconnect failed", false);
            }
        }, delay, TimeUnit.SECONDS);
    }

    @Override
    public void onError(Exception e) {
        LOGGER.warn("WebSocket error: {}", e.getMessage());
    }

    public void shutdown() {
        this.shuttingDown = true;
        this.reconnectScheduler.shutdownNow();
        this.processingExecutor.shutdownNow();
        this.close();
    }
}