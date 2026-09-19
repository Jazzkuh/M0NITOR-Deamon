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

public class BrightLightsTrigger extends TriggerAction {
	@Override
	@SneakyThrows
	public void process() {
		HueController hueController = Deamon.getInstance().getHueController();
        Group room = hueController.getRoomByName("Studio");

		if (auronModule.getEnabledButtons().contains("bright_lights")) {
            for (ControlButton button : Deamon.getModuleManager().get(AuronModule.class).getHueButtons()) {
                if (button == hueController.getLastButton()) {
                    EmberLedUtil.writeStaticLed(auronModule, button, ControlLedColor.YELLOW);
                    continue;
                }

                EmberLedUtil.writeStaticLed(auronModule, button, ControlLedColor.OFF);
            }

            EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_7B, ControlLedColor.OFF);
            auronModule.getEnabledButtons().remove("bright_lights");
            hueController.setScene(room, hueController.getLastScene());
		} else {
            for (ControlButton button : Deamon.getModuleManager().get(AuronModule.class).getHueButtons()) {
                EmberLedUtil.writeStaticLed(auronModule, button, ControlLedColor.OFF);
            }

            EmberLedUtil.writeBlinkingLed(auronModule, ControlButton.LED_7B, ControlLedColor.RED, ControlLedColor.OFF, ControlLedBlinkSpeed.SLOW);
            auronModule.getEnabledButtons().add("bright_lights");
			hueController.setScene(room, "white");
		}
	}

	@Override
	public void startActions() {
		if (auronModule.getEnabledButtons().contains("bright_lights")) {
            EmberLedUtil.writeBlinkingLed(auronModule, ControlButton.LED_7B, ControlLedColor.RED, ControlLedColor.OFF, ControlLedBlinkSpeed.SLOW);
		} else {
            EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_7B, ControlLedColor.OFF);
		}
	}
}
