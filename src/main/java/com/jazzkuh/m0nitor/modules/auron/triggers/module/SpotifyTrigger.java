package com.jazzkuh.m0nitor.modules.auron.triggers.module;

import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.enums.ModuleButton;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;

public class SpotifyTrigger extends TriggerAction {

    private final ModuleButton moduleButton;

    public SpotifyTrigger(ModuleButton moduleButton) {
        this.moduleButton = moduleButton;
    }

    @Override
	public void process() {
        if (this.auronModule.getEnabledButtons().contains("disable_spotify_fader")) {
            EmberLedUtil.writeStaticLed(this.auronModule, this.moduleButton, ControlLedColor.OFF);
            this.auronModule.getEnabledButtons().remove("disable_spotify_fader");
        } else {
            EmberLedUtil.writeStaticLed(this.auronModule, this.moduleButton, ControlLedColor.RED);
            this.auronModule.getEnabledButtons().add("disable_spotify_fader");
        }
	}

	@Override
	public void startActions() {
        if (this.auronModule.getEnabledButtons().contains("disable_spotify_fader")) {
            EmberLedUtil.writeStaticLed(this.auronModule, this.moduleButton, ControlLedColor.RED);
        } else {
            EmberLedUtil.writeStaticLed(this.auronModule, this.moduleButton, ControlLedColor.OFF);
        }
	}
}
