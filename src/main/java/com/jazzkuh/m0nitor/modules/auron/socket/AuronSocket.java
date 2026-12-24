package com.jazzkuh.m0nitor.modules.auron.socket;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.modules.auron.processing.AuronProcessor;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.drafts.Draft_6455;
import org.java_websocket.framing.CloseFrame;
import org.java_websocket.handshake.ServerHandshake;

import java.net.URI;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class AuronSocket extends WebSocketClient {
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
    private final AuronProcessor auronProcessor;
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

    private final AtomicBoolean reconnecting = new AtomicBoolean(false);
    private volatile boolean shuttingDown = false;
    private int reconnectAttempts = 0;

    public AuronSocket(AuronModule auronModule) {
        super(URI.create(Deamon.getDefaultConfiguration().getAuronUrl()), new Draft_6455(), null, 10000);
        this.auronModule = auronModule;
        this.auronProcessor = new AuronProcessor(auronModule);
        this.setConnectionLostTimeout(10);
    }

    @Override
    public void onOpen(ServerHandshake handshakedata) {
        this.auronModule.getLogger().info("Connected to the AURON WebSocket server.");
        this.reconnectAttempts = 0;

        JsonArray paramArray = new JsonArray();
        SUBSCRIPTIONS.forEach(paramArray::add);

        this.auronModule.sendToSocket("subscribe", paramArray);
        this.auronModule.sendToSocket("get_all", new JsonArray());
    }

    @Override
    public void onMessage(String data) {
        this.processingExecutor.execute(() -> {
            try {
                JsonObject jsonObject = JsonParser.parseString(data).getAsJsonObject();
                String msg = jsonObject.get("msg").getAsString();
                JsonElement paramElement = jsonObject.get("param");

                if (paramElement != null && paramElement.isJsonObject()) {
                    this.auronProcessor.process(msg, paramElement.getAsJsonObject());
                }

                if (this.auronModule.getWebModule().isEnabled()) {
                    this.auronModule.getWebModule().queueBroadcast();
                }
            } catch (Exception exception) {
                this.auronModule.getLogger().warn("Failed to process message: {}", data, exception);
            }
        });
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        if (this.shuttingDown || !this.reconnecting.compareAndSet(false, true)) return;

        long delay = Math.min(30, 1L << Math.min(this.reconnectAttempts, 5));
        this.reconnectAttempts++;
        this.auronModule.getLogger().warn("Disconnected (code={}, reason={}), reconnecting in {}s...", code, reason, delay);

        this.reconnectScheduler.schedule(() -> {
            try {
                this.reconnectBlocking();
            } catch (Exception exception) {
                this.auronModule.getLogger().warn("Reconnect to AURON failed: {}", exception.getMessage());
            } finally {
                this.reconnecting.set(false);
            }

            if (!this.isOpen() && !this.shuttingDown) {
                this.onClose(-1, "reconnect failed", false);
            }
        }, delay, TimeUnit.SECONDS);
    }

    @Override
    public void onError(Exception exception) {
        this.auronModule.getLogger().warn("WebSocket error: {}", exception.getMessage());
    }

    public void recover() {
        if (this.shuttingDown || this.isOpen()) return;

        this.closeConnection(CloseFrame.ABNORMAL_CLOSE, "connection attempt timed out");
        this.onClose(CloseFrame.ABNORMAL_CLOSE, "connection lost", false);
    }

    public void shutdown() {
        this.shuttingDown = true;
        this.reconnectScheduler.shutdownNow();
        this.processingExecutor.shutdownNow();
        this.close();
    }
}
