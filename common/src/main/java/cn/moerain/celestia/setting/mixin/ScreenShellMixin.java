package cn.moerain.celestia.setting.mixin;

import cn.moerain.celestia.setting.client.CreateWorldShell;
import cn.moerain.celestia.setting.client.VanillaSettingsShell;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the Celestia sidebar chrome on top of the vanilla option sub-screen
 * background. The vanilla screen keeps ownership of its own widgets.
 */
@Mixin(Screen.class)
abstract class ScreenShellMixin {
    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void celestia$drawShellBackground(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if ((Object) this instanceof OptionsSubScreen sub) {
            VanillaSettingsShell.drawBackground(sub, graphics);
        } else if ((Object) this instanceof CreateWorldScreen createWorld) {
            CreateWorldShell.drawBackground(createWorld, graphics);
        }
    }
}
