package com.jazzkuh.m0nitor.utils;

import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedBlinkSpeed;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.framework.auron.enums.ModuleButton;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import lombok.experimental.UtilityClass;

/**
 * Utility for controlling Auron master control LEDs via Ember+ set_value
 * commands sent through the Auron WebSocket API.
 *
 * <p>Ember+ tree layout for keyboard control:</p>
 * <pre>
 *   0.2.4.{keyIndex}.0  →  State      (boolean)
 *   0.2.4.{keyIndex}.1  →  Blink mode (enum: 0=Static, 1=Slow, 2=Normal, 3=Fast)
 *   0.2.4.{keyIndex}.2  →  On color   (enum: 0=Off, 1=Red, 2=Green, 3=Yellow)
 *   0.2.4.{keyIndex}.3  →  Off color  (enum: 0=Off, 1=Red, 2=Green, 3=Yellow)
 * </pre>
 *
 * <p>Usage:</p>
 * <pre>
 *   EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_7A, ControlLedColor.GREEN);
 *   EmberLedUtil.writeBlinkingLed(auronModule, ControlButton.LED_7A, ControlLedColor.RED, ControlLedColor.OFF, ControlLedBlinkSpeed.SLOW);
 *   EmberLedUtil.writeAll(auronModule, ControlLedColor.OFF);
 * </pre>
 */
@UtilityClass
public class EmberLedUtil {
    public static void writeStaticLed(AuronModule module, ModuleButton button, ControlLedColor color) {
        sendSetValue(module, button.getEmberOnColorPath(), color.getEmberValue());
        sendSetValue(module, button.getEmberBlinkModePath(), ControlLedBlinkSpeed.STATIC.getEmberValue());
    }

    public static void writeAllModuleButtons(AuronModule module, ControlLedColor color) {
        for (ModuleButton button : ModuleButton.values()) {
            writeStaticLed(module, button, color);
        }
    }

    public static void writeStaticLed(AuronModule module, ControlButton button, ControlLedColor color) {
        sendSetValue(module, button.getEmberOnColorPath(), color.getEmberValue());
        sendSetValue(module, button.getEmberBlinkModePath(), ControlLedBlinkSpeed.STATIC.getEmberValue());
    }

    /**
     * Sets a blinking LED with two alternating colors and a blink speed.
     */
    public static void writeBlinkingLed(AuronModule module, ControlButton button,
                                        ControlLedColor onColor, ControlLedColor offColor,
                                        ControlLedBlinkSpeed speed) {
        sendSetValue(module, button.getEmberOnColorPath(), onColor.getEmberValue());
        sendSetValue(module, button.getEmberOffColorPath(), offColor.getEmberValue());
        sendSetValue(module, button.getEmberBlinkModePath(), speed.getEmberValue());
    }

    /**
     * Sets all A and B row buttons to a single static color.
     */
    public static void writeAll(AuronModule module, ControlLedColor color) {
        for (ControlButton button : ControlButton.values()) {
            writeStaticLed(module, button, color);
        }
    }

    private static void sendSetValue(AuronModule module, String path, int value) {
        JsonObject param = new JsonObject();
        param.addProperty("path", path);
        param.addProperty("value", value);
        module.sendToSocket("set_value", param);
    }
}
