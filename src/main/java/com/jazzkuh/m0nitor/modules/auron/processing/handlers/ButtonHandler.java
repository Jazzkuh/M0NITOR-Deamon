package com.jazzkuh.m0nitor.modules.auron.processing.handlers;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.framework.auron.AuronHandler;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.enums.ModuleButton;
import com.jazzkuh.m0nitor.framework.auron.enums.TriggerType;
import com.jazzkuh.m0nitor.framework.auron.triggers.ButtonTrigger;
import com.jazzkuh.m0nitor.framework.auron.triggers.ModuleButtonTrigger;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.modules.auron.registry.ButtonTriggerRegistry;
import com.jazzkuh.m0nitor.modules.auron.registry.ModuleButtonTriggerRegistry;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import lombok.RequiredArgsConstructor;

import java.util.Map;

@RequiredArgsConstructor
public final class ButtonHandler extends AuronHandler {

    private final AuronModule auronModule;

    @Override
    public boolean shouldProcess(String msg) {
        return msg.equalsIgnoreCase("on_ctrl_key");
    }

    @Override
    public void process(String msg, JsonObject param) {
        for (Map.Entry<String, JsonElement> entry : param.entrySet()) {
            String key = entry.getKey();
            if (key == null) continue;

            if (key.startsWith("module_")) {
                JsonElement value = entry.getValue();
                String module = key.substring("module_".length());
                String switchKey = value.getAsJsonObject().keySet().iterator().next();

                ModuleButton moduleButton = ModuleButton.by(Integer.parseInt(module), switchKey);
                if (moduleButton == null) {
                    this.auronModule.getLogger().info("Unknown module button: {}", key);
                    continue;
                }

                boolean pressed = value.getAsJsonObject().get(switchKey).getAsBoolean();

                if (moduleButton.isHasPressedColor()) {
                    if (pressed) {
                        EmberLedUtil.writeStaticLed(this.auronModule, moduleButton, ControlLedColor.GREEN);
                    } else {
                        EmberLedUtil.writeStaticLed(this.auronModule, moduleButton, moduleButton.getDefaultLedColor());
                    }
                }

                this.auronModule.getLogger().info("Received module state change: {} = {}, Mapped Key: {}", key, value, switchKey);

                ModuleButtonTrigger moduleButtonTrigger = new ModuleButtonTrigger(moduleButton, pressed ? TriggerType.MODULE_BUTTON_PRESSED : TriggerType.MODULE_BUTTON_RELEASED);
                TriggerAction triggerAction = ModuleButtonTriggerRegistry.getAction(moduleButtonTrigger);

                if (triggerAction != null) {
                    triggerAction.process();
                    this.auronModule.getLogger().info("Triggered action for module button {}: {}", key, triggerAction.getClass().getSimpleName());
                }

                continue;
            }

            if (!key.startsWith("a_") && !key.startsWith("b_")) continue;
            ControlButton controlButton = ControlButton.valueOf("LED_" + Integer.parseInt(key.split("_")[1]) + (key.startsWith("a_") ? "A" : "B"));
            boolean pressed = entry.getValue().getAsBoolean();

            if (controlButton.isHasPressedColor()) {
                if (pressed) {
                    EmberLedUtil.writeStaticLed(this.auronModule, controlButton, ControlLedColor.GREEN);
                } else {
                    EmberLedUtil.writeStaticLed(this.auronModule, controlButton, controlButton.getDefaultLedColor());
                }
            }

            this.auronModule.getLogger().info("Button: {}, Pressed: {}, Mapped Key: {}", key, pressed, controlButton);

            ButtonTrigger buttonTrigger = new ButtonTrigger(controlButton, pressed ? TriggerType.BUTTON_PRESSED : TriggerType.BUTTON_RELEASED);
            TriggerAction triggerAction = ButtonTriggerRegistry.getAction(buttonTrigger);

            if (triggerAction != null) {
                triggerAction.process();
                this.auronModule.getLogger().info("Triggered action for button {}: {}", key, triggerAction.getClass().getSimpleName());
            }
        }
    }
}
