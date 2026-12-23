package com.jazzkuh.m0nitor.modules.auron.triggers.module;

import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.framework.auron.objects.Module;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.enums.ModuleButton;
import com.jazzkuh.m0nitor.framework.auron.actions.TriggerAction;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;

public class SubBusTrigger extends TriggerAction {

    private final Module module;
    private final ModuleButton moduleButton;

    public SubBusTrigger(int channel, ModuleButton moduleButton) {
        Module module = this.auronModule.getModules().get(channel);
        if (module == null) {
            throw new IllegalArgumentException("Module not found for channel: " + channel);
        }

        this.module = module;
        this.moduleButton = moduleButton;
    }

    @Override
	public void process() {
        if (this.module.isSub()) {
            EmberLedUtil.writeStaticLed(this.auronModule, this.moduleButton, ControlLedColor.OFF);

            JsonObject object = new JsonObject();
            object.addProperty("sub", false);

            JsonObject param = new JsonObject();
            param.add("module_" + this.module.getChannelId(), object);
            this.auronModule.sendToSocket("set_config_route", param);
        } else {
            EmberLedUtil.writeStaticLed(this.auronModule, this.moduleButton, ControlLedColor.YELLOW);

            JsonObject object = new JsonObject();
            object.addProperty("sub", true);

            JsonObject param = new JsonObject();
            param.add("module_" + this.module.getChannelId(), object);
            this.auronModule.sendToSocket("set_config_route", param);
        }
	}

	@Override
	public void startActions() {
        if (this.module.isSub()) {
            EmberLedUtil.writeStaticLed(this.auronModule, this.moduleButton, ControlLedColor.YELLOW);
        } else {
            EmberLedUtil.writeStaticLed(this.auronModule, this.moduleButton, ControlLedColor.OFF);
        }
	}
}
