package com.tajinder.keycombo;

import net.minecraft.client.util.InputUtil;

/**
 * One step in a macro: which key to tap, and how long to wait after it (ms).
 */
public class MacroStep {
    /** Translation key for the InputUtil.Key, e.g. "key.keyboard.f" or "key.mouse.left". */
    public String keyTranslationKey;
    /** Delay in milliseconds to wait after this step runs. */
    public int delayMs;

    public MacroStep() {
        this.keyTranslationKey = InputUtil.UNKNOWN_KEY.getTranslationKey();
        this.delayMs = 100;
    }

    public MacroStep(String keyTranslationKey, int delayMs) {
        this.keyTranslationKey = keyTranslationKey;
        this.delayMs = Math.max(0, delayMs);
    }

    public InputUtil.Key toInputKey() {
        try {
            InputUtil.Key key = InputUtil.fromTranslationKey(keyTranslationKey);
            return key == null ? InputUtil.UNKNOWN_KEY : key;
        } catch (Exception e) {
            return InputUtil.UNKNOWN_KEY;
        }
    }

    public MacroStep copy() {
        return new MacroStep(keyTranslationKey, delayMs);
    }
}
