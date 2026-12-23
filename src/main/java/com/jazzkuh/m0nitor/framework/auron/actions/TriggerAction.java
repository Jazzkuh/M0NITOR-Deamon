package com.jazzkuh.m0nitor.framework.auron.actions;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;

public abstract class TriggerAction {
    protected final AuronModule auronModule = Deamon.getModuleManager().get(AuronModule.class);

    public abstract void process();

    public void startActions() {
    }
}
