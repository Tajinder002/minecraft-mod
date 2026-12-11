package com.tajinder.keycombo;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class MacroManager {
    private final List<RunningMacro> running = new ArrayList<>();
    private final Map<String, Boolean> wasTriggerDown = new HashMap<>();

    /** Keys we pressed and need to release on the next tick. */
    private final List<InputUtil.Key> pendingRelease = new ArrayList<>();

    public void tick(MinecraftClient client) {
        // Release keys we tapped last tick
        if (!pendingRelease.isEmpty()) {
            for (InputUtil.Key key : pendingRelease) {
                safeSetPressed(key, false);
            }
            pendingRelease.clear();
        }

        if (client.player == null) {
            // Not in-game: clear running macros and trigger states
            running.clear();
            wasTriggerDown.clear();
            return;
        }

        // Don't trigger or run macros while a screen is open (prevents firing in menus/chat)
        if (client.currentScreen != null) {
            // but still release pending keys (already done above) and clear running
            running.clear();
            wasTriggerDown.clear();
            return;
        }

        long now = System.currentTimeMillis();

        // Poll triggers
        List<Macro> macros = KeyComboMod.getConfig().macros;
        for (Macro macro : macros) {
            boolean down = isTriggerDown(client, macro);
            boolean wasDown = wasTriggerDown.getOrDefault(macro.id, false);
            wasTriggerDown.put(macro.id, down);

            if (macro.enabled && down && !wasDown) {
                // rising edge
                if (!isMacroRunning(macro.id) && macro.steps != null && !macro.steps.isEmpty()) {
                    running.add(new RunningMacro(macro));
                }
            }
        }

        // Advance running macros
        Iterator<RunningMacro> it = running.iterator();
        while (it.hasNext()) {
            RunningMacro rm = it.next();
            if (!rm.macro.enabled) {
                it.remove();
                continue;
            }
            if (now >= rm.nextRunAtMs) {
                if (rm.index >= rm.macro.steps.size()) {
                    it.remove();
                    continue;
                }
                MacroStep step = rm.macro.steps.get(rm.index);
                tapKey(step.toInputKey());
                rm.index++;
                rm.nextRunAtMs = now + Math.max(0, step.delayMs);
                if (rm.index >= rm.macro.steps.size()) {
                    // finished; will be removed next iteration when time passes or now
                    it.remove();
                }
            }
        }
    }

    private boolean isMacroRunning(String macroId) {
        for (RunningMacro rm : running) {
            if (rm.macro.id.equals(macroId)) return true;
        }
        return false;
    }

    private boolean isTriggerDown(MinecraftClient client, Macro macro) {
        InputUtil.Key key = macro.triggerKey();
        if (key == null || key.equals(InputUtil.UNKNOWN_KEY)) return false;

        long handle = client.getWindow().getHandle();
        if (key.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(handle, key.getCode()) == GLFW.GLFW_PRESS;
        } else if (key.getCategory() == InputUtil.Type.KEYSYM) {
            return GLFW.glfwGetKey(handle, key.getCode()) == GLFW.GLFW_PRESS;
        }
        return false;
    }

    private void tapKey(InputUtil.Key key) {
        if (key == null || key.equals(InputUtil.UNKNOWN_KEY)) return;
        // Simulate a press: mark as pressed and increment click count, then release next tick.
        safeOnKeyPressed(key);
        safeSetPressed(key, true);
        pendingRelease.add(key);
    }

    private void safeSetPressed(InputUtil.Key key, boolean pressed) {
        try {
            KeyBinding.setKeyPressed(key, pressed);
        } catch (Throwable t) {
            KeyComboMod.LOGGER.debug("Failed to setKeyPressed for {}: {}", key.getTranslationKey(), t.toString());
        }
    }

    private void safeOnKeyPressed(InputUtil.Key key) {
        try {
            KeyBinding.onKeyPressed(key);
        } catch (Throwable t) {
            KeyComboMod.LOGGER.debug("Failed to onKeyPressed for {}: {}", key.getTranslationKey(), t.toString());
        }
    }

    public void clear() {
        running.clear();
        wasTriggerDown.clear();
        pendingRelease.clear();
    }

    private static class RunningMacro {
        final Macro macro;
        int index = 0;
        long nextRunAtMs;

        RunningMacro(Macro macro) {
            this.macro = macro;
            this.nextRunAtMs = System.currentTimeMillis(); // run first step immediately
        }
    }
}
