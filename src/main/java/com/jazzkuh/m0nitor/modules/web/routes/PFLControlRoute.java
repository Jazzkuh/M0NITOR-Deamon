package com.jazzkuh.m0nitor.modules.web.routes;

import com.jazzkuh.m0nitor.framework.web.enums.Route;
import com.jazzkuh.m0nitor.modules.web.WebModule;

import static spark.Spark.get;

public final class PFLControlRoute {
    public PFLControlRoute(WebModule webModule) {
        get(Route.PFL_CONTROL.getPath(), (request, response) -> {
            if (!webModule.authorized(request, response)) {
                return response.body();
            }

            String value = request.params(":value");
            switch (value.toLowerCase()) {
                case "reset":
                    break;
                default:
                    response.body(webModule.getError("Invalid value").toString());
                    return response.body();
            }

            response.body(webModule.getSuccess("PFL Control updated").toString());
            return response.body();
        });
    }
}
