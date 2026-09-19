package com.jazzkuh.m0nitor.modules.auron.trigger.button;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.button.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.button.ControlLedBlinkSpeed;
import com.jazzkuh.m0nitor.framework.auron.button.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.trigger.TriggerAction;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.m0nitor.utils.hue.HueController;
import io.github.zeroone3010.yahueapi.v2.Group;
import lombok.SneakyThrows;

public class FlashingToggleTrigger extends TriggerAction {
	@Override
	@SneakyThrows
	public void process() {
		HueController hueController = Deamon.getInstance().getHueController();
		Group room = hueController.getRoomByName("Studio");

		if (!auronModule.getEnabledButtons().contains("flashing")) {
            for (ControlButton button : Deamon.getModuleManager().get(AuronModule.class).getHueButtons()) {
                EmberLedUtil.writeStaticLed(auronModule, button, ControlLedColor.OFF);
            }

            EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_6B, ControlLedColor.YELLOW);
            auronModule.getEnabledButtons().add("flashing");
		} else {
            for (ControlButton button : Deamon.getModuleManager().get(AuronModule.class).getHueButtons()) {
                if (button == hueController.getLastButton()) {
                    EmberLedUtil.writeStaticLed(auronModule, button, ControlLedColor.YELLOW);
                    continue;
                }

                EmberLedUtil.writeStaticLed(auronModule, button, ControlLedColor.OFF);
            }

			EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_6B, ControlLedColor.OFF);
            auronModule.getEnabledButtons().remove("flashing");
			hueController.setScene(room, hueController.getLastScene());
		}
	}

	@Override
	public void startActions() {
		if (!auronModule.getEnabledButtons().contains("flashing")) {
			EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_6B, ControlLedColor.OFF);
		} else {
            EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_6B, ControlLedColor.YELLOW);
        }
	}
}
