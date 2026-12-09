package cn.moerain.celestia.setting.client;

import cn.moerain.celestia.setting.CelestiaSettingScreen;
import cn.moerain.celestia.setting.api.SettingsCategory;
import cn.moerain.celestia.setting.api.SettingsContent;
import cn.moerain.celestia.setting.api.SettingsHost;
import cn.moerain.celestia.setting.api.SettingsRegistry;
import com.mojang.blaze3d.Blaze3D;
import dev.architectury.platform.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * The Celestia settings shell. It replaces the vanilla Options screen with a
 * sidebar layout and renders whatever categories mods registered in the
 * {@link SettingsRegistry}.
 */
public final class CelestiaSettingsScreen extends Screen implements SettingsHost {
    private static final int HEADER_BOTTOM = 38;
    private static final int PANEL_TOP = 44;
    private static final int CONTENT_TOP = 52;
    private static final int CATEGORY_HEADER_HEIGHT = 28;
    private static final int ROW = 24;
    private static final int GAP = 6;
    private static final int SIDEBAR_BUTTON_HEIGHT = 20;
    private static final int SIDEBAR_BUTTON_GAP = 5;

    private final Screen parent;
    private final Options gameOptions;
    private final List<TextLine> textLines = new ArrayList<>();
    private final List<CustomBlock> customBlocks = new ArrayList<>();
    private List<SettingsCategory> categories = List.of();
    private SettingsCategory category;
    private SettingsContent content;
    private int sidebarWidth;
    private int sidebarX;
    private int sidebarButtonWidth;
    private int contentX;
    private int contentWidth;
    private int contentBottom;
    private int contentHeight;
    private int columnWidth;
    private int columnCount;
    private int column;
    private int cursorY;
    private int scroll;

    public CelestiaSettingsScreen(@Nullable Screen parent, Options options) {
        super(Component.translatable("screen.celestias_setting_screen.title"));
        this.parent = parent;
        this.gameOptions = options;
    }

    /** Opens the shell with the default title; used by config-screen factories. */
    public static Screen createScreen(@Nullable Screen parent) {
        return new CelestiaSettingsScreen(parent, Minecraft.getInstance().options);
    }

    /**
     * Switches to a registered category by id. Used by the built-in mod browser
     * to jump to a mod's own settings page. Returns {@code false} when the id is
     * unknown.
     */
    public boolean openCategory(String id) {
        for (SettingsCategory value : categories) {
            if (value.id().equals(id)) {
                category = value;
                scroll = 0;
                rebuildWidgets();
                return true;
            }
        }
        return false;
    }

    @Override
    protected void init() {
        textLines.clear();
        customBlocks.clear();

        categories = SettingsRegistry.get().categories();
        if (categories.isEmpty()) {
            category = null;
        } else if (category == null || categories.stream().noneMatch(c -> c.id().equals(category.id()))) {
            category = categories.getFirst();
        }

        sidebarWidth = Math.clamp(width / 4, 108, 168);
        sidebarX = 10;
        sidebarButtonWidth = sidebarWidth - 20;
        contentX = sidebarWidth + 24;
        contentWidth = Math.max(120, width - contentX - 14);
        contentBottom = height - 12;
        columnCount = contentWidth >= 300
                ? Math.clamp(Math.max(2, contentWidth / 170), 2, 4)
                : 1;
        columnWidth = Math.min(220, (contentWidth - GAP * (columnCount - 1)) / columnCount);
        column = 0;
        cursorY = CONTENT_TOP + CATEGORY_HEADER_HEIGHT - scroll;

        addRenderableWidget(Button.builder(
                        Component.translatable("screen.celestias_setting_screen.back"),
                        button -> onClose())
                .bounds(10, 10, 82, 20)
                .tooltip(Tooltip.create(
                        Component.translatable("screen.celestias_setting_screen.back.tooltip")))
                .build());

        int y = PANEL_TOP + 10;
        for (SettingsCategory value : categories) {
            SettingsCategory target = value;
            Component label = Component.literal(
                    (category == target ? "\u25B6 " : "  ") + value.title().getString());
            Button button = Button.builder(label, pressed -> {
                        category = target;
                        scroll = 0;
                        rebuildWidgets();
                    })
                    .bounds(sidebarX, y, sidebarButtonWidth, SIDEBAR_BUTTON_HEIGHT)
                    .tooltip(Tooltip.create(value.tooltip()))
                    .build();
            addRenderableWidget(button);
            y += SIDEBAR_BUTTON_HEIGHT + SIDEBAR_BUTTON_GAP;
        }

        addRenderableWidget(Button.builder(
                        Component.translatable("screen.celestias_setting_screen.check_updates"),
                        button -> openUrl(minecraft, URI.create(SettingsRegistry.get().updateUrl())))
                .bounds(sidebarX, height - 30, sidebarButtonWidth, SIDEBAR_BUTTON_HEIGHT)
                .tooltip(Tooltip.create(
                        Component.translatable("screen.celestias_setting_screen.check_updates.tooltip")))
                .build());

        content = new SettingsContent(this);
        if (category != null) {
            try {
                category.build(content);
            } catch (RuntimeException error) {
                CelestiaSettingScreen.LOGGER.error("Could not build settings category {}",
                        category.id(), error);
            }
        }

        contentHeight = cursorY - (CONTENT_TOP + CATEGORY_HEADER_HEIGHT - scroll);
        if (column != 0) {
            contentHeight += ROW;
        }
        if (scroll > 0 && contentHeight <= viewportHeight()) {
            scroll = 0;
            rebuildWidgets();
        }
    }

    // ------------------------------------------------------------------
    // SettingsHost
    // ------------------------------------------------------------------

    @Override
    public Minecraft minecraft() {
        return minecraft;
    }

    @Override
    public Options options() {
        return gameOptions;
    }

    @Override
    @Nullable
    public Screen parent() {
        return parent;
    }

    @Override
    public Screen screen() {
        return this;
    }

    @Override
    public int scroll() {
        return scroll;
    }

    @Override
    public void scroll(int value) {
        scroll = Math.max(0, value);
    }

    @Override
    public int controlWidth() {
        return columnWidth;
    }

    @Override
    public void setColumns(int columns) {
        columnCount = Math.clamp(columns, 1, 4);
        columnWidth = Math.min(220, (contentWidth - GAP * (columnCount - 1)) / columnCount);
        column = 0;
    }

    @Override
    public void setControlWidth(int width) {
        columnWidth = Math.clamp(width, 60, contentWidth);
    }

    @Override
    public void section(Component title) {
        newLine();
        line(Component.literal("-> ").append(title), 0xFFF0F5FD);
        cursorY += 20;
    }

    @Override
    public void line(Component text, int color) {
        if (visible(cursorY, 10)) {
            textLines.add(new TextLine(text, contentX, cursorY, color));
        }
    }

    @Override
    public void custom(int height, CustomRenderer renderer) {
        newLine();
        int x = contentX;
        int y = cursorY;
        int blockWidth = columnWidth;
        if (visible(y, height)) {
            customBlocks.add(new CustomBlock(x, y, blockWidth, height, renderer));
        }
        cursorY += height + 2;
    }

    @Override
    public void action(Component label, @Nullable Component tooltip, Runnable action) {
        Button button = Button.builder(label, pressed -> action.run()).build();
        applyTooltip(button, tooltip);
        addControl(button);
    }

    @Override
    public void disabledAction(Component label, @Nullable Component tooltip) {
        Button button = Button.builder(label, pressed -> {
        }).build();
        button.active = false;
        applyTooltip(button, tooltip);
        addControl(button);
    }

    @Override
    public void toggle(Component label, @Nullable Component tooltip, boolean value,
                       Consumer<Boolean> setter) {
        boolean[] state = {value};
        Button button = Button.builder(optionLine(label, onOff(state[0])), pressed -> {
                    state[0] = !state[0];
                    pressed.setMessage(optionLine(label, onOff(state[0])));
                    setter.accept(state[0]);
                })
                .build();
        applyTooltip(button, tooltip);
        addControl(button);
    }

    @Override
    public void cycle(Component label, @Nullable Component tooltip,
                      List<Component> values, int index, IntConsumer onChanged) {
        if (values.isEmpty()) {
            return;
        }
        int[] current = {Math.clamp(index, 0, values.size() - 1)};
        Button button = Button.builder(optionLine(label, values.get(current[0])), pressed -> {
                    current[0] = (current[0] + 1) % values.size();
                    pressed.setMessage(optionLine(label, values.get(current[0])));
                    onChanged.accept(current[0]);
                })
                .build();
        applyTooltip(button, tooltip);
        addControl(button);
    }

    @Override
    public void slider(Component label, @Nullable Component tooltip,
                       int value, int min, int max, int step, IntConsumer onChanged) {
        addControl(new IntSlider(label, value, min, max, step, onChanged));
    }

    @Override
    public void add(AbstractWidget widget) {
        addControl(widget);
    }

    @Override
    public void newLine() {
        if (column != 0) {
            column = 0;
            cursorY += ROW;
        }
    }

    @Override
    public void open(Screen screen) {
        minecraft.gui.setScreen(screen);
    }

    @Override
    public void refresh() {
        rebuildWidgets();
    }

    // ------------------------------------------------------------------
    // Layout helpers
    // ------------------------------------------------------------------

    private void addControl(AbstractWidget widget) {
        int x = contentX + column * (columnWidth + GAP);
        boolean shown = visible(cursorY, 20);
        // Note: setRectangle is (width, height, x, y) in this version, unlike
        // the (x, y, width, height) ordering used by Button.Builder#bounds.
        widget.setRectangle(columnWidth, 20, x, cursorY);
        if (shown) {
            addRenderableWidget(widget);
        }
        column++;
        if (column >= columnCount) {
            column = 0;
            cursorY += ROW;
        }
    }

    private static Component optionLine(Component label, Component value) {
        return Component.translatable("screen.celestias_setting_screen.option_value", label, value);
    }

    private static Component onOff(boolean value) {
        return Component.translatable(value
                ? "screen.celestias_setting_screen.on"
                : "screen.celestias_setting_screen.off");
    }

    private static void applyTooltip(AbstractWidget widget, @Nullable Component tooltip) {
        if (tooltip != null && !tooltip.getString().isEmpty()) {
            widget.setTooltip(Tooltip.create(tooltip));
        }
    }

    private static void openUrl(Minecraft minecraft, URI uri) {
        try {
            Blaze3D.openUri(uri);
        } catch (RuntimeException error) {
            CelestiaSettingScreen.LOGGER.warn("Could not open {}", uri, error);
        }
    }

    private boolean visible(int y, int height) {
        return y >= CONTENT_TOP + CATEGORY_HEADER_HEIGHT - 2 && y + height <= contentBottom + 2;
    }

    private int viewportHeight() {
        return contentBottom - (CONTENT_TOP + CATEGORY_HEADER_HEIGHT);
    }

    // ------------------------------------------------------------------
    // Rendering and input
    // ------------------------------------------------------------------

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        graphics.fill(6, PANEL_TOP, sidebarWidth + 4, height - 8, 0x66101820);
        graphics.fill(sidebarWidth + 12, PANEL_TOP, width - 6, height - 8, 0x44101820);
        graphics.fill(6, HEADER_BOTTOM, width - 6, HEADER_BOTTOM + 1, 0xAA8B98AA);
        graphics.fill(6, PANEL_TOP, sidebarWidth + 4, PANEL_TOP + 1, 0x558B98AA);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        Component title = Component.translatable("screen.celestias_setting_screen.title");
        Component subtitle = Component.translatable("screen.celestias_setting_screen.subtitle");
        int titleWidth = font.width(title);
        int subtitleWidth = font.width(subtitle);
        int titleX = Math.max(100, width - 14 - titleWidth - 14 - subtitleWidth);
        graphics.text(font, title, titleX, 15, 0xFFF0F5FD, true);
        graphics.text(font, subtitle, titleX + titleWidth + 14, 15, 0xFF9FE7DF, false);

        if (category != null) {
            graphics.text(font, Component.literal("\u25B6 " + category.title().getString()),
                    contentX, CONTENT_TOP, 0xFFF0F5FD, true);
        }
        graphics.fill(contentX, CONTENT_TOP + 16, contentX + contentWidth, CONTENT_TOP + 17, 0x55A8B2C1);

        for (TextLine line : textLines) {
            graphics.text(font, line.text(), line.x(), line.y(), line.color(), false);
        }
        for (CustomBlock block : customBlocks) {
            block.renderer().render(graphics, block.x(), block.y(), block.width());
        }
        graphics.text(font, Component.translatable("screen.celestias_setting_screen.version",
                        Platform.getMod(CelestiaSettingScreen.MOD_ID).getVersion()),
                12, height - 44, 0xFF8B98AA, false);
        super.extractRenderState(graphics);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX < contentX || mouseX > contentX + contentWidth) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        int max = Math.max(0, contentHeight - viewportHeight());
        if (max > 0) {
            int next = Math.clamp(scroll - (int) Math.signum(scrollY) * ROW, 0, max);
            if (next != scroll) {
                scroll = next;
                rebuildWidgets();
                return true;
            }
        }
        // Custom content (e.g. the built-in mod browser) may want the wheel for
        // its own list once the page itself no longer has room to scroll.
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void onClose() {
        Screen target = parent;
        while (target instanceof OptionsScreen optionsScreen) {
            target = optionsScreen.getLastScreen();
        }
        minecraft.gui.setScreen(target);
    }

    private record TextLine(Component text, int x, int y, int color) {
    }

    private record CustomBlock(int x, int y, int width, int height, CustomRenderer renderer) {
    }

    private final class IntSlider extends AbstractSliderButton {
        private final Component label;
        private final int min;
        private final int max;
        private final int step;
        private final IntConsumer listener;

        private IntSlider(Component label, int value, int min, int max, int step,
                          IntConsumer listener) {
            super(0, 0, columnWidth, 20, optionLine(label, Component.literal(Integer.toString(value))),
                    fraction(value, min, max));
            this.label = label;
            this.min = min;
            this.max = max;
            this.step = Math.max(1, step);
            this.listener = listener;
        }

        private int steppedValue() {
            int range = Math.max(0, max - min);
            int raw = min + (int) Math.round(value * range);
            int snapped = min + Math.round((raw - min) / (float) step) * step;
            return Math.clamp(snapped, min, max);
        }

        @Override
        protected void updateMessage() {
            setMessage(optionLine(label, Component.literal(Integer.toString(steppedValue()))));
        }

        @Override
        protected void applyValue() {
            listener.accept(steppedValue());
        }

        @Override
        public void onRelease(MouseButtonEvent event) {
            super.onRelease(event);
            rebuildWidgets();
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            boolean handled = super.keyPressed(event);
            if (handled) {
                rebuildWidgets();
            }
            return handled;
        }

        private static double fraction(int value, int min, int max) {
            int range = max - min;
            return range <= 0 ? 0.0 : (value - min) / (double) range;
        }
    }
}
