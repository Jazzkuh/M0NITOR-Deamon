package com.jazzkuh.m0nitor.modules.auron.processing.handlers;

import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.Module;
import com.jazzkuh.m0nitor.framework.auron.ModuleSource;
import com.jazzkuh.m0nitor.framework.auron.AuronHandler;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;

import java.util.Map;

public class ConfigSourceHandler extends AuronHandler {
    private final AuronModule auronModule = Deamon.getModuleManager().get(AuronModule.class);

    @Override
    public boolean shouldProcess(String msg) {
        return msg.equalsIgnoreCase("config_source");
    }

    @Override
    public void process(String msg, JsonObject param) {
        for (Map.Entry<String, com.google.gson.JsonElement> entry : param.entrySet()) {
            if (!entry.getKey().startsWith("module_")) continue;
            int channelId = Integer.parseInt(entry.getKey().split("_")[1]);

            Module module = auronModule.getModules().get(channelId);
            if (module == null) continue;

            ModuleSource source = ModuleSource.fromIndex(entry.getValue().getAsInt());
            module.setSources(source);

            Deamon.getLogger().info("Module " + channelId + " source updated: " + source.getApiValue());
        }
    }
}