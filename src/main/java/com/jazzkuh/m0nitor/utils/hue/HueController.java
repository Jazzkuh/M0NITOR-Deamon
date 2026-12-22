package com.jazzkuh.m0nitor.utils.hue;

import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.button.ControlButton;
import com.jazzkuh.m0nitor.utils.Concurrency;
import com.jazzkuh.m0nitor.utils.FileUtils;
import io.github.zeroone3010.yahueapi.HueBridgeConnectionBuilder;
import io.github.zeroone3010.yahueapi.v2.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.SneakyThrows;

import javax.annotation.Nullable;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.awt.*;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class HueController {
    @Getter
    @Setter(AccessLevel.PRIVATE)
    private Hue hue;

    protected io.github.zeroone3010.yahueapi.Hue oldHue;

    @Getter
    @Setter(AccessLevel.PRIVATE)
    private Map<List<Light>, Group> lights = new HashMap<>();

    @Setter
    @Getter
    private String lastScene = "Osaka";

    @Setter
    @Getter
    private ControlButton lastButton = ControlButton.LED_1B;

    @Getter
    private final String bridgeIp;

    @Getter
    private final String bridgeToken;

    @Getter
    private final HueEntertainment entertainment = new HueEntertainment(this);

    private final SSLSocketFactory socketFactory;

    @SneakyThrows
    public HueController() {
        this.bridgeIp = FileUtils.readFileFromResources("hue-bridge-ip.txt");
        this.bridgeToken = FileUtils.readFileFromResources("hue-bridge-token.txt");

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

        Concurrency.async().execute(() -> {
            setHue(new Hue(bridgeIp, bridgeToken));
            oldHue = new io.github.zeroone3010.yahueapi.Hue(bridgeIp, bridgeToken);

            if (hue != null) {
                for (Group room : hue.getRooms().values()) {
                    lights.put(room.getLights().stream().toList(), room);
                }
            }
        });
    }

//    private void test() {
//        Room room = hue.getRooms().stream().toList().getFirst();
//        for (Light light : room.getLights()) {
//            light.setBrightness(100);
//            light.setState(State.builder().color(Color.of(255, 0, 0)).on());
//        }
//    }

    private void fetchToken(String bridgeIp) {
        CompletableFuture<String> apiKey = new HueBridgeConnectionBuilder(bridgeIp).initializeApiConnection("M0NITOR");
        apiKey.whenComplete((key, err) -> {
            Deamon.getLogger().info("Store this API key for future use: " + key);
        });
    }

    @Nullable
    public Light getLightByName(String lightName) {
        return lights.keySet().stream().flatMap(List::stream).filter(light -> light.getName().equals(lightName)).toList().getFirst();
    }

    public int getLightBrightness(Light light) {
        return oldHue.getAllLights().getLights().stream().filter(l -> l.getName().equals(light.getName())).toList().getFirst().getState().getBri();
    }

    public void setLightColor(Light light, Color color) {
        light.setState(new UpdateState().color(io.github.zeroone3010.yahueapi.Color.of(color.getRed(), color.getGreen(), color.getBlue())).brightness(100).on());
    }

    public void restoreSceneInstant(Group room, String sceneName) {
        this.entertainment.stop();

        Scene scene;
        try {
            scene = room.getSceneByName(sceneName).orElse(null);
        } catch (Exception exception) {
            Deamon.getLogger().warn("Failed to fetch Hue scene " + sceneName + ": " + exception.getMessage());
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

    @Nullable
    public String requestResource(String method, String resource, @Nullable JsonObject body, String name) {
        try {
            HttpsURLConnection connection = (HttpsURLConnection) new URL("https://" + this.bridgeIp.trim() + "/clip/v2/resource/" + resource).openConnection();
            connection.setSSLSocketFactory(this.socketFactory);
            connection.setHostnameVerifier((hostname, session) -> true);
            connection.setConnectTimeout(2000);
            connection.setReadTimeout(2000);
            connection.setRequestMethod(method);
            connection.setRequestProperty("hue-application-key", this.bridgeToken.trim());
            connection.setRequestProperty("Content-Type", "application/json");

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
                    Deamon.getLogger().warn("Hue bridge returned " + status + " for " + name + ": " + response);
                    return null;
                }
                return response;
            }
        } catch (Exception exception) {
            Deamon.getLogger().warn("Failed to update Hue " + name + ": " + exception.getMessage());
            return null;
        }
    }

    public void setLightState(Light light, boolean on) {
        light.setState(new UpdateState().on(on));
    }

    public void setLightBrightness(Light light, int brightness) {
        light.setBrightness(brightness);
    }

    public void setScene(Group room, String sceneName) {
        if (room == null) return;

        try {
            room.getSceneByName(sceneName).ifPresent(Scene::activate);
        } catch (Exception exception) {
            Deamon.getLogger().warn("Failed to activate Hue scene " + sceneName + ": " + exception.getMessage());
        }
    }

    @Nullable
    public Group getRoomByName(String roomName) {
        if (this.hue == null) return null;

        try {
            return this.hue.getRoomByName(roomName).orElse(null);
        } catch (Exception exception) {
            Deamon.getLogger().warn("Failed to fetch Hue room " + roomName + ": " + exception.getMessage());
            return null;
        }
    }
}
