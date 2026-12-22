package com.jazzkuh.m0nitor.modules.auron.trigger.button;

import com.jazzkuh.m0nitor.framework.auron.button.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.button.ControlLedBlinkSpeed;
import com.jazzkuh.m0nitor.framework.auron.button.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.trigger.TriggerAction;
import com.jazzkuh.m0nitor.modules.auron.tasks.LightEffectTask;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.SneakyThrows;

@Getter
@AllArgsConstructor
public class LightEffectTrigger extends TriggerAction {
	private final String effect;
	private final ControlButton activeButton;
	private final boolean pressed;

	@Override
	@SneakyThrows
	public void process() {
		LightEffectTask lightEffectTask = this.auronModule.getLightEffectTask();

		if (!this.pressed) {
			if (lightEffectTask.isHeld() && this.effect.equals(lightEffectTask.getEffect())) {
				EmberLedUtil.writeStaticLed(this.auronModule, this.activeButton, ControlLedColor.OFF);
				lightEffectTask.stop();
			}
			return;
		}

		if (this.auronModule.getEnabledButtons().contains("party_mode")) {
			for (ControlButton button : this.auronModule.getLightEffectButtons()) {
				EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.OFF);
			}

			EmberLedUtil.writeBlinkingLed(this.auronModule, this.activeButton, ControlLedColor.RED, ControlLedColor.OFF, ControlLedBlinkSpeed.FAST);
			lightEffectTask.start(this.effect, true);
			return;
		}

		for (ControlButton button : this.auronModule.getLightEffectButtons()) {
			EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.OFF);
		}

		if (this.effect.equals(lightEffectTask.getEffect()) && !lightEffectTask.isHeld()) {
			lightEffectTask.stop();
		} else {
			EmberLedUtil.writeStaticLed(this.auronModule, this.activeButton, ControlLedColor.RED);
			lightEffectTask.start(this.effect, false);
		}
	}

	@Override
	public void startActions() {
		EmberLedUtil.writeStaticLed(this.auronModule, this.activeButton, ControlLedColor.OFF);
	}
}
