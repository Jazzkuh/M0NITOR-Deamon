package com.jazzkuh.m0nitor.modules.web.routes;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.web.enums.Route;
import com.jazzkuh.m0nitor.modules.web.WebModule;
import com.jazzkuh.m0nitor.modules.hue.HueModule;
import io.github.zeroone3010.yahueapi.v2.Group;

import static spark.Spark.get;

public final class HueSceneRoute {
    private final HueModule hueModule = Deamon.getModuleManager().get(HueModule.class);

    public HueSceneRoute(WebModule webModule) {
        get(Route.HUE_SCENE.getPath(), (request, response) -> {
            if (!webModule.authorized(request, response)) {
                return response.body();
            }

            String room = request.params(":group");
            String scene = request.params(":scene");

            Group group = this.hueModule.getRoomByName(room);
            if (group == null) {
                response.body(webModule.getError("Room not found").toString());
                return response.body();
            }

            this.hueModule.setScene(group, scene);
            response.body(webModule.getSuccess("Hue light updated").toString());
            return response.body();
        });
    }
}
