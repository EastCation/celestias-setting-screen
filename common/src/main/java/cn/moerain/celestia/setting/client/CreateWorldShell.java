package cn.moerain.celestia.setting.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/**
 * Shared chrome for the create-world screen. The vanilla tabs are moved into
 * the left sidebar by {@code CreateWorldShellMixin}; this class only owns the
 * layout constants and paints the panels.
 */
public final class CreateWorldShell {
    public static final int HEADER_BOTTOM = 38;
    public static final int PANEL_TOP = 44;
    private static final int SIDEBAR_MIN = 108;
    private static final int SIDEBAR_MAX = 168;

    private CreateWorldShell() {
    }

    public static int sidebarWidth(int screenWidth) {
        return Math.clamp(screenWidth / 4, SIDEBAR_MIN, SIDEBAR_MAX);
    }

    public static void drawBackground(Screen screen, GuiGraphicsExtractor graphics) {
        if (!CelestiaConfig.restyleVanillaScreens()) {
            return;
        }

        int sidebar = sidebarWidth(screen.width);
        graphics.fill(6, PANEL_TOP, sidebar + 4, screen.height - 8, 0x66101820);
        graphics.fill(sidebar + 12, PANEL_TOP, screen.width - 6, screen.height - 8, 0x44101820);
        graphics.fill(6, HEADER_BOTTOM, screen.width - 6, HEADER_BOTTOM + 1, 0xAA8B98AA);
        graphics.fill(6, PANEL_TOP, sidebar + 4, PANEL_TOP + 1, 0x558B98AA);
    }
}
