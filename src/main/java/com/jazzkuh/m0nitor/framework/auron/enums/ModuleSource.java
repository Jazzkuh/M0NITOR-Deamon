package com.jazzkuh.m0nitor.framework.auron.enums;

import lombok.Getter;

@Getter
public enum ModuleSource {
    NONE(0, "none"),
    LINE(1, "line"),
    SLOT_1_CHANNEL_1(2, "slot 1 channel 1"),
    SLOT_1_CHANNEL_2(3, "slot 1 channel 2"),
    SLOT_2_CHANNEL_1(4, "slot 2 channel 1"),
    SLOT_2_CHANNEL_2(5, "slot 2 channel 2"),
    SLOT_2_CHANNEL_3(6, "slot 2 channel 3"),
    SLOT_2_CHANNEL_4(7, "slot 2 channel 4"),
    SLOT_2_CHANNEL_5(8, "slot 2 channel 5"),
    SLOT_2_CHANNEL_6(9, "slot 2 channel 6"),
    SLOT_2_CHANNEL_7(10, "slot 2 channel 7"),
    SLOT_2_CHANNEL_8(11, "slot 2 channel 8"),
    VOIP(12, "voip"),
    MIC(13, "mic"),
    BALANCED_LINE(14, "balanced line");

    private final int index;
    private final String apiValue;

    ModuleSource(int index, String apiValue) {
        this.index = index;
        this.apiValue = apiValue;
    }

    public static ModuleSource fromIndex(int index) {
        for (ModuleSource source : values()) {
            if (source.index == index) return source;
        }
        return NONE;
    }

    public static ModuleSource fromApiValue(String apiValue) {
        for (ModuleSource source : values()) {
            if (source.apiValue.equalsIgnoreCase(apiValue)) return source;
        }
        return NONE;
    }
}