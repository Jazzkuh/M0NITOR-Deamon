package com.jazzkuh.m0nitor.modules.auron.triggers.button;

import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.m0nitor.modules.hue.HueModule;
import io.github.zeroone3010.yahueapi.v2.Group;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class HueSceneTrigger extends TriggerAction {
	private final String scene;
	private final ControlButton activeButton;

	@Override
	public void process() {
		HueModule hueModule = this.auronModule.getHueModule();
		Group room = hueModule.getRoomByName("Studio");
		if (room == null) return;

		for (ControlButton button : this.auronModule.getHueButtons()) {
			if (button == this.activeButton) {
				EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.YELLOW);
				continue;
			}

			EmberLedUtil.writeStaticLed(this.auronModule, button, ControlLedColor.OFF);
		}

		hueModule.setLastButton(this.activeButton);
		hueModule.setLastScene(this.getScene());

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

			boolean streaming = hueModule.getEntertainmentManager().isStreaming();

			this.auronModule.getEnabledButtons().remove("party_mode");
			this.auronModule.getLightEffectTask().stop();
			this.auronModule.getPartyModeTask().stop();

			if (!streaming) {
				hueModule.setScene(room, this.getScene());
			}
		} else {
			hueModule.setScene(room, this.getScene());
		}
	}
}
