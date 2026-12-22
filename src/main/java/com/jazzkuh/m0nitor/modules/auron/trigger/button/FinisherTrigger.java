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
public class FinisherTrigger extends TriggerAction {
	private final boolean pressed;

	@Override
	@SneakyThrows
	public void process() {
		LightEffectTask lightEffectTask = this.auronModule.getLightEffectTask();

		if (!this.pressed) {
			if ("blinder".equals(lightEffectTask.getEffect())) {
				EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_8A, ControlLedColor.OFF);
				lightEffectTask.stop();
			} else if ("finisher".equals(lightEffectTask.getEffect())) {
				lightEffectTask.release();
			}
			return;
		}

		if (!"finisher".equals(lightEffectTask.getEffect())) {
			for (ControlButton button : this.auronModule.getLightEffectButtons()) {
				EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.OFF);
			}

			EmberLedUtil.writeBlinkingLed(this.auronModule, ControlButton.LED_8A, ControlLedColor.RED, ControlLedColor.OFF, ControlLedBlinkSpeed.FAST);
			lightEffectTask.start("finisher", false);
		}

		lightEffectTask.hold();
	}

	@Override
	public void startActions() {
		EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_8A, ControlLedColor.OFF);
	}
}
