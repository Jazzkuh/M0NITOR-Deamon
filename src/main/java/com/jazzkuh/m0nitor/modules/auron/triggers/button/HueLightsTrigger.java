package com.jazzkuh.m0nitor.modules.auron.triggers.button;

import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.m0nitor.modules.hue.HueModule;
import io.github.zeroone3010.yahueapi.v2.Group;

public class HueLightsTrigger extends TriggerAction {
	@Override
	public void process() {
		HueModule hueModule = this.auronModule.getHueModule();

        Group room = hueModule.getRoomByName("Studio");
		if (room == null) return;

		if (room.isAnyOn()) {
			EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_8B, ControlLedColor.RED);
			room.turnOff();
		} else {
            EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_8B, ControlLedColor.GREEN);
            room.turnOn();
		}
	}

	@Override
	public void startActions() {
        EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_8B, ControlLedColor.GREEN);
	}
}
