package com.jazzkuh.m0nitor.modules.auron.registry;

import com.jazzkuh.m0nitor.framework.auron.triggers.ChannelTrigger;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.framework.auron.enums.TriggerType;
import com.jazzkuh.m0nitor.modules.auron.triggers.channel.OnAirLightTrigger;
import com.jazzkuh.m0nitor.modules.auron.triggers.channel.RegularLightTrigger;
import com.jazzkuh.m0nitor.modules.auron.triggers.channel.MusicPauseTrigger;
import com.jazzkuh.m0nitor.modules.auron.triggers.channel.MusicSkipStartTrigger;

import java.util.HashMap;
import java.util.Map;

public class ChannelTriggerRegistry {
	private static Map<ChannelTrigger, TriggerAction> triggers = new HashMap<>();
    private static final int spotifyChannel = 2;

	static {
		registerAction(new ChannelTrigger(TriggerType.MICROPHONE_ON), new OnAirLightTrigger());
		registerAction(new ChannelTrigger(TriggerType.MICROPHONE_OFF), new RegularLightTrigger());
		registerAction(new ChannelTrigger(spotifyChannel, TriggerType.MODULE_ACTIVE), new MusicSkipStartTrigger());
		registerAction(new ChannelTrigger(spotifyChannel, TriggerType.MODULE_INACTIVE), new MusicPauseTrigger());
	}

    public static void registerAction(ChannelTrigger channelTrigger, TriggerAction triggerAction) {
        triggers.put(channelTrigger, triggerAction);
    }

    public static TriggerAction getAction(ChannelTrigger channelTrigger) {
        return triggers.keySet().stream().filter(channelTrigger1 -> equals(channelTrigger1, channelTrigger)).map(triggers::get).findFirst().orElse(null);
    }
	private static boolean equals(ChannelTrigger channelTrigger, ChannelTrigger channelTrigger1) {
		return channelTrigger.getChannelId() == channelTrigger1.getChannelId() && channelTrigger.getTriggerType() == channelTrigger1.getTriggerType();
	}
}
