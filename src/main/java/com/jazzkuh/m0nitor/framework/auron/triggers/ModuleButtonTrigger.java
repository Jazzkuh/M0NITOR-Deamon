package com.jazzkuh.m0nitor.framework.auron.triggers;

import com.jazzkuh.m0nitor.framework.auron.enums.ModuleButton;
import com.jazzkuh.m0nitor.framework.auron.enums.TriggerType;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ModuleButtonTrigger {
    public final ModuleButton moduleButton;
    public TriggerType triggerType;
}
