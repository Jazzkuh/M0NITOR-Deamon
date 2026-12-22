package com.jazzkuh.m0nitor.modules.auron.trigger.button;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.button.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.button.ControlLedBlinkSpeed;
import com.jazzkuh.m0nitor.framework.auron.button.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.trigger.TriggerAction;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.m0nitor.utils.hue.HueController;
import lombok.SneakyThrows;

public class PartyModeToggleTrigger extends TriggerAction {
	@Override
	@SneakyThrows
	public void process() {
		HueController hueController = Deamon.getInstance().getHueController();

		if (!auronModule.getEnabledButtons().contains("party_mode")) {
            for (ControlButton button : Deamon.getModuleManager().get(AuronModule.class).getHueButtons()) {
                EmberLedUtil.writeStaticLed(auronModule, button, ControlLedColor.OFF);
            }

            EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_6B, ControlLedColor.YELLOW);
            auronModule.getEnabledButtons().add("party_mode");
		} else {
            for (ControlButton button : Deamon.getModuleManager().get(AuronModule.class).getHueButtons()) {
                if (button == hueController.getLastButton()) {
                    EmberLedUtil.writeStaticLed(auronModule, button, ControlLedColor.YELLOW);
                    continue;
                }

                EmberLedUtil.writeStaticLed(auronModule, button, ControlLedColor.OFF);
            }

			EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_6B, ControlLedColor.OFF);
            auronModule.getEnabledButtons().remove("party_mode");
            this.auronModule.getPartyModeTask().stop();
		}
	}

	@Override
	public void startActions() {
		if (!auronModule.getEnabledButtons().contains("party_mode")) {
			EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_6B, ControlLedColor.OFF);
		} else {
            EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_6B, ControlLedColor.YELLOW);
        }
	}
}
