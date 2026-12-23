package com.jazzkuh.m0nitor.modules.auron.triggers.channel;

import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.modules.music.MusicModule;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import de.labystudio.spotifyapi.model.MediaKey;

public class MusicSkipStartTrigger extends TriggerAction {
	@Override
	public void process() {
		if (this.auronModule.getEnabledButtons().contains("disable_spotify_fader")) return;

		MusicModule musicModule = this.auronModule.getMusicModule();
		if (musicModule.isPlaying()) {
			EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_1A, ControlLedColor.RED);
			musicModule.pressMediaKey(MediaKey.PLAY_PAUSE);
		}

		EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_1A, ControlLedColor.GREEN);
		musicModule.pressMediaKey(MediaKey.NEXT);
	}
}
