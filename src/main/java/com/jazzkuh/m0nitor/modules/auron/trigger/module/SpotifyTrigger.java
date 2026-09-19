package com.jazzkuh.m0nitor.modules.auron.trigger.module;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.button.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.button.ModuleButton;
import com.jazzkuh.m0nitor.framework.auron.trigger.TriggerAction;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import lombok.SneakyThrows;

public class SpotifyTrigger extends TriggerAction {

    private final AuronModule auronModule = Deamon.getModuleManager().get(AuronModule.class);
    private final ModuleButton moduleButton;

    public SpotifyTrigger(ModuleButton moduleButton) {
        this.moduleButton = moduleButton;
    }

    @Override
	@SneakyThrows
	public void process() {
        if (auronModule.getEnabledButtons().contains("disable_spotify_fader")) {
            EmberLedUtil.writeStaticLed(auronModule, moduleButton, ControlLedColor.OFF);
            auronModule.getEnabledButtons().remove("disable_spotify_fader");
        } else {
            EmberLedUtil.writeStaticLed(auronModule, moduleButton, ControlLedColor.RED);
            auronModule.getEnabledButtons().add("disable_spotify_fader");
        }
	}

	@Override
	public void startActions() {
        if (auronModule.getEnabledButtons().contains("disable_spotify_fader")) {
            EmberLedUtil.writeStaticLed(auronModule, moduleButton, ControlLedColor.RED);
        } else {
            EmberLedUtil.writeStaticLed(auronModule, moduleButton, ControlLedColor.OFF);
        }
	}
}
