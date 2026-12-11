package com.tajinder.keycombo;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class MacroManager {
    private final List<RunningMacro> running = new ArrayList<>();
    private final Map<String, Boolean> wasTriggerDown = new HashMap<>();

    /** Keys we pressed and need to release after a short hold (ticks remaining). */
    private final Map<InputUtil.Key, Integer> pendingRelease = new HashMap<>();

    public void tick(MinecraftClient client) {
        // Release keys whose hold time has expired
        if (!pendingRelease.isEmpty()) {
            List<InputUtil.Key> toRelease = new ArrayList<>();
            for (Map.Entry<InputUtil.Key, Integer> entry : pendingRelease.entrySet()) {
                int left = entry.getValue() - 1;
                if (left <= 0) {
                    toRelease.add(entry.getKey());
                } else {
                    entry.setValue(left);
                }
            }
            for (InputUtil.Key key : toRelease) {
                pendingRelease.remove(key);
                safeSetPressed(key, false);
            }
        }

        if (client.player == null) {
            // Not in-game: clear running macros and trigger states
            running.clear();
            wasTriggerDown.clear();
            releaseAllPending();
            return;
        }

        // Don't trigger or run macros while a screen is open
        if (client.currentScreen != null) {
            running.clear();
            wasTriggerDown.clear();
            releaseAllPending();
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
                    running.add(new RunningMacro(macro, now));
                    if (client.player != null) {
                        client.player.sendMessage(
                                Text.literal("KeyCombo: " + macro.name).formatted(Formatting.DARK_AQUA),
                                true
                        );
                    }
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
        // Simulate a press: mark as pressed and increment click count, then release after 2 ticks.
        safeOnKeyPressed(key);
        safeSetPressed(key, true);
        // Hold for 2 ticks so the game reliably sees it.
        pendingRelease.put(key, 2);
    }

    private void releaseAllPending() {
        for (InputUtil.Key key : pendingRelease.keySet()) {
            safeSetPressed(key, false);
        }
        pendingRelease.clear();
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
        releaseAllPending();
    }

    private static class RunningMacro {
        final Macro macro;
        int index = 0;
        long nextRunAtMs;

        RunningMacro(Macro macro, long now) {
            this.macro = macro;
            this.nextRunAtMs = now; // run first step immediately
        }
    }
}
