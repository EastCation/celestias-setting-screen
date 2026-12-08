package cn.moerain.celestia.setting.fabric;

import cn.moerain.celestia.setting.client.CelestiaSettingsScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class CelestiaSettingScreenModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return CelestiaSettingsScreen::createScreen;
    }
}
