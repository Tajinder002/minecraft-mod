package com.tajinder.keycombo.screen;

import com.tajinder.keycombo.KeyComboMod;
import com.tajinder.keycombo.Macro;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class KeyComboScreen extends Screen {
    private final Screen parent;
    private int scrollOffset = 0;
    private static final int ROWS_VISIBLE = 6;
    private static final int ROW_HEIGHT = 24;

    public KeyComboScreen(Screen parent) {
        super(Text.translatable("screen.keycombo.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        rebuildWidgets();
    }

    private void rebuildWidgets() {
        this.clearChildren();

        List<Macro> macros = KeyComboMod.getConfig().macros;
        int listTop = 40;
        int listLeft = this.width / 2 - 170;
        int listWidth = 340;

        // clamp scroll
        int maxOffset = Math.max(0, macros.size() - ROWS_VISIBLE);
        if (scrollOffset > maxOffset) scrollOffset = maxOffset;
        if (scrollOffset < 0) scrollOffset = 0;

        // Rows
        for (int i = 0; i < ROWS_VISIBLE; i++) {
            int index = scrollOffset + i;
            if (index >= macros.size()) break;
            Macro macro = macros.get(index);
            int y = listTop + i * ROW_HEIGHT;

            // Toggle enabled
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal(macro.enabled ? "ON" : "OFF").formatted(macro.enabled ? Formatting.GREEN : Formatting.RED),
                    btn -> {
                        macro.enabled = !macro.enabled;
                        KeyComboMod.saveConfig();
                        this.client.execute(this::rebuildWidgets);
                    }
            ).dimensions(listLeft, y, 36, 20).build());

            // Edit
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal("Edit"),
                    btn -> this.client.setScreen(new MacroEditScreen(this, macro))
            ).dimensions(listLeft + listWidth - 84, y, 40, 20).build());

            // Delete
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal("X").formatted(Formatting.RED),
                    btn -> {
                        KeyComboMod.getConfig().macros.removeIf(m -> m.id.equals(macro.id));
                        KeyComboMod.saveConfig();
                        this.client.execute(this::rebuildWidgets);
                    }
            ).dimensions(listLeft + listWidth - 40, y, 20, 20).build());
        }

        // Scroll buttons
        int scrollX = listLeft + listWidth + 6;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("▲"), btn -> {
            if (scrollOffset > 0) {
                scrollOffset--;
                this.client.execute(this::rebuildWidgets);
            }
        }).dimensions(scrollX, listTop, 20, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("▼"), btn -> {
            int max = Math.max(0, KeyComboMod.getConfig().macros.size() - ROWS_VISIBLE);
            if (scrollOffset < max) {
                scrollOffset++;
                this.client.execute(this::rebuildWidgets);
            }
        }).dimensions(scrollX, listTop + (ROWS_VISIBLE - 1) * ROW_HEIGHT, 20, 20).build());

        // Bottom buttons
        int bottomY = listTop + ROWS_VISIBLE * ROW_HEIGHT + 16;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("+ Add Macro"), btn -> {
            Macro m = new Macro();
            m.name = "Macro " + (KeyComboMod.getConfig().macros.size() + 1);
            KeyComboMod.getConfig().macros.add(m);
            KeyComboMod.saveConfig();
            this.client.setScreen(new MacroEditScreen(this, m));
        }).dimensions(this.width / 2 - 100, bottomY, 98, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), btn -> close())
                .dimensions(this.width / 2 + 2, bottomY, 98, 20).build());
    }

    @Override
    public void close() {
        KeyComboMod.saveConfig();
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 12, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Combine multiple keys into one trigger key (with delays)").formatted(Formatting.GRAY),
                this.width / 2, 24, 0xAAAAAA);

        List<Macro> macros = KeyComboMod.getConfig().macros;
        int listTop = 40;
        int listLeft = this.width / 2 - 170;
        int listWidth = 340;

        if (macros.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("No macros yet. Click \"+ Add Macro\" to create one.").formatted(Formatting.YELLOW),
                    this.width / 2, listTop + 50, 0xFFFF55);
        }

        for (int i = 0; i < ROWS_VISIBLE; i++) {
            int index = scrollOffset + i;
            if (index >= macros.size()) break;
            Macro macro = macros.get(index);
            int y = listTop + i * ROW_HEIGHT;

            String triggerName = macro.triggerKey().getLocalizedText().getString();
            boolean hasTrigger = !macro.triggerKey().equals(net.minecraft.client.util.InputUtil.UNKNOWN_KEY);
            boolean hasSteps = macro.steps != null && !macro.steps.isEmpty();
            String status = (!hasTrigger ? " [NO TRIGGER]" : "") + (!hasSteps ? " [NO STEPS]" : "");
            String label = macro.name + "  [" + triggerName + "]  " + macro.steps.size() + " step(s)" + status;
            if (label.length() > 42) {
                label = label.substring(0, 39) + "...";
            }
            int color = macro.enabled ? 0xFFFFFF : 0x888888;
            context.drawTextWithShadow(this.textRenderer, label, listLeft + 42, y + 6, color);
        }

        // scroll indicator
        int maxOffset = Math.max(0, macros.size() - ROWS_VISIBLE);
        if (maxOffset > 0) {
            String s = (scrollOffset + 1) + "-" + Math.min(scrollOffset + ROWS_VISIBLE, macros.size()) + "/" + macros.size();
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(s).formatted(Formatting.DARK_GRAY),
                    this.width / 2, listTop + ROWS_VISIBLE * ROW_HEIGHT + 4, 0x777777);
        }
    }
}
