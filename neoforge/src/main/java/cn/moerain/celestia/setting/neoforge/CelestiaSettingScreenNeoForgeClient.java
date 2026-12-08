package cn.moerain.celestia.setting.neoforge;

import cn.moerain.celestia.setting.CelestiaSettingScreen;
import cn.moerain.celestia.setting.client.CelestiaSettingsScreen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only NeoForge setup, loaded from the common entrypoint on the client. */
final class CelestiaSettingScreenNeoForgeClient {
    private CelestiaSettingScreenNeoForgeClient() {
    }

    static void init(IEventBus modBus, ModContainer container) {
        CelestiaSettingScreen.initClient();
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (modContainer, parent) -> CelestiaSettingsScreen.createScreen(parent));
    }
}
