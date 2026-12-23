package com.jazzkuh.m0nitor.modules.auron.triggers.button;

import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedBlinkSpeed;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.m0nitor.modules.hue.HueModule;
import io.github.zeroone3010.yahueapi.v2.Group;

public class BrightLightsTrigger extends TriggerAction {
	@Override
	public void process() {
		HueModule hueModule = this.auronModule.getHueModule();
        Group room = hueModule.getRoomByName("Studio");

		if (this.auronModule.getEnabledButtons().contains("bright_lights")) {
            for (ControlButton button : this.auronModule.getHueButtons()) {
                if (button == hueModule.getLastButton()) {
                    EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.YELLOW);
                    continue;
                }

                EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.OFF);
            }

            EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_7B, ControlLedColor.OFF);
            this.auronModule.getEnabledButtons().remove("bright_lights");
            hueModule.setScene(room, hueModule.getLastScene());
		} else {
            for (ControlButton button : this.auronModule.getHueButtons()) {
                EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.OFF);
            }

            EmberLedUtil.writeBlinkingLed(this.auronModule, ControlButton.LED_7B, ControlLedColor.RED, ControlLedColor.OFF, ControlLedBlinkSpeed.SLOW);
            this.auronModule.getEnabledButtons().add("bright_lights");
			hueModule.setScene(room, "white");
		}
	}

	@Override
	public void startActions() {
		if (this.auronModule.getEnabledButtons().contains("bright_lights")) {
            EmberLedUtil.writeBlinkingLed(this.auronModule, ControlButton.LED_7B, ControlLedColor.RED, ControlLedColor.OFF, ControlLedBlinkSpeed.SLOW);
		} else {
            EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_7B, ControlLedColor.OFF);
		}
	}
}
