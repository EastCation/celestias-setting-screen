package cn.moerain.celestia.setting.neoforge;

import cn.moerain.celestia.setting.CelestiaSettingScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Common NeoForge entrypoint. The client half lives in a separate class so a
 * dedicated server never loads any GUI code.
 */
@Mod(CelestiaSettingScreen.MOD_ID)
public final class CelestiaSettingScreenNeoForge {
    public CelestiaSettingScreenNeoForge(IEventBus modBus, ModContainer container) {
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            CelestiaSettingScreenNeoForgeClient.init(modBus, container);
        }
    }
}
