package cn.moerain.celestia.setting.client.builtin;

import cn.moerain.celestia.setting.api.SettingsCategory;
import cn.moerain.celestia.setting.api.SettingsContent;
import cn.moerain.celestia.setting.api.SettingsRegistry;
import cn.moerain.celestia.setting.client.CelestiaConfig;
import cn.moerain.celestia.setting.client.SodiumCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.telemetry.TelemetryInfoScreen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The "Vanilla options" sidebar entry: a restyle toggle plus every original
 * Minecraft option screen. The video entry is hidden while Sodium is present,
 * because its settings then live under "Advanced graphics".
 */
public final class VanillaOptionsCategory {
    public static final String ID = "celestias:vanilla";

    private VanillaOptionsCategory() {
    }

    public static void register() {
        SettingsRegistry.get().register(SettingsCategory.builder(ID)
                .title("screen.celestias_setting_screen.category.vanilla")
                .tooltip("screen.celestias_setting_screen.category.vanilla.tooltip")
                .order(30)
                .content(VanillaOptionsCategory::build)
                .build());
    }

    private static void build(SettingsContent content) {
        content.cycle(
                Component.translatable("screen.celestias_setting_screen.subpage_style"),
                Component.translatable("screen.celestias_setting_screen.subpage_style.tooltip"),
                List.of(
                        Component.translatable("screen.celestias_setting_screen.subpage_style.restyled"),
                        Component.translatable("screen.celestias_setting_screen.subpage_style.vanilla")),
                CelestiaConfig.restyleVanillaScreens() ? 0 : 1,
                index -> CelestiaConfig.setRestyleVanillaScreens(index == 0));
        content.newLine();

        Minecraft minecraft = content.minecraft();
        if (!SodiumCompat.available()) {
            content.action("screen.celestias_setting_screen.vanilla.video",
                    () -> content.open(new VideoSettingsScreen(
                            content.screen(), content.minecraft(), content.options())));
        }
        content.action("screen.celestias_setting_screen.vanilla.sound",
                () -> content.open(new SoundOptionsScreen(content.screen(), content.options())));
        content.action("screen.celestias_setting_screen.vanilla.controls",
                () -> content.open(new ControlsScreen(content.screen(), content.options())));
        content.action("screen.celestias_setting_screen.vanilla.language",
                () -> content.open(new LanguageSelectScreen(
                        content.screen(), content.options(), minecraft.getLanguageManager())));
        content.action("screen.celestias_setting_screen.vanilla.chat",
                () -> content.open(new ChatOptionsScreen(content.screen(), content.options())));
        content.action("screen.celestias_setting_screen.vanilla.resource_packs",
                () -> openResourcePacks(content));
        content.action("screen.celestias_setting_screen.vanilla.accessibility",
                () -> content.open(new AccessibilityOptionsScreen(
                        content.screen(), content.options())));
        content.action("screen.celestias_setting_screen.vanilla.skin",
                () -> content.open(new SkinCustomizationScreen(
                        content.screen(), content.options())));
        content.action("screen.celestias_setting_screen.vanilla.telemetry",
                () -> content.open(new TelemetryInfoScreen(content.screen(), content.options())));
        content.action("screen.celestias_setting_screen.vanilla.online",
                () -> content.open(new OnlineOptionsScreen(content.screen(), content.options())));
        content.action("screen.celestias_setting_screen.vanilla.credits",
                () -> content.open(new CreditsAndAttributionScreen(content.screen())));
    }

    private static void openResourcePacks(SettingsContent content) {
        Minecraft minecraft = content.minecraft();
        content.open(new PackSelectionScreen(
                minecraft.getResourcePackRepository(),
                repository -> {
                    content.options().updateResourcePacks(repository);
                    minecraft.gui.setScreen(content.screen());
                },
                minecraft.getResourcePackDirectory(),
                Component.translatable("resourcePack.title")));
    }
}
