package cn.moerain.celestia.setting.api;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * The widget-building surface exposed to a {@link SettingsCategory}. It is
 * implemented by the Celestia settings screen; categories never touch the
 * screen internals directly.
 */
public interface SettingsHost {
    Minecraft minecraft();

    Options options();

    @Nullable
    Screen parent();

    /** The screen currently rendering this category. */
    Screen screen();

    /** Current vertical scroll offset of the content area. */
    int scroll();

    /** Restores a scroll offset; clamped by the next layout pass. */
    void scroll(int value);

    /** Width available for one control in the current column. */
    int controlWidth();

    /** Overrides how many controls fit in one row (1-4). */
    void setColumns(int columns);

    /** Caps the width of a single control, e.g. for long Sodium labels. */
    void setControlWidth(int width);

    void section(Component title);

    void line(Component text, int color);

    /** Reserves a block inside the content grid and draws it every frame. */
    void custom(int height, CustomRenderer renderer);

    void action(Component label, @Nullable Component tooltip, Runnable action);

    void disabledAction(Component label, @Nullable Component tooltip);

    /** A toggle button showing {@code label: On/Off}. */
    void toggle(Component label, @Nullable Component tooltip, boolean value,
                Consumer<Boolean> setter);

    /** A cycling button showing {@code label: values[index]}. */
    void cycle(Component label, @Nullable Component tooltip,
               List<Component> values, int index, IntConsumer onChanged);

    void slider(Component label, @Nullable Component tooltip,
                int value, int min, int max, int step, IntConsumer onChanged);

    /** Places a fully custom widget into the next free grid slot. */
    void add(AbstractWidget widget);

    void newLine();

    void open(Screen screen);

    void refresh();

    @FunctionalInterface
    interface CustomRenderer {
        void render(GuiGraphicsExtractor graphics, int x, int y, int width);
    }
}
