package com.jazzkuh.m0nitor.modules.auron.triggers.channel;

import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.modules.lighting.LightingModule;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

public class OnAirLightTrigger extends TriggerAction {
	@Override
	public void process() {
		LocalDateTime localDateTime = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
		long millis = localDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
		this.auronModule.setMicrophoneOn(millis);

		LightingModule lightingModule = this.auronModule.getLightingModule();
		if (lightingModule.getStudioLed() == null) return;

		lightingModule.setState(lightingModule.getStudioLed(), true);
	}
}
