package cn.moerain.celestia.setting.api;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

/**
 * Convenience facade passed to {@link SettingsCategory} content callbacks.
 *
 * <p>Most options can be declared with a translation key: the label uses the
 * key itself, the tooltip uses {@code key + ".tooltip"} and the value is
 * appended as {@code label: value}.</p>
 */
public final class SettingsContent {
    private final SettingsHost host;

    public SettingsContent(SettingsHost host) {
        this.host = host;
    }

    public Minecraft minecraft() {
        return host.minecraft();
    }

    public Options options() {
        return host.options();
    }

    @Nullable
    public Screen parent() {
        return host.parent();
    }

    public Screen screen() {
        return host.screen();
    }

    public int scroll() {
        return host.scroll();
    }

    public void scroll(int value) {
        host.scroll(value);
    }

    public int controlWidth() {
        return host.controlWidth();
    }

    public void setColumns(int columns) {
        host.setColumns(columns);
    }

    public void setControlWidth(int width) {
        host.setControlWidth(width);
    }

    public void section(Component title) {
        host.section(title);
    }

    public void section(String translationKey) {
        host.section(Component.translatable(translationKey));
    }

    public void heading(Component title) {
        host.section(title);
    }

    public void heading(String translationKey) {
        host.section(Component.translatable(translationKey));
    }

    public void line(Component text, int color) {
        host.line(text, color);
    }

    public void line(String translationKey, int color) {
        host.line(Component.translatable(translationKey), color);
    }

    public void custom(int height, SettingsHost.CustomRenderer renderer) {
        host.custom(height, renderer);
    }

    public void action(Component label, @Nullable Component tooltip, Runnable action) {
        host.action(label, tooltip, action);
    }

    public void action(String translationKey, Runnable action) {
        host.action(Component.translatable(translationKey),
                Component.translatable(translationKey + ".tooltip"), action);
    }

    public void disabledAction(String translationKey) {
        host.disabledAction(Component.translatable(translationKey),
                Component.translatable(translationKey + ".tooltip"));
    }

    public void toggle(Component label, @Nullable Component tooltip,
                       boolean value, Consumer<Boolean> setter) {
        host.toggle(label, tooltip, value, setter);
    }

    public void toggle(String translationKey, boolean value, Consumer<Boolean> setter) {
        host.toggle(Component.translatable(translationKey),
                Component.translatable(translationKey + ".tooltip"), value, setter);
    }

    public void cycle(Component label, @Nullable Component tooltip,
                      List<Component> values, int index, IntConsumer onChanged) {
        host.cycle(label, tooltip, values, index, onChanged);
    }

    public <T> void cycle(Component label, @Nullable Component tooltip,
                          List<T> values, T current,
                          Function<T, Component> labeler, Consumer<T> setter) {
        if (values.isEmpty()) {
            return;
        }
        int index = values.indexOf(current);
        if (index < 0) {
            index = 0;
        }
        List<Component> labels = values.stream().map(labeler).toList();
        host.cycle(label, tooltip, labels, index,
                next -> setter.accept(values.get(Math.floorMod(next, values.size()))));
    }

    public <T> void cycle(String translationKey, T[] values, T current,
                          Function<T, Component> labeler, Consumer<T> setter) {
        cycle(Component.translatable(translationKey),
                Component.translatable(translationKey + ".tooltip"),
                Arrays.asList(values), current, labeler, setter);
    }

    public <T> void cycle(String translationKey, List<T> values, T current,
                          Function<T, Component> labeler, Consumer<T> setter) {
        cycle(Component.translatable(translationKey),
                Component.translatable(translationKey + ".tooltip"),
                values, current, labeler, setter);
    }

    public void slider(String translationKey, int value, int min, int max, int step,
                       IntConsumer setter) {
        host.slider(Component.translatable(translationKey),
                Component.translatable(translationKey + ".tooltip"),
                value, min, max, step, setter);
    }

    public void slider(Component label, @Nullable Component tooltip,
                       int value, int min, int max, int step, IntConsumer setter) {
        host.slider(label, tooltip, value, min, max, step, setter);
    }

    public void add(AbstractWidget widget) {
        host.add(widget);
    }

    public void newLine() {
        host.newLine();
    }

    public void open(Screen screen) {
        host.open(Objects.requireNonNull(screen, "screen"));
    }

    public void refresh() {
        host.refresh();
    }
}
