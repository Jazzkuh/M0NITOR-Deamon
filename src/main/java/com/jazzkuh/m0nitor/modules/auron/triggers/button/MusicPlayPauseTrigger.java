package com.jazzkuh.m0nitor.modules.auron.triggers.button;

import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.m0nitor.modules.music.MusicModule;
import de.labystudio.spotifyapi.model.MediaKey;

public class MusicPlayPauseTrigger extends TriggerAction {
	private final MusicModule musicModule = this.auronModule.getMusicModule();

	@Override
	public void process() {
		musicModule.pressMediaKey(MediaKey.PLAY_PAUSE);
	}

	@Override
	public void startActions() {
		if (musicModule.isPlaying()) {
			EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_1A, ControlLedColor.GREEN);
		} else {
			EmberLedUtil.writeStaticLed(this.auronModule, ControlButton.LED_1A, ControlLedColor.RED);
		}
	}
}
