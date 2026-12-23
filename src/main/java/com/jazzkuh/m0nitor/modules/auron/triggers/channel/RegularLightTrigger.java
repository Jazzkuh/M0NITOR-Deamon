package com.jazzkuh.m0nitor.modules.auron.triggers.channel;

import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.modules.lighting.LightingModule;

public class RegularLightTrigger extends TriggerAction {
	@Override
	public void process() {
		this.auronModule.setMicrophoneOn(-1);

		LightingModule lightingModule = this.auronModule.getLightingModule();
		if (lightingModule.getStudioLed() == null) return;

		lightingModule.setState(lightingModule.getStudioLed(), false);
	}
}
