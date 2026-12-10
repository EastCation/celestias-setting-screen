package cn.moerain.celestia.setting.mixin;

import cn.moerain.celestia.setting.client.LoadingScreenInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.server.WorldStem;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/** Captures the world stem right before a single-player world starts loading. */
@Mixin(Minecraft.class)
abstract class MinecraftWorldInfoMixin {
    @Inject(method = "doWorldLoad", at = @At("HEAD"))
    private void celestia$captureLoadingInfo(LevelStorageSource.LevelStorageAccess access,
                                              PackRepository repository,
                                              WorldStem stem,
                                              Optional<GameRules> gameRules,
                                              boolean isQuickPlay,
                                              CallbackInfo ci) {
        LoadingScreenInfo.capture(stem);
    }
}
