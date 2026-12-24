package com.jazzkuh.m0nitor.modules.hue;

import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.configuration.DefaultConfiguration;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.modules.hue.manager.EntertainmentManager;
import com.jazzkuh.m0nitor.utils.Concurrency;
import com.jazzkuh.modulemanager.generic.GenericModule;
import com.jazzkuh.modulemanager.generic.GenericModuleManager;
import io.github.zeroone3010.yahueapi.v2.Group;
import io.github.zeroone3010.yahueapi.v2.Hue;
import io.github.zeroone3010.yahueapi.v2.Light;
import io.github.zeroone3010.yahueapi.v2.Scene;
import io.github.zeroone3010.yahueapi.v2.UpdateState;
import lombok.Getter;
import lombok.Setter;
import lombok.SneakyThrows;
import org.jetbrains.annotations.Nullable;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;

@Getter
public final class HueModule extends GenericModule {

    private final EntertainmentManager entertainmentManager = new EntertainmentManager(this);
    private volatile List<Light> lights = new ArrayList<>();
    private volatile Hue hue;
    private SSLSocketFactory socketFactory;

    @Setter
    private String lastScene = "Osaka";

    @Setter
    private ControlButton lastButton = ControlButton.LED_1B;

    public HueModule(GenericModuleManager owningManager) {
        super(owningManager);
    }

    @Override
    @SneakyThrows
    public void onLoad() {
        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, new TrustManager[]{new X509TrustManager() {
            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType) {
            }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType) {
            }

            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        }}, new SecureRandom());
        this.socketFactory = sslContext.getSocketFactory();
    }

    @Override
    public void onEnable() {
        DefaultConfiguration configuration = Deamon.getDefaultConfiguration();
        if (configuration.getHueBridgeIp().isBlank() || configuration.getHueBridgeToken().isBlank()) {
            this.getLogger().warn("No Hue bridge configured, set hue.bridge-ip and hue.bridge-token in config.yml");
            return;
        }

        Concurrency.async().execute(() -> {
            while (this.hue == null) {
                try {
                    Hue hue = new Hue(configuration.getHueBridgeIp(), configuration.getHueBridgeToken());
                    List<Light> lights = new ArrayList<>();
                    for (Group room : hue.getRooms().values()) {
                        lights.addAll(room.getLights());
                    }

                    this.lights = lights;
                    this.hue = hue;
                    this.getLogger().info("Connected to Hue bridge {} with {} lights", configuration.getHueBridgeIp(), lights.size());
                } catch (Exception exception) {
                    this.getLogger().warn("Failed to connect to Hue bridge {}, retrying in 30s: {}", configuration.getHueBridgeIp(), exception.getMessage());

                    try {
                        Thread.sleep(30000);
                    } catch (InterruptedException interruptedException) {
                        return;
                    }
                }
            }
        });
    }

    @Override
    public void onDisable() {
        this.entertainmentManager.stop();
    }

    @Nullable
    public Light getLightByName(String lightName) {
        return this.lights.stream().filter(light -> light.getName().equals(lightName)).findFirst().orElse(null);
    }

    public void setLightState(Light light, boolean on) {
        light.setState(new UpdateState().on(on));
    }

    @Nullable
    public Group getRoomByName(String roomName) {
        if (this.hue == null) return null;

        try {
            return this.hue.getRoomByName(roomName).orElse(null);
        } catch (Exception exception) {
            this.getLogger().warn("Failed to fetch Hue room {}: {}", roomName, exception.getMessage());
            return null;
        }
    }

    public void setScene(Group room, String sceneName) {
        if (room == null) return;

        try {
            room.getSceneByName(sceneName).ifPresent(Scene::activate);
        } catch (Exception exception) {
            this.getLogger().warn("Failed to activate Hue scene {}: {}", sceneName, exception.getMessage());
        }
    }

    public void restoreSceneInstant(Group room, String sceneName) {
        this.entertainmentManager.stop();

        Scene scene;
        try {
            scene = room.getSceneByName(sceneName).orElse(null);
        } catch (Exception exception) {
            this.getLogger().warn("Failed to fetch Hue scene {}: {}", sceneName, exception.getMessage());
            return;
        }
        if (scene == null) return;

        JsonObject recall = new JsonObject();
        recall.addProperty("action", "active");
        recall.addProperty("duration", 0);

        JsonObject body = new JsonObject();
        body.add("recall", recall);

        this.requestResource("PUT", "scene/" + scene.getId(), body, scene.getName());
    }

    public HttpsURLConnection openResourceConnection(String resource) throws Exception {
        DefaultConfiguration configuration = Deamon.getDefaultConfiguration();

        HttpsURLConnection connection = (HttpsURLConnection) URI.create("https://" + configuration.getHueBridgeIp() + "/clip/v2/resource/" + resource).toURL().openConnection();
        connection.setSSLSocketFactory(this.socketFactory);
        connection.setHostnameVerifier((hostname, session) -> true);
        connection.setRequestProperty("hue-application-key", configuration.getHueBridgeToken());
        connection.setRequestProperty("Content-Type", "application/json");
        return connection;
    }

    @Nullable
    public String requestResource(String method, String resource, @Nullable JsonObject body, String name) {
        try {
            HttpsURLConnection connection = this.openResourceConnection(resource);
            connection.setConnectTimeout(2000);
            connection.setReadTimeout(2000);
            connection.setRequestMethod(method);

            if (body != null) {
                connection.setDoOutput(true);
                try (OutputStream outputStream = connection.getOutputStream()) {
                    outputStream.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }

            int status = connection.getResponseCode();
            InputStream inputStream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            if (inputStream == null) return null;

            try (inputStream) {
                String response = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
                if (status >= 400) {
                    this.getLogger().warn("Hue bridge returned {} for {}: {}", status, name, response);
                    return null;
                }
                return response;
            }
        } catch (Exception exception) {
            this.getLogger().warn("Failed to update Hue {}: {}", name, exception.getMessage());
            return null;
        }
    }
}
