package com.jazzkuh.m0nitor.modules.auron.processing.handlers;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.framework.auron.AuronHandler;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.framework.auron.enums.TriggerType;
import com.jazzkuh.m0nitor.framework.auron.objects.Module;
import com.jazzkuh.m0nitor.framework.auron.triggers.ChannelTrigger;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.modules.auron.registry.ChannelTriggerRegistry;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public final class ModuleHandler extends AuronHandler {

    private final AuronModule auronModule;

    @Override
    public boolean shouldProcess(String msg) {
        return msg.equalsIgnoreCase("on_on");
    }

    @Override
    public void process(String msg, JsonObject param) {
        for (Map.Entry<String, JsonElement> entry : param.entrySet()) {
            int channelId = Integer.parseInt(entry.getKey().split("_")[1]);
            boolean active = entry.getValue().getAsBoolean();

            Module module = this.auronModule.getModules().get(channelId);
            module.setActive(active);

            ChannelTrigger channelTrigger = new ChannelTrigger(channelId, active ? TriggerType.CHANNEL_ON : TriggerType.CHANNEL_OFF);
            if (!module.isFaderActive()) {
                channelTrigger = new ChannelTrigger(channelId, active ? TriggerType.CHANNEL_ON_FADER_OFF : TriggerType.CHANNEL_OFF_FADER_OFF);
            }

            TriggerAction triggerAction = ChannelTriggerRegistry.getAction(channelTrigger);
            if (triggerAction != null) {
                triggerAction.process();
                this.auronModule.getLogger().info("Triggered action for channel {}: {}", channelId, triggerAction.getClass().getSimpleName());
            }
        }
    }
}
