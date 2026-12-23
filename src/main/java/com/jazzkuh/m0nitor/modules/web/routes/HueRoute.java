package com.jazzkuh.m0nitor.modules.web.routes;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.web.enums.Route;
import com.jazzkuh.m0nitor.modules.web.WebModule;
import com.jazzkuh.m0nitor.modules.hue.HueModule;
import io.github.zeroone3010.yahueapi.v2.Light;

import static spark.Spark.get;

public final class HueRoute {
    private final HueModule hueModule = Deamon.getModuleManager().get(HueModule.class);

    public HueRoute(WebModule webModule) {
        get(Route.HUE.getPath(), (request, response) -> {
            if (!webModule.authorized(request, response)) {
                return response.body();
            }

            String action = request.params(":action");
            String light = request.params(":light");

            Light hueLight = this.hueModule.getLightByName(light);
            if (hueLight == null) {
                response.body(webModule.getError("Light not found").toString());
                return response.body();
            }

            switch (action.toLowerCase()) {
                case "toggle":
                    this.hueModule.setLightState(hueLight, !hueLight.isOn());
                    break;
                case "on":
                    if (hueLight.isOn()) break;
                    this.hueModule.setLightState(hueLight, true);
                    break;
                case "off":
                    if (!hueLight.isOn()) break;
                    this.hueModule.setLightState(hueLight, false);
                    break;
                default:
                    response.body(webModule.getError("Invalid action").toString());
                    return response.body();
            }

            response.body(webModule.getSuccess("Hue light updated").toString());
            return response.body();
        });
    }
}
