package com.jazzkuh.m0nitor.framework.auron.triggers;

import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.enums.TriggerType;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ButtonTrigger {
    public final ControlButton controlButton;
    public TriggerType triggerType;
}
