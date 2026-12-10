package cn.moerain.celestia.setting.mixin;

import cn.moerain.celestia.setting.client.CelestiaConfig;
import cn.moerain.celestia.setting.client.LoadingScreenInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Adds the world seed and world type to the bottom-left and a random tip to the
 * bottom-right of the level loading screen. The vanilla progress bar and
 * loading image are left untouched.
 */
@Mixin(LevelLoadingScreen.class)
abstract class LoadingScreenShellMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void celestia$renderLoadingInfo(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!CelestiaConfig.restyleVanillaScreens() || !LoadingScreenInfo.hasWorld()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        // A single-player world always has an integrated server while the
        // loading screen is visible; multiplayer joins must not reuse stale
        // seed information.
        if (minecraft.getSingleplayerServer() == null) {
            return;
        }

        LevelLoadingScreen screen = (LevelLoadingScreen) (Object) this;
        Font font = minecraft.font;

        Component seedLine = Component.translatable(
                "screen.celestias_setting_screen.loading.seed", LoadingScreenInfo.seedText());
        Component typeLine = Component.translatable(
                "screen.celestias_setting_screen.loading.world_type", LoadingScreenInfo.worldTypeName());
        graphics.text(font, seedLine, 12, screen.height - 32, 0xFFF0F5FD, true);
        graphics.text(font, typeLine, 12, screen.height - 20, 0xFF9FE7DF, false);

        Component tip = LoadingScreenInfo.tip(screen);
        int maxWidth = Math.max(140, screen.width / 2 - 16);
        List<FormattedCharSequence> lines = font.split(tip, maxWidth);
        int y = screen.height - 22 - (lines.size() - 1) * 10;
        for (FormattedCharSequence line : lines) {
            graphics.text(font, line, screen.width - 12 - font.width(line), y, 0xFF9FE7DF, true);
            y += 10;
        }
    }
}
