package cn.moerain.celestia.setting.fabric;

import cn.moerain.celestia.setting.CelestiaSettingScreen;
import cn.moerain.celestia.setting.api.SettingsCategory;
import cn.moerain.celestia.setting.api.SettingsContent;
import cn.moerain.celestia.setting.api.SettingsRegistry;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;

import java.awt.Desktop;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * A Fabric-only fallback for Mod Menu. When Mod Menu is absent the settings
 * sidebar gets a "Mods" entry that lists every loaded mod with its icon,
 * version and description. Installing Mod Menu disables the fallback so the
 * two menus never compete.
 */
public final class FabricModList {
    public static final String CATEGORY_ID = "celestias:mods";

    private static final int ROW_HEIGHT = 40;
    private static final int ICON_SIZE = 32;

    private static final Map<String, Identifier> ICONS = new HashMap<>();
    private static final Set<String> FAILED_ICONS = new HashSet<>();

    private static boolean registered;
    private static boolean iconsPreloaded;
    private static List<ModEntry> entries;

    private FabricModList() {
    }

    public static void registerIfModMenuMissing() {
        if (registered || FabricLoader.getInstance().isModLoaded("modmenu")) {
            return;
        }
        registered = true;
        SettingsRegistry.get().register(SettingsCategory.builder(CATEGORY_ID)
                .title("screen.celestias_setting_screen.mods")
                .tooltip("screen.celestias_setting_screen.mods.tooltip")
                .order(90)
                .content(FabricModList::build)
                .build());
    }

    private static void build(SettingsContent content) {
        List<ModEntry> mods = entries();
        if (!iconsPreloaded) {
            iconsPreloaded = true;
            for (ModEntry mod : mods) {
                icon(mod);
            }
        }

        // The list needs the full content width, so collapse the option grid to
        // one stretched column while this category is on screen.
        content.setColumns(1);
        content.setControlWidth(Integer.MAX_VALUE);
        content.section(Component.translatable(
                "screen.celestias_setting_screen.mods.installed", mods.size()));
        for (ModEntry mod : mods) {
            content.custom(ROW_HEIGHT, (graphics, x, y, width) -> renderRow(graphics, x, y, width, mod));
        }

        content.newLine();
        content.section(Component.translatable("screen.celestias_setting_screen.mods.folders"));
        content.setControlWidth(240);
        content.action("screen.celestias_setting_screen.mods.open_mods", () -> openFolder("mods"));
        content.action("screen.celestias_setting_screen.mods.open_config", () -> openFolder("config"));
    }

    private static void renderRow(GuiGraphicsExtractor graphics, int x, int y, int width, ModEntry mod) {
        Minecraft minecraft = Minecraft.getInstance();
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        boolean hover = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + ROW_HEIGHT - 2;

        graphics.fill(x, y, x + width, y + ROW_HEIGHT - 2, hover ? 0x55303E66 : 0x33101820);

        int iconX = x + 4;
        int iconY = y + 3;
        Identifier icon = icon(mod);
        if (icon != null) {
            graphics.blit(icon, iconX, iconY, iconX + ICON_SIZE, iconY + ICON_SIZE, 0f, 1f, 0f, 1f);
        } else {
            graphics.fill(iconX, iconY, iconX + ICON_SIZE, iconY + ICON_SIZE, 0xFF2A3560);
            String initial = mod.name().isBlank()
                    ? "?"
                    : mod.name().substring(0, 1).toUpperCase(Locale.ROOT);
            graphics.centeredText(minecraft.font, initial,
                    iconX + ICON_SIZE / 2, iconY + 12, 0xFFF6C64B);
        }

        int textX = iconX + ICON_SIZE + 6;
        int textWidth = x + width - textX - 6;
        String version = "v" + mod.version();
        int versionWidth = minecraft.font.width(version);
        String name = minecraft.font.plainSubstrByWidth(
                mod.name(), Math.max(20, textWidth - versionWidth - 8));
        graphics.text(minecraft.font, Component.literal(name), textX, y + 5, 0xFFF0F5FD, true);
        graphics.text(minecraft.font, Component.literal(version),
                x + width - versionWidth - 6, y + 5, 0xFF9FE7DF, false);

        if (!mod.description().isBlank()) {
            String description = minecraft.font.plainSubstrByWidth(mod.description(), textWidth);
            graphics.text(minecraft.font, Component.literal(description),
                    textX, y + 18, 0xFF8B98AA, false);
            if (hover) {
                graphics.setTooltipForNextFrame(minecraft.font,
                        Component.literal(mod.description()), mouseX, mouseY);
            }
        }
    }

    private static List<ModEntry> entries() {
        if (entries == null) {
            List<ModEntry> mods = new ArrayList<>();
            for (ModContainer container : FabricLoader.getInstance().getAllMods()) {
                ModMetadata metadata = container.getMetadata();
                if (!"mod".equals(metadata.getType())) {
                    continue;
                }
                String id = metadata.getId();
                if (id.equals("minecraft") || id.equals("java") || id.equals("fabricloader")) {
                    continue;
                }
                Path icon = metadata.getIconPath(128)
                        .flatMap(container::findPath)
                        .orElse(null);
                mods.add(new ModEntry(id, metadata.getName(),
                        metadata.getVersion().getFriendlyString(),
                        metadata.getDescription().replaceAll("\\s+", " ").trim(), icon));
            }
            mods.sort(Comparator.comparing(ModEntry::name, String.CASE_INSENSITIVE_ORDER));
            entries = List.copyOf(mods);
        }
        return entries;
    }

    /** Lazily registers a GUI texture for a mod icon; the icon files live inside mod jars. */
    private static @Nullable Identifier icon(ModEntry mod) {
        Identifier cached = ICONS.get(mod.id());
        if (cached != null) {
            return cached;
        }
        if (mod.iconPath() == null || FAILED_ICONS.contains(mod.id())) {
            return null;
        }
        try {
            byte[] body = Files.readAllBytes(mod.iconPath());
            NativeImage probe = NativeImage.read(body);
            probe.close();

            Identifier id = Identifier.fromNamespaceAndPath(CelestiaSettingScreen.MOD_ID,
                    "mod_icons/" + sanitize(mod.id()));
            TextureProvider<TextureContents, TextureResources> provider = new TextureProvider<>() {
                @Override
                public TextureContents prepareState(ResourceManager resources, Identifier identifier) {
                    try {
                        return new TextureContents(NativeImage.read(body),
                                new TextureMetadataSection(true, true, MipmapStrategy.AUTO, 0.0f));
                    } catch (Exception error) {
                        return TextureContents.createMissing();
                    }
                }

                @Override
                public TextureContents missingState() {
                    return TextureContents.createMissing();
                }

                @Override
                public TextureResources createTexture(TextureContents contents, Identifier identifier) {
                    return TextureProvider2d.INSTANCE.createTexture(contents, identifier);
                }

                @Override
                public void dumpContents(Identifier identifier, Path path, TextureResources texture) {
                    texture.dumpContents(identifier, path);
                }

                @Override
                public void releaseTexture(TextureResources texture) {
                    texture.close();
                }
            };
            Minecraft.getInstance().getTextureManager().registerProvider(id, provider);
            ICONS.put(mod.id(), id);
            return id;
        } catch (Exception error) {
            FAILED_ICONS.add(mod.id());
            CelestiaSettingScreen.LOGGER.warn("Could not load icon for mod {}: {}",
                    mod.id(), error.toString());
            return null;
        }
    }

    private static String sanitize(String id) {
        return id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_");
    }

    private static void openFolder(String name) {
        try {
            Path directory = FabricLoader.getInstance().getGameDir().resolve(name);
            Files.createDirectories(directory);
            Desktop.getDesktop().open(directory.toFile());
        } catch (Exception error) {
            CelestiaSettingScreen.LOGGER.warn("Could not open the {} folder", name, error);
        }
    }

    private record ModEntry(String id, String name, String version, String description,
                            @Nullable Path iconPath) {
    }
}
