package com.jazzkuh.m0nitor.modules.web.routes;

import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.web.Route;
import com.jazzkuh.m0nitor.modules.web.WebModule;
import com.jazzkuh.m0nitor.utils.hue.HueController;
import lombok.SneakyThrows;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;

import static spark.Spark.get;
import static spark.Spark.put;

public final class HueClipRoute {
    private final HueController hueController = Deamon.getInstance().getHueController();
    private final SSLSocketFactory socketFactory;

    @SneakyThrows
    public HueClipRoute(WebModule webModule) {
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

        spark.Route handler = (request, response) -> {
            if (!webModule.authorized(request, response)) {
                return response.body();
            }

            String resource = request.splat().length > 0 ? request.splat()[0] : "";
            if (!resource.matches("[a-z_]+(/[0-9a-f-]{36})?")) {
                response.status(400);
                response.body(getError("Invalid resource").toString());
                return response.body();
            }

            HttpsURLConnection connection = (HttpsURLConnection) new URL("https://" + this.hueController.getBridgeIp().trim() + "/clip/v2/resource/" + resource).openConnection();
            connection.setSSLSocketFactory(this.socketFactory);
            connection.setHostnameVerifier((hostname, session) -> true);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);
            connection.setRequestMethod(request.requestMethod());
            connection.setRequestProperty("hue-application-key", this.hueController.getBridgeToken().trim());
            connection.setRequestProperty("Content-Type", "application/json");

            if (request.requestMethod().equals("PUT")) {
                connection.setDoOutput(true);
                try (OutputStream outputStream = connection.getOutputStream()) {
                    outputStream.write(request.bodyAsBytes());
                }
            }

            int status = connection.getResponseCode();
            InputStream inputStream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            response.status(status);
            response.type("application/json");
            if (inputStream == null) {
                response.body(getError("Bridge returned no body").toString());
                return response.body();
            }

            try (inputStream) {
                return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
        };

        get(Route.HUE_CLIP.getPath(), handler);
        put(Route.HUE_CLIP.getPath(), handler);
    }

    public JsonObject getError(String message) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("success", false);
        jsonObject.addProperty("message", message);
        return jsonObject;
    }
}
