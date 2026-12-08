package cn.moerain.celestia.setting.client.builtin;

import cn.moerain.celestia.setting.api.SettingsCategory;
import cn.moerain.celestia.setting.api.SettingsContent;
import cn.moerain.celestia.setting.api.SettingsRegistry;
import cn.moerain.celestia.setting.client.IrisCompat;
import cn.moerain.celestia.setting.client.SodiumCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The "Advanced graphics" sidebar entry. It groups the vanilla video settings,
 * Sodium's pages, Iris' shader pack screen and every other Sodium-based mod
 * (Sodium Extra, for example) in a single vertical page.
 */
public final class AdvancedGraphicsCategory {
    public static final String ID = "celestias:advanced";

    private static int page = -1;
    private static int savedScroll;

    private AdvancedGraphicsCategory() {
    }

    public static void register() {
        if (!SodiumCompat.available() && !IrisCompat.available()) {
            return;
        }
        SettingsRegistry.get().register(SettingsCategory.builder(ID)
                .title("screen.celestias_setting_screen.category.advanced")
                .tooltip("screen.celestias_setting_screen.category.advanced.tooltip")
                .order(40)
                .content(AdvancedGraphicsCategory::build)
                .build());
    }

    private static void build(SettingsContent content) {
        content.setColumns(1);
        content.setControlWidth(420);

        if (page >= 0) {
            buildPage(content);
            return;
        }

        List<SodiumCompat.PageView> pages = SodiumCompat.pages();

        content.section("screen.celestias_setting_screen.advanced.vanilla_video");
        content.action("screen.celestias_setting_screen.advanced.display",
                () -> openVanillaVideo(content, "options.video.display.header"));
        content.action("screen.celestias_setting_screen.advanced.quality",
                () -> openVanillaVideo(content, "options.video.quality.header"));
        content.action("screen.celestias_setting_screen.advanced.preferences",
                () -> openVanillaVideo(content, "options.video.preferences.header"));
        content.newLine();

        content.section("screen.celestias_setting_screen.advanced.sodium");
        if (SodiumCompat.available()) {
            boolean any = false;
            for (int i = 0; i < pages.size(); i++) {
                SodiumCompat.PageView candidate = pages.get(i);
                if (!isSodium(candidate)) {
                    continue;
                }
                any = true;
                pageLink(content, candidate, i);
            }
            if (!any) {
                unavailable(content);
            }
        } else {
            unavailable(content);
        }
        content.newLine();

        content.section("screen.celestias_setting_screen.advanced.iris");
        if (IrisCompat.available()) {
            content.action("screen.celestias_setting_screen.advanced.iris.shader_packs",
                    () -> openIris(content));
            content.action("screen.celestias_setting_screen.advanced.iris.open",
                    () -> openIris(content));
        } else {
            unavailable(content);
        }
        content.newLine();

        // Any other mod that registers config pages through Sodium (Sodium
        // Extra, for example) is listed automatically with its own pages.
        Set<String> rendered = new LinkedHashSet<>();
        for (int i = 0; i < pages.size(); i++) {
            SodiumCompat.PageView candidate = pages.get(i);
            if (isSodium(candidate) || isIris(candidate) || !rendered.add(candidate.modId())) {
                continue;
            }
            String name = candidate.modName() == null || candidate.modName().isBlank()
                    ? candidate.modId()
                    : candidate.modName();
            content.heading(Component.literal(name));
            for (int j = i; j < pages.size(); j++) {
                SodiumCompat.PageView next = pages.get(j);
                if (candidate.modId().equals(next.modId())) {
                    pageLink(content, next, j);
                }
            }
            content.newLine();
        }
    }

    private static void buildPage(SettingsContent content) {
        List<SodiumCompat.PageView> pages = SodiumCompat.pages();
        if (page >= pages.size()) {
            page = -1;
            build(content);
            return;
        }
        content.action("screen.celestias_setting_screen.advanced.back", () -> {
            page = -1;
            content.scroll(savedScroll);
            content.refresh();
        });
        content.newLine();

        SodiumCompat.PageView view = pages.get(page);
        content.heading(view.name());
        if (view.external() != null) {
            content.action(view.name(), null, () -> view.external().accept(content.screen()));
            return;
        }
        for (SodiumCompat.GroupView group : view.groups()) {
            if (group.name() != null && !group.name().getString().isBlank()) {
                content.heading(group.name());
            }
            for (SodiumCompat.OptionView option : group.options()) {
                sodiumOption(content, option);
            }
            content.newLine();
        }
    }

    private static void pageLink(SettingsContent content, SodiumCompat.PageView view, int index) {
        content.action(view.name(), null, () -> {
            if (view.external() != null) {
                view.external().accept(content.screen());
                return;
            }
            savedScroll = content.scroll();
            page = index;
            content.scroll(0);
            content.refresh();
        });
    }

    private static void sodiumOption(SettingsContent content, SodiumCompat.OptionView option) {
        switch (option.kind()) {
            case SodiumCompat.OptionView.BOOLEAN -> {
                Component label = optionLine(option, Component.translatable(option.booleanValue()
                        ? "screen.celestias_setting_screen.on"
                        : "screen.celestias_setting_screen.off"));
                Button button = Button.builder(label, pressed -> {
                    option.toggleBoolean();
                    content.refresh();
                }).build();
                button.active = option.enabled();
                tooltip(button, option.tooltip());
                content.add(button);
            }
            case SodiumCompat.OptionView.ENUM -> {
                Object current = option.enumValues().isEmpty()
                        ? null
                        : option.enumValues().get(Math.max(0, option.enumIndex()));
                Component value = current == null
                        ? Component.literal("-")
                        : SodiumCompat.formatEnumeration(option, current);
                Button button = Button.builder(optionLine(option, value), pressed -> {
                    option.cycleEnum();
                    content.refresh();
                }).build();
                button.active = option.enabled() && !option.enumValues().isEmpty();
                tooltip(button, option.tooltip());
                content.add(button);
            }
            case SodiumCompat.OptionView.INTEGER -> content.add(new SodiumSlider(content, option));
            case SodiumCompat.OptionView.ACTION -> {
                Button button = Button.builder(option.name(), pressed -> {
                    if (option.action() != null) {
                        option.action().accept(content.screen());
                    }
                }).build();
                button.active = option.enabled();
                tooltip(button, option.tooltip());
                content.add(button);
            }
            default -> {
            }
        }
    }

    private static void openVanillaVideo(SettingsContent content, String headerKey) {
        content.open(new CategoryVideoSettingsScreen(
                content.screen(), content.minecraft(), content.options(), headerKey));
    }

    private static void openIris(SettingsContent content) {
        Screen screen = IrisCompat.shaderPackScreen(content.screen());
        if (screen != null) {
            content.open(screen);
        }
    }

    private static void unavailable(SettingsContent content) {
        content.line(Component.translatable("screen.celestias_setting_screen.advanced.not_installed"),
                0xFF8B98AA);
    }

    private static boolean isSodium(SodiumCompat.PageView page) {
        return "sodium".equalsIgnoreCase(page.modId());
    }

    private static boolean isIris(SodiumCompat.PageView page) {
        return "iris".equalsIgnoreCase(page.modId())
                || "iris".equalsIgnoreCase(page.modName());
    }

    private static Component optionLine(SodiumCompat.OptionView option, Component value) {
        return Component.translatable("screen.celestias_setting_screen.option_value",
                option.name(), value);
    }

    private static void tooltip(AbstractWidget widget, @Nullable Component tooltip) {
        if (tooltip != null && !tooltip.getString().isEmpty()) {
            widget.setTooltip(Tooltip.create(tooltip));
        }
    }

    /**
     * The vanilla video screen scrolled to one of its three headers, so the
     * Display / Quality &amp; Performance / Preferences entries open the matching
     * section. Any layout surprise simply leaves the vanilla scroll position.
     */
    private static final class CategoryVideoSettingsScreen extends VideoSettingsScreen {
        private final String headerText;

        private CategoryVideoSettingsScreen(Screen lastScreen, Minecraft minecraft,
                                            net.minecraft.client.Options options,
                                            String headerKey) {
            super(lastScreen, minecraft, options);
            this.headerText = Component.translatable(headerKey).getString();
        }

        @Override
        protected void init() {
            super.init();
            try {
                if (list == null) {
                    return;
                }
                for (Object element : ((AbstractSelectionList<?>) list).children()) {
                    if (!(element instanceof ContainerObjectSelectionList.Entry<?> entry)) {
                        continue;
                    }
                    for (var child : entry.children()) {
                        if (child instanceof AbstractWidget widget
                                && widget.getMessage().getString().equals(headerText)) {
                            list.setScrollAmount(Math.max(0, entry.getY() - list.getY() - 4));
                            return;
                        }
                    }
                }
            } catch (RuntimeException ignored) {
                // Leave the vanilla scroll position untouched.
            }
        }
    }

    private static final class SodiumSlider extends AbstractSliderButton {
        private final SettingsContent content;
        private final SodiumCompat.OptionView option;

        private SodiumSlider(SettingsContent content, SodiumCompat.OptionView option) {
            super(0, 0, content.controlWidth(), 20,
                    optionLine(option, SodiumCompat.formatInteger(option, option.integerValue())),
                    fraction(option, option.integerValue()));
            this.content = content;
            this.option = option;
            this.active = option.enabled();
            tooltip(this, option.tooltip());
        }

        private int steppedValue() {
            int range = option.integerMax() - option.integerMin();
            int raw = option.integerMin() + (int) Math.round(value * range);
            int snapped = option.integerMin() + Math.round(
                    (raw - option.integerMin()) / (float) option.integerStep()) * option.integerStep();
            return Math.clamp(snapped, option.integerMin(), option.integerMax());
        }

        @Override
        protected void updateMessage() {
            setMessage(optionLine(option, SodiumCompat.formatInteger(option, steppedValue())));
        }

        @Override
        protected void applyValue() {
            option.setInteger(steppedValue());
        }

        @Override
        public void onRelease(MouseButtonEvent event) {
            super.onRelease(event);
            SodiumCompat.applyAll();
            content.refresh();
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            boolean handled = super.keyPressed(event);
            if (handled) {
                SodiumCompat.applyAll();
                content.refresh();
            }
            return handled;
        }

        private static double fraction(SodiumCompat.OptionView option, int value) {
            int range = option.integerMax() - option.integerMin();
            return range <= 0 ? 0.0 : (value - option.integerMin()) / (double) range;
        }
    }
}
