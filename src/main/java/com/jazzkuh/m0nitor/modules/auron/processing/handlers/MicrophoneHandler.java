package com.jazzkuh.m0nitor.modules.auron.processing.handlers;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.framework.auron.AuronHandler;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.framework.auron.enums.TriggerType;
import com.jazzkuh.m0nitor.framework.auron.triggers.ChannelTrigger;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.modules.auron.registry.ChannelTriggerRegistry;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public final class MicrophoneHandler extends AuronHandler {

    private final AuronModule auronModule;

    @Override
    public boolean shouldProcess(String msg) {
        return msg.equalsIgnoreCase("on_on_air");
    }

    @Override
    public void process(String msg, JsonObject param) {
        for (Map.Entry<String, JsonElement> entry : param.entrySet()) {
            String onAirKey = entry.getKey();
            boolean onAir = entry.getValue().getAsBoolean();

            int channel = Integer.parseInt(onAirKey.replace("on_air", ""));
            if (channel != 1) return;

            TriggerAction triggerAction = ChannelTriggerRegistry.getAction(new ChannelTrigger(-1, onAir ? TriggerType.MICROPHONE_ON : TriggerType.MICROPHONE_OFF));
            if (triggerAction != null) {
                triggerAction.process();
                this.auronModule.getLogger().info("Triggered action for microphone {}: {}", onAirKey, triggerAction.getClass().getSimpleName());
            }
        }
    }
}
