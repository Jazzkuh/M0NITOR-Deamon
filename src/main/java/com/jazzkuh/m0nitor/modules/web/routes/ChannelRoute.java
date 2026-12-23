package com.jazzkuh.m0nitor.modules.web.routes;

import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.objects.Module;
import com.jazzkuh.m0nitor.framework.web.enums.Route;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.modules.web.WebModule;

import static spark.Spark.get;

public final class ChannelRoute {
    private final AuronModule auronModule = Deamon.getModuleManager().get(AuronModule.class);

    public ChannelRoute(WebModule webModule) {
        get(Route.CHANNEL_STATE.getPath(), (request, response) -> {
            if (!webModule.authorized(request, response)) {
                return response.body();
            }

            int channel = Integer.parseInt(request.params(":channel"));
            Module module = this.auronModule.getModules().get(channel);
            if (module == null) {
                response.body(webModule.getError("Channel not found").toString());
                return response.body();
            }

            if (request.params(":state").equalsIgnoreCase("toggle")) {
                boolean state = module.isActive();
                JsonObject param = new JsonObject();
                param.addProperty("module_" + channel, !state);
                this.auronModule.sendToSocket("set_on", param);
                return "OK";
            }

            boolean state = Boolean.parseBoolean(request.params(":state"));
            JsonObject param = new JsonObject();
            param.addProperty("module_" + channel, state);
            this.auronModule.sendToSocket("set_on", param);

            response.body(webModule.getSuccess("Channel state updated").toString());
            return response.body();
        });
    }
}
