package cn.moerain.celestia.setting.fabric;

import cn.moerain.celestia.setting.CelestiaSettingScreen;
import net.fabricmc.api.ClientModInitializer;

public final class CelestiaSettingScreenFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        CelestiaSettingScreen.initClient();
        FabricModList.registerIfModMenuMissing();
    }
}
