package com.tajinder.keycombo;

import net.minecraft.client.util.InputUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A macro: one trigger key that fires a sequence of key steps.
 */
public class Macro {
    public String id;
    public String name;
    public String triggerKeyTranslationKey;
    public boolean enabled;
    public List<MacroStep> steps;

    public Macro() {
        this.id = UUID.randomUUID().toString();
        this.name = "New Macro";
        this.triggerKeyTranslationKey = InputUtil.UNKNOWN_KEY.getTranslationKey();
        this.enabled = true;
        this.steps = new ArrayList<>();
    }

    public InputUtil.Key triggerKey() {
        try {
            InputUtil.Key key = InputUtil.fromTranslationKey(triggerKeyTranslationKey);
            return key == null ? InputUtil.UNKNOWN_KEY : key;
        } catch (Exception e) {
            return InputUtil.UNKNOWN_KEY;
        }
    }

    public Macro copy() {
        Macro m = new Macro();
        m.id = this.id;
        m.name = this.name;
        m.triggerKeyTranslationKey = this.triggerKeyTranslationKey;
        m.enabled = this.enabled;
        m.steps = new ArrayList<>();
        for (MacroStep s : steps) {
            m.steps.add(s.copy());
        }
        return m;
    }

    public void copyFrom(Macro other) {
        this.id = other.id;
        this.name = other.name;
        this.triggerKeyTranslationKey = other.triggerKeyTranslationKey;
        this.enabled = other.enabled;
        this.steps = new ArrayList<>();
        for (MacroStep s : other.steps) {
            this.steps.add(s.copy());
        }
    }
}
