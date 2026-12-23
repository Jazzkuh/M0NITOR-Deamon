package com.jazzkuh.m0nitor.modules.auron.triggers.button;

import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.modules.music.MusicModule;
import de.labystudio.spotifyapi.model.MediaKey;

public class MusicPreviousTrigger extends TriggerAction {
	@Override
	public void process() {
		MusicModule musicModule = this.auronModule.getMusicModule();
		musicModule.pressMediaKey(MediaKey.PREV);
	}
}
