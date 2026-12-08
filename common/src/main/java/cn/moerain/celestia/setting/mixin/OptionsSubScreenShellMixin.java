package cn.moerain.celestia.setting.mixin;

import cn.moerain.celestia.setting.client.VanillaSettingsShell;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Re-applies the Celestia content column whenever a vanilla option screen
 * arranges its widgets (initial init and every window resize).
 */
@Mixin(OptionsSubScreen.class)
abstract class OptionsSubScreenShellMixin {
    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void celestia$reposition(CallbackInfo ci) {
        VanillaSettingsShell.applyLayout((OptionsSubScreen) (Object) this);
    }
}
