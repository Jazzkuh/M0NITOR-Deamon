package com.jazzkuh.m0nitor.modules.web.routes;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.web.enums.Route;
import com.jazzkuh.m0nitor.modules.hue.HueModule;
import com.jazzkuh.m0nitor.modules.web.WebModule;

import javax.net.ssl.HttpsURLConnection;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import static spark.Spark.get;
import static spark.Spark.put;

public final class HueClipRoute {
    private final HueModule hueModule = Deamon.getModuleManager().get(HueModule.class);

    public HueClipRoute(WebModule webModule) {
        spark.Route handler = (request, response) -> {
            if (!webModule.authorized(request, response)) {
                return response.body();
            }

            String resource = request.splat().length > 0 ? request.splat()[0] : "";
            if (!resource.matches("[a-z_]+(/[0-9a-f-]{36})?")) {
                response.status(400);
                response.body(webModule.getError("Invalid resource").toString());
                return response.body();
            }

            HttpsURLConnection connection = this.hueModule.openResourceConnection(resource);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);
            connection.setRequestMethod(request.requestMethod());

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
                response.body(webModule.getError("Bridge returned no body").toString());
                return response.body();
            }

            try (inputStream) {
                return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
        };

        get(Route.HUE_CLIP.getPath(), handler);
        put(Route.HUE_CLIP.getPath(), handler);
    }
}
