package cn.moerain.celestia.setting;

import cn.moerain.celestia.setting.api.SettingsRegistry;
import cn.moerain.celestia.setting.client.ConfigScreens;
import cn.moerain.celestia.setting.client.builtin.AdvancedGraphicsCategory;
import cn.moerain.celestia.setting.client.builtin.VanillaOptionsCategory;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Celestia's Setting Screen: a reusable sidebar settings UI for Minecraft mods.
 */
public final class CelestiaSettingScreen {
    public static final String MOD_ID = "celestias_setting_screen";
    public static final Logger LOGGER = LoggerFactory.getLogger("Celestia's Setting Screen");

    private static boolean initialized;

    private CelestiaSettingScreen() {
    }

    /**
     * Registers the built-in categories and takes over the vanilla Options
     * screen. Safe to call more than once.
     */
    public static void initClient() {
        if (initialized) {
            return;
        }
        initialized = true;
        VanillaOptionsCategory.register();
        AdvancedGraphicsCategory.register();
        ConfigScreens.init();
    }

    public static SettingsRegistry registry() {
        return SettingsRegistry.get();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
