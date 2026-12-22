package com.jazzkuh.m0nitor.modules.auron.trigger.button;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.button.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.button.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.trigger.TriggerAction;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.utils.Concurrency;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.m0nitor.utils.hue.HueController;
import io.github.zeroone3010.yahueapi.v2.Group;
import io.github.zeroone3010.yahueapi.v2.Scene;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.SneakyThrows;

import java.util.Optional;

@Getter
@AllArgsConstructor
public class HueSceneTrigger extends TriggerAction {
	private final String scene;
	private final ControlButton activeButton;
	@Override
	@SneakyThrows
	public void process() {
		HueController hueController = Deamon.getInstance().getHueController();
		Group room = hueController.getRoomByName("Studio");
		if (room == null) return;

		for (ControlButton button : Deamon.getModuleManager().get(AuronModule.class).getHueButtons()) {
			if (button == activeButton) {
				EmberLedUtil.writeStaticLed(auronModule, button, ControlLedColor.YELLOW);
				continue;
			}

			EmberLedUtil.writeStaticLed(auronModule, button, ControlLedColor.OFF);
		}

        hueController.setLastButton(activeButton);
		hueController.setLastScene(getScene());

		boolean partyMode = this.auronModule.getEnabledButtons().contains("party_mode");
		boolean lightEffect = this.auronModule.getLightEffectTask().getEffect() != null;

		if (this.auronModule.getEnabledButtons().contains("bright_lights")) {
			EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_7B, ControlLedColor.OFF);
			this.auronModule.getEnabledButtons().remove("bright_lights");
		}

		if (partyMode || lightEffect) {
			for (ControlButton button : this.auronModule.getLightEffectButtons()) {
				EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.OFF);
			}

			boolean streaming = hueController.getEntertainment().isStreaming();

			this.auronModule.getEnabledButtons().remove("party_mode");
			this.auronModule.getLightEffectTask().stop();
			this.auronModule.getPartyModeTask().stop();

			if (!streaming) {
				hueController.setScene(room, this.getScene());
			}
		} else {
			hueController.setScene(room, this.getScene());
		}
	}
}
