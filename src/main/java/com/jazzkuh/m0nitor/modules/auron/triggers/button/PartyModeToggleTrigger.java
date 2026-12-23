package com.jazzkuh.m0nitor.modules.auron.triggers.button;

import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.m0nitor.modules.hue.HueModule;

public class PartyModeToggleTrigger extends TriggerAction {
	@Override
	public void process() {
		HueModule hueModule = this.auronModule.getHueModule();

		if (!this.auronModule.getEnabledButtons().contains("party_mode")) {
            for (ControlButton button : this.auronModule.getHueButtons()) {
                EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.OFF);
            }

            EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_6B, ControlLedColor.YELLOW);
            this.auronModule.getEnabledButtons().add("party_mode");
		} else {
            for (ControlButton button : this.auronModule.getHueButtons()) {
                if (button == hueModule.getLastButton()) {
                    EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.YELLOW);
                    continue;
                }

                EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.OFF);
            }

			EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_6B, ControlLedColor.OFF);
            this.auronModule.getEnabledButtons().remove("party_mode");
            this.auronModule.getPartyModeTask().stop();
		}
	}

	@Override
	public void startActions() {
		if (!this.auronModule.getEnabledButtons().contains("party_mode")) {
			EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_6B, ControlLedColor.OFF);
		} else {
            EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_6B, ControlLedColor.YELLOW);
        }
	}
}
