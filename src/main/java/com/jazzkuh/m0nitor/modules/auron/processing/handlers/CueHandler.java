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
public final class CueHandler extends AuronHandler {

    private final AuronModule auronModule;

    @Override
    public boolean shouldProcess(String msg) {
        return msg.equalsIgnoreCase("on_cue");
    }

    @Override
    public void process(String msg, JsonObject param) {
        for (Map.Entry<String, JsonElement> entry : param.entrySet()) {
            int channelId = Integer.parseInt(entry.getKey().split("_")[1]);
            boolean active = entry.getValue().getAsBoolean();

            Module module = this.auronModule.getModules().get(channelId);
            module.setCue(active);

            this.auronModule.getLogger().info("Fader: {}, Cue on: {}", channelId, active);

            TriggerType triggerType;
            if (active) {
                triggerType = module.isFaderActive() ? TriggerType.CUE_ON : TriggerType.FADER_OFF_CUE_ON;
            } else {
                triggerType = module.isFaderActive() ? TriggerType.CUE_OFF : TriggerType.FADER_OFF_CUE_OFF;
            }

            TriggerAction triggerAction = ChannelTriggerRegistry.getAction(new ChannelTrigger(channelId, triggerType));
            if (triggerAction != null) {
                triggerAction.process();
                this.auronModule.getLogger().info("Triggered action for channel {}: {}", channelId, triggerAction.getClass().getSimpleName());
            }
        }
    }
}
