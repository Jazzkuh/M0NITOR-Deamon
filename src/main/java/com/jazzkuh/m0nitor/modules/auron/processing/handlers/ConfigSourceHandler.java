package com.jazzkuh.m0nitor.modules.auron.processing.handlers;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.framework.auron.AuronHandler;
import com.jazzkuh.m0nitor.framework.auron.enums.ModuleSource;
import com.jazzkuh.m0nitor.framework.auron.objects.Module;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public final class ConfigSourceHandler extends AuronHandler {

    private final AuronModule auronModule;

    @Override
    public boolean shouldProcess(String msg) {
        return msg.equalsIgnoreCase("config_source");
    }

    @Override
    public void process(String msg, JsonObject param) {
        for (Map.Entry<String, JsonElement> entry : param.entrySet()) {
            if (!entry.getKey().startsWith("module_")) continue;
            int channelId = Integer.parseInt(entry.getKey().split("_")[1]);

            Module module = this.auronModule.getModules().get(channelId);
            if (module == null) continue;

            ModuleSource source = ModuleSource.fromIndex(entry.getValue().getAsInt());
            module.setSources(source);

            this.auronModule.getLogger().info("Module {} source updated: {}", channelId, source.getApiValue());
        }
    }
}
