package com.tajinder.keycombo.screen;

import com.tajinder.keycombo.KeyComboMod;
import com.tajinder.keycombo.Macro;
import com.tajinder.keycombo.MacroStep;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class MacroEditScreen extends Screen {
    private final Screen parent;
    private final Macro original;
    private final Macro working;

    private TextFieldWidget nameField;
    private ButtonWidget triggerKeyButton;

    private boolean capturingTrigger = false;
    private int capturingStepIndex = -1; // -1 = none

    private int stepScroll = 0;
    private static final int VISIBLE_STEPS = 5;
    private static final int STEP_ROW_H = 24;

    // Per-visible-row widgets we track (not strictly needed, but kept for clarity)
    private final List<TextFieldWidget> delayFields = new ArrayList<>();

    public MacroEditScreen(Screen parent, Macro macro) {
        super(Text.translatable("screen.keycombo.edit"));
        this.parent = parent;
        this.original = macro;
        this.working = macro.copy();
    }

    @Override
    protected void init() {
        super.init();
        rebuildWidgets();
    }

    private void scheduleRebuild() {
        if (this.client != null) {
            this.client.execute(this::rebuildWidgets);
        }
    }

    private void rebuildWidgets() {
        // preserve name field text if it exists
        String nameText = nameField != null ? nameField.getText() : working.name;

        this.clearChildren();
        delayFields.clear();

        int centerX = this.width / 2;
        int left = centerX - 170;
        int width = 340;

        // Name field
        nameField = new TextFieldWidget(this.textRenderer, left + 50, 28, width - 50, 20, Text.literal("Macro Name"));
        nameField.setMaxLength(48);
        nameField.setText(nameText);
        nameField.setChangedListener(s -> working.name = s.isEmpty() ? "Unnamed Macro" : s);
        this.addDrawableChild(nameField);
        this.setInitialFocus(nameField);

        // Trigger key button
        triggerKeyButton = ButtonWidget.builder(triggerLabel(), btn -> {
            capturingTrigger = !capturingTrigger;
            capturingStepIndex = -1;
            scheduleRebuild();
        }).dimensions(left + 70, 54, width - 70, 20).build();
        this.addDrawableChild(triggerKeyButton);

        // Steps
        int stepsTop = 94;
        int maxOffset = Math.max(0, working.steps.size() - VISIBLE_STEPS);
        if (stepScroll > maxOffset) stepScroll = maxOffset;
        if (stepScroll < 0) stepScroll = 0;

        for (int i = 0; i < VISIBLE_STEPS; i++) {
            int stepIndex = stepScroll + i;
            if (stepIndex >= working.steps.size()) break;
            MacroStep step = working.steps.get(stepIndex);
            int y = stepsTop + i * STEP_ROW_H;

            final int capturedIndex = stepIndex;

            // Key capture button
            this.addDrawableChild(ButtonWidget.builder(stepKeyLabel(stepIndex, step), btn -> {
                if (capturingStepIndex == capturedIndex) {
                    capturingStepIndex = -1;
                } else {
                    capturingStepIndex = capturedIndex;
                    capturingTrigger = false;
                }
                scheduleRebuild();
            }).dimensions(left, y, 130, 20).build());

            // Delay field
            TextFieldWidget delayField = new TextFieldWidget(this.textRenderer, left + 180, y, 50, 20, Text.literal("Delay ms"));
            delayField.setMaxLength(6);
            delayField.setText(String.valueOf(step.delayMs));
            delayField.setChangedListener(s -> {
                try {
                    int v = Integer.parseInt(s.trim());
                    step.delayMs = Math.max(0, v);
                } catch (NumberFormatException ignored) {
                    // leave previous value until valid
                }
            });
            this.addDrawableChild(delayField);
            delayFields.add(delayField);

            // Move up
            this.addDrawableChild(ButtonWidget.builder(Text.literal("▲"), btn -> {
                if (capturedIndex > 0) {
                    MacroStep tmp = working.steps.get(capturedIndex - 1);
                    working.steps.set(capturedIndex - 1, working.steps.get(capturedIndex));
                    working.steps.set(capturedIndex, tmp);
                    if (capturingStepIndex == capturedIndex) capturingStepIndex = capturedIndex - 1;
                    else if (capturingStepIndex == capturedIndex - 1) capturingStepIndex = capturedIndex;
                    scheduleRebuild();
                }
            }).dimensions(left + 236, y, 20, 20).build());

            // Move down
            this.addDrawableChild(ButtonWidget.builder(Text.literal("▼"), btn -> {
                if (capturedIndex < working.steps.size() - 1) {
                    MacroStep tmp = working.steps.get(capturedIndex + 1);
                    working.steps.set(capturedIndex + 1, working.steps.get(capturedIndex));
                    working.steps.set(capturedIndex, tmp);
                    if (capturingStepIndex == capturedIndex) capturingStepIndex = capturedIndex + 1;
                    else if (capturingStepIndex == capturedIndex + 1) capturingStepIndex = capturedIndex;
                    scheduleRebuild();
                }
            }).dimensions(left + 258, y, 20, 20).build());

            // Remove
            this.addDrawableChild(ButtonWidget.builder(Text.literal("X").formatted(Formatting.RED), btn -> {
                working.steps.remove(capturedIndex);
                if (capturingStepIndex == capturedIndex) capturingStepIndex = -1;
                else if (capturingStepIndex > capturedIndex) capturingStepIndex--;
                scheduleRebuild();
            }).dimensions(left + 280, y, 20, 20).build());
        }

        // Step scroll
        int scrollX = left + width + 6;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("▲"), btn -> {
            if (stepScroll > 0) { stepScroll--; scheduleRebuild(); }
        }).dimensions(scrollX, stepsTop, 20, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("▼"), btn -> {
            int max = Math.max(0, working.steps.size() - VISIBLE_STEPS);
            if (stepScroll < max) { stepScroll++; scheduleRebuild(); }
        }).dimensions(scrollX, stepsTop + (VISIBLE_STEPS - 1) * STEP_ROW_H, 20, 20).build());

        // Quick-pick buttons when capturing (makes mouse selection easy)
        if (capturingTrigger || capturingStepIndex >= 0) {
            int pickY = stepsTop + VISIBLE_STEPS * STEP_ROW_H + 8;
            int px = centerX - 206;
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Left Click"), btn -> {
                applyCapturedKey(InputUtil.Type.MOUSE.createFromCode(GLFW.GLFW_MOUSE_BUTTON_LEFT));
            }).dimensions(px, pickY, 74, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Right Click"), btn -> {
                applyCapturedKey(InputUtil.Type.MOUSE.createFromCode(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
            }).dimensions(px + 78, pickY, 78, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Middle Click"), btn -> {
                applyCapturedKey(InputUtil.Type.MOUSE.createFromCode(GLFW.GLFW_MOUSE_BUTTON_MIDDLE));
            }).dimensions(px + 160, pickY, 82, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Unbind").formatted(Formatting.RED), btn -> {
                applyCapturedKey(InputUtil.UNKNOWN_KEY);
            }).dimensions(px + 246, pickY, 54, 20).build());
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), btn -> {
                capturingTrigger = false;
                capturingStepIndex = -1;
                scheduleRebuild();
            }).dimensions(px + 304, pickY, 56, 20).build());
        }

        // Add step / bottom buttons
        int bottomY = stepsTop + VISIBLE_STEPS * STEP_ROW_H + 32;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add Step"), btn -> {
            working.steps.add(new MacroStep());
            // scroll to show new step
            stepScroll = Math.max(0, working.steps.size() - VISIBLE_STEPS);
            scheduleRebuild();
        }).dimensions(centerX - 150, bottomY, 98, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Save"), btn -> {
            commitDelayFields();
            original.copyFrom(working);
            KeyComboMod.saveConfig();
            this.client.setScreen(parent);
        }).dimensions(centerX - 48, bottomY, 98, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), btn -> {
            this.client.setScreen(parent);
        }).dimensions(centerX + 54, bottomY, 98, 20).build());
    }

    private Text triggerLabel() {
        if (capturingTrigger) {
            return Text.literal("> Press a key... <").formatted(Formatting.YELLOW);
        }
        InputUtil.Key k = working.triggerKey();
        if (k.equals(InputUtil.UNKNOWN_KEY)) {
            return Text.literal("[Click to set trigger]").formatted(Formatting.RED);
        }
        return Text.literal(k.getLocalizedText().getString());
    }

    private Text stepKeyLabel(int index, MacroStep step) {
        if (capturingStepIndex == index) {
            return Text.literal("> Press a key... <").formatted(Formatting.YELLOW);
        }
        InputUtil.Key k = step.toInputKey();
        if (k.equals(InputUtil.UNKNOWN_KEY)) {
            return Text.literal("[Click to set key]").formatted(Formatting.RED);
        }
        return Text.literal(k.getLocalizedText().getString());
    }

    private void applyCapturedKey(InputUtil.Key key) {
        if (capturingTrigger) {
            working.triggerKeyTranslationKey = key.getTranslationKey();
            capturingTrigger = false;
        } else if (capturingStepIndex >= 0 && capturingStepIndex < working.steps.size()) {
            working.steps.get(capturingStepIndex).keyTranslationKey = key.getTranslationKey();
            capturingStepIndex = -1;
        } else {
            capturingTrigger = false;
            capturingStepIndex = -1;
        }
        scheduleRebuild();
    }

    private void commitDelayFields() {
        // Delay fields are committed via changed listeners; this is a hook for future validation.
    }

    @Override
    public void close() {
        // Treat ESC as "save & back" for convenience (when not capturing)
        commitDelayFields();
        original.copyFrom(working);
        KeyComboMod.saveConfig();
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }

    @Override
    public boolean keyPressed(KeyInput keyInput) {
        if (capturingTrigger || capturingStepIndex >= 0) {
            InputUtil.Key key = InputUtil.fromKeyCode(keyInput);
            if (key.getCode() == GLFW.GLFW_KEY_ESCAPE) {
                // Unbind
                if (capturingTrigger) {
                    working.triggerKeyTranslationKey = InputUtil.UNKNOWN_KEY.getTranslationKey();
                    capturingTrigger = false;
                } else {
                    if (capturingStepIndex >= 0 && capturingStepIndex < working.steps.size()) {
                        MacroStep step = working.steps.get(capturingStepIndex);
                        step.keyTranslationKey = InputUtil.UNKNOWN_KEY.getTranslationKey();
                    }
                    capturingStepIndex = -1;
                }
                scheduleRebuild();
                return true;
            }

            if (capturingTrigger) {
                working.triggerKeyTranslationKey = key.getTranslationKey();
                capturingTrigger = false;
            } else {
                if (capturingStepIndex < working.steps.size()) {
                    working.steps.get(capturingStepIndex).keyTranslationKey = key.getTranslationKey();
                }
                capturingStepIndex = -1;
            }
            scheduleRebuild();
            return true;
        }
        return super.keyPressed(keyInput);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (capturingTrigger || capturingStepIndex >= 0) {
            // Let widgets handle the click first (so buttons/fields still work).
            boolean handled = super.mouseClicked(click, doubled);
            if (handled) {
                return true;
            }
            // Click was on empty space while capturing: treat as mouse-button bind.
            InputUtil.Key key = InputUtil.Type.MOUSE.createFromCode(click.button());
            if (capturingTrigger) {
                working.triggerKeyTranslationKey = key.getTranslationKey();
                capturingTrigger = false;
                scheduleRebuild();
                return true;
            } else if (capturingStepIndex >= 0 && capturingStepIndex < working.steps.size()) {
                working.steps.get(capturingStepIndex).keyTranslationKey = key.getTranslationKey();
                capturingStepIndex = -1;
                scheduleRebuild();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        int left = centerX - 170;

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, centerX, 10, 0xFFFFFF);

        context.drawTextWithShadow(this.textRenderer, Text.literal("Name:"), left, 34, 0xAAAAAA);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Trigger Key:"), left, 60, 0xAAAAAA);

        context.drawTextWithShadow(this.textRenderer, Text.literal("Steps (run in order, top to bottom):").formatted(Formatting.WHITE),
                left, 82, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Delay after (ms)").formatted(Formatting.GRAY),
                left + 160, 82, 0xAAAAAA);

        if (working.steps.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("No steps yet. Add at least one step.").formatted(Formatting.YELLOW),
                    centerX, 120, 0xFFFF55);
        }

        // Step index labels
        int stepsTop = 94;
        for (int i = 0; i < VISIBLE_STEPS; i++) {
            int stepIndex = stepScroll + i;
            if (stepIndex >= working.steps.size()) break;
            int y = stepsTop + i * STEP_ROW_H;
            context.drawTextWithShadow(this.textRenderer, Text.literal("#" + (stepIndex + 1)).formatted(Formatting.DARK_GRAY),
                    left - 18, y + 6, 0x777777);
        }

        // scroll indicator
        int maxOffset = Math.max(0, working.steps.size() - VISIBLE_STEPS);
        if (maxOffset > 0) {
            String s = (stepScroll + 1) + "-" + Math.min(stepScroll + VISIBLE_STEPS, working.steps.size()) + "/" + working.steps.size();
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(s).formatted(Formatting.DARK_GRAY),
                    centerX, stepsTop + VISIBLE_STEPS * STEP_ROW_H + 2, 0x777777);
        }

        if (capturingTrigger || capturingStepIndex >= 0) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("Press any keyboard key now, or use the buttons above for mouse clicks.").formatted(Formatting.GOLD),
                    centerX, this.height - 14, 0xFFAA00);
        } else {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("Tip: set Trigger Key, add steps, set delay for each step. ESC saves.").formatted(Formatting.DARK_GRAY),
                    centerX, this.height - 14, 0x777777);
        }
    }
}
