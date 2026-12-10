package cn.moerain.celestia.setting.mixin;

import cn.moerain.celestia.setting.CelestiaSettingScreen;
import cn.moerain.celestia.setting.client.CelestiaConfig;
import cn.moerain.celestia.setting.client.CreateWorldShell;
import dev.architectury.platform.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Restyles the create-world screen into the Celestia shell: the vanilla tab bar
 * is hidden and replaced by a left sidebar, while the selected tab is laid out
 * in the content column.
 */
@Mixin(CreateWorldScreen.class)
abstract class CreateWorldShellMixin {
    private static final String[] TAB_KEYS = {
            "createWorld.tab.game.title",
            "createWorld.tab.world.title",
            "createWorld.tab.more.title"
    };

    @Shadow
    @Final
    private HeaderAndFooterLayout layout;

    @Shadow
    @Final
    private TabManager tabManager;

    @Shadow
    private MenuTabBar tabNavigationBar;

    @Unique
    private final List<Button> celestia$tabButtons = new ArrayList<>();

    @Unique
    private final List<Component> celestia$tabLabels = new ArrayList<>();

    @Unique
    private int celestia$selectedTab = -1;

    @Inject(method = "init", at = @At("TAIL"))
    private void celestia$buildSidebar(CallbackInfo ci) {
        celestia$tabButtons.clear();
        celestia$tabLabels.clear();
        celestia$selectedTab = -1;
        if (!CelestiaConfig.restyleVanillaScreens() || tabNavigationBar == null) {
            return;
        }

        List<Tab> tabs = tabNavigationBar.getTabs();
        for (int i = 0; i < tabs.size(); i++) {
            int index = i;
            Component label = Component.translatable(
                    i < TAB_KEYS.length ? TAB_KEYS[i] : TAB_KEYS[TAB_KEYS.length - 1]);
            Button button = Button.builder(label, pressed -> celestia$selectTab(index))
                    .bounds(10, 0, 80, 20)
                    .build();
            celestia$tabLabels.add(label);
            celestia$tabButtons.add(button);
            ((ScreenWidgetAccessor) (Object) this).celestia$addRenderableWidget(button);
        }
        celestia$applyLayout();
        celestia$syncSelection();
    }

    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void celestia$reposition(CallbackInfo ci) {
        celestia$applyLayout();
        celestia$syncSelection();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void celestia$renderHeader(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!CelestiaConfig.restyleVanillaScreens() || tabNavigationBar == null) {
            return;
        }

        Screen screen = (Screen) (Object) this;
        celestia$syncSelection();

        Font font = Minecraft.getInstance().font;
        Component title = screen.getTitle();
        Component subtitle = Component.translatable("screen.celestias_setting_screen.subtitle");
        int titleWidth = font.width(title);
        int subtitleWidth = font.width(subtitle);
        int titleX = Math.max(100, screen.width - 14 - titleWidth - 14 - subtitleWidth);
        graphics.text(font, title, titleX, 15, 0xFFF0F5FD, true);
        graphics.text(font, subtitle, titleX + titleWidth + 14, 15, 0xFF9FE7DF, false);
        graphics.text(font, Component.translatable("screen.celestias_setting_screen.version",
                        Platform.getMod(CelestiaSettingScreen.MOD_ID).getVersion()),
                12, screen.height - 18, 0xFF8B98AA, false);
    }

    @Unique
    private void celestia$selectTab(int index) {
        if (tabNavigationBar == null) {
            return;
        }
        tabNavigationBar.selectTab(index, true);
        celestia$applyLayout();
        celestia$syncSelection();
    }

    @Unique
    private void celestia$applyLayout() {
        if (!CelestiaConfig.restyleVanillaScreens() || tabNavigationBar == null) {
            return;
        }

        Screen screen = (Screen) (Object) this;
        int sidebar = CreateWorldShell.sidebarWidth(screen.width);
        int contentX = sidebar + 24;
        int contentWidth = Math.max(140, screen.width - contentX - 14);
        int contentTop = CreateWorldShell.PANEL_TOP + 8;
        int contentBottom = screen.height - layout.getFooterHeight() - 6;
        int contentHeight = Math.max(60, contentBottom - contentTop);

        layout.setHeaderHeight(CreateWorldShell.HEADER_BOTTOM);
        tabManager.setTabArea(new ScreenRectangle(contentX, contentTop, contentWidth, contentHeight));
        tabNavigationBar.setVisible(false);
        tabNavigationBar.active = false;

        int buttonWidth = Math.max(60, sidebar - 20);
        int y = CreateWorldShell.PANEL_TOP + 10;
        for (Button button : celestia$tabButtons) {
            button.setRectangle(buttonWidth, 20, 10, y);
            y += 25;
        }
    }

    @Unique
    private void celestia$syncSelection() {
        if (celestia$tabButtons.isEmpty() || tabNavigationBar == null) {
            return;
        }

        List<Tab> tabs = tabNavigationBar.getTabs();
        Tab current = tabManager.getCurrentTab();
        int selected = -1;
        for (int i = 0; i < tabs.size(); i++) {
            if (tabs.get(i) == current) {
                selected = i;
                break;
            }
        }
        if (selected == celestia$selectedTab) {
            return;
        }

        celestia$selectedTab = selected;
        for (int i = 0; i < celestia$tabButtons.size(); i++) {
            Component label = celestia$tabLabels.get(i);
            celestia$tabButtons.get(i).setMessage(
                    Component.literal((i == selected ? "\u25B6 " : "  ") + label.getString()));
        }
    }
}
