package com.jazzkuh.m0nitor.modules.auron.processing.handlers;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.framework.auron.AuronHandler;
import com.jazzkuh.m0nitor.framework.auron.objects.Module;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public final class RouteHandler extends AuronHandler {

    private final AuronModule auronModule;

    @Override
    public boolean shouldProcess(String msg) {
        return msg.equalsIgnoreCase("on_config_route");
    }

    @Override
    public void process(String msg, JsonObject param) {
        for (Map.Entry<String, JsonElement> entry : param.entrySet()) {
            int channelId = Integer.parseInt(entry.getKey().split("_")[1]);
            JsonObject routes = entry.getValue().getAsJsonObject();
            this.auronModule.getLogger().info("Processing channel {}: {}", channelId, routes);

            String bus = routes.entrySet().iterator().next().getKey();
            boolean value = routes.get(bus).getAsBoolean();

            Module module = this.auronModule.getModules().get(channelId);
            switch (bus) {
                case "pgm" -> module.setPgm(value);
                case "sub" -> module.setSub(value);
                default -> this.auronModule.getLogger().info("Channel {} has an unknown routing: {}", channelId, bus);
            }
        }
    }
}
