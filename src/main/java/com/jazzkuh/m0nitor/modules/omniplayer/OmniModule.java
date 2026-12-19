package com.jazzkuh.m0nitor.modules.omniplayer;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.channel.ChannelTrigger;
import com.jazzkuh.m0nitor.framework.auron.trigger.TriggerType;
import com.jazzkuh.m0nitor.modules.auron.registry.ChannelTriggerRegistry;
import com.jazzkuh.m0nitor.modules.omniplayer.gpio.GpioModule;
import com.jazzkuh.m0nitor.modules.omniplayer.trigger.*;
import com.jazzkuh.modulemanager.generic.GenericModule;
import com.jazzkuh.modulemanager.generic.GenericModuleManager;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OmniModule extends GenericModule {
    @Getter
    private GpioModule gpioModule;

    public OmniModule(GenericModuleManager owningManager) {
        super(owningManager);
    }

    @Override
    public void onLoad() {
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(5, TriggerType.MODULE_ACTIVE), new GpiOneTrigger());
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(5, TriggerType.MODULE_INACTIVE), new GpiTwoTrigger());
//
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(5, TriggerType.CHANNEL_ON_FADER_OFF), new GpiElevenTrigger());
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(5, TriggerType.CHANNEL_OFF_FADER_OFF), new GpiTwelveTrigger());
//
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(6, TriggerType.MODULE_ACTIVE), new GpiFiveTrigger());
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(6, TriggerType.MODULE_INACTIVE), new GpiSixTrigger());
//
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(7, TriggerType.MODULE_ACTIVE), new GpiSevenTrigger());
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(7, TriggerType.MODULE_INACTIVE), new GpiEightTrigger());
//
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(8, TriggerType.MODULE_ACTIVE), new GpiNineTrigger());
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(8, TriggerType.MODULE_INACTIVE), new GpiTenTrigger());
//
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(10, TriggerType.CHANNEL_ON_FADER_OFF), new GpiThirteenTrigger());
//        ChannelTriggerRegistry.registerAction(new ChannelTrigger(10, TriggerType.CHANNEL_OFF_FADER_OFF), new GpiFourteenTrigger());
    }

    @Override
    public void onEnable() {
//        gpioModule = new GpioModule("192.168.1.183", 4740);
//        gpioModule.setResponseHandler( response -> {
//            Deamon.getLogger().info("Received GPIO response: " + response);
//        });
//
//        gpioModule.connect();
    }

    @Override
    public void onDisable() {
//        gpioModule.disconnect();
    }
}
