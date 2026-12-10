package cn.moerain.celestia.setting.fabric;

import cn.moerain.celestia.setting.CelestiaSettingScreen;
import cn.moerain.celestia.setting.api.SettingsCategory;
import cn.moerain.celestia.setting.api.SettingsContent;
import cn.moerain.celestia.setting.api.SettingsRegistry;
import cn.moerain.celestia.setting.client.CelestiaSettingsScreen;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ContactInformation;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * A Fabric-only fallback for Mod Menu. When Mod Menu is absent the settings
 * sidebar gets a "Mods" entry that shows a two-pane browser: the installed mods
 * on the left (with an optional library filter) and the selected mod's details
 * plus its issue tracker, homepage and config page on the right. Installing
 * Mod Menu disables the fallback so the two menus never compete.
 *
 * <p>Nested mods (the Fabric API modules and anything that declares a
 * {@code modmenu.parent}) are folded under their parent row and marked as
 * libraries, mirroring how Mod Menu presents them.</p>
 */
public final class FabricModList {
    public static final String CATEGORY_ID = "celestias:mods";

    private static final int ROW = 22;
    private static final int LIST_ICON = 16;
    private static final int CHILD_ICON = 12;
    private static final int CHILD_INDENT = 12;
    private static final int DETAIL_ICON = 40;
    private static final int HEADER_HEIGHT = 30;

    private static final Map<String, Identifier> ICONS = new HashMap<>();
    private static final Set<String> FAILED_ICONS = new HashSet<>();
    private static final Set<String> EXPANDED = new HashSet<>();

    private static boolean registered;
    private static boolean iconsPreloaded;
    private static List<ModEntry> entries;
    private static boolean showLibraries;
    private static int listScroll;
    private static @Nullable String selectedId;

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
        CelestiaSettingScreen.LOGGER.info(
                "Mod Menu is not installed; registered the built-in mod list ({} mods)", entries().size());
    }

    private static void build(SettingsContent content) {
        List<ModEntry> mods = entries();
        if (!iconsPreloaded) {
            iconsPreloaded = true;
            for (ModEntry mod : mods) {
                icon(mod);
            }
        }

        content.setColumns(1);
        content.setControlWidth(Integer.MAX_VALUE);
        ModBrowser browser = new ModBrowser(content, mods);
        content.add(browser);
        if (selectedId == null) {
            for (ModEntry mod : mods) {
                if (!mod.library()) {
                    selectedId = mod.id();
                    break;
                }
            }
        }

        // Fill the whole content area below the category header instead of the
        // single 20 pixel grid slot the host reserved for the widget.
        int x = browser.getX();
        int y = browser.getY();
        int width = Math.max(160, content.screen().width - 14 - x);
        int height = Math.max(120, content.screen().height - 12 - y);
        browser.setRectangle(width, height, x, y);
    }

    private static List<ModEntry> entries() {
        if (entries == null) {
            Set<String> loaded = new HashSet<>();
            for (ModContainer container : FabricLoader.getInstance().getAllMods()) {
                loaded.add(container.getMetadata().getId());
            }

            List<ModEntry> mods = new ArrayList<>();
            for (ModContainer container : FabricLoader.getInstance().getAllMods()) {
                ModMetadata metadata = container.getMetadata();
                // Fabric Loader reports regular mods as type "fabric" and only builtin
                // entries (minecraft, java, fabricloader) as "builtin".
                if ("builtin".equals(metadata.getType())) {
                    continue;
                }
                String id = metadata.getId();
                if (id.equals("minecraft") || id.equals("java") || id.equals("fabricloader")) {
                    continue;
                }
                String parent = modMenuParent(metadata);
                if (parent == null) {
                    // Fabric API ships its modules as nested jars. The loader knows
                    // which container a nested jar came from, which is exactly the
                    // "parent" relationship Mod Menu renders.
                    parent = container.getContainingMod()
                            .map(containing -> containing.getMetadata().getId())
                            .orElse(null);
                }
                if (parent == null
                        && metadata.containsCustomValue("fabric-api:module-lifecycle")
                        && FabricLoader.getInstance().isModLoaded("fabric-api")) {
                    // Fabric API modules are not always reported as nested containers,
                    // so fall back to the marker Mod Menu itself uses.
                    parent = "fabric-api";
                }
                if (parent != null && (!loaded.contains(parent) || parent.equals(id))) {
                    parent = null;
                }
                boolean library = isLibrary(metadata)
                        || metadata.containsCustomValue("fabric-api:module-lifecycle")
                        || parent != null;
                Path icon = metadata.getIconPath(128)
                        .flatMap(container::findPath)
                        .orElse(null);
                ContactInformation contact = metadata.getContact();
                String homepage = contact.get("homepage")
                        .or(() -> contact.get("sources"))
                        .orElse(null);
                String issues = contact.get("issues").orElse(null);
                List<String> authors = metadata.getAuthors().stream()
                        .map(Person::getName)
                        .filter(name -> !name.isBlank())
                        .toList();
                mods.add(new ModEntry(id, metadata.getName(),
                        metadata.getVersion().getFriendlyString(),
                        metadata.getDescription().replaceAll("\\s+", " ").trim(),
                        authors, homepage, issues, library, parent, configCategory(id),
                        container, icon));
            }
            mods.sort(Comparator.comparing(ModEntry::name, String.CASE_INSENSITIVE_ORDER));
            entries = List.copyOf(mods);
        }
        return entries;
    }

    /** Reads {@code custom.modmenu.parent}, which may be a string or an object with an id. */
    private static @Nullable String modMenuParent(ModMetadata metadata) {
        if (!metadata.containsCustomValue("modmenu")) {
            return null;
        }
        CustomValue value = metadata.getCustomValue("modmenu");
        if (value.getType() != CustomValue.CvType.OBJECT) {
            return null;
        }
        CustomValue.CvObject object = value.getAsObject();
        if (!object.containsKey("parent")) {
            return null;
        }
        CustomValue parent = object.get("parent");
        if (parent.getType() == CustomValue.CvType.STRING) {
            return parent.getAsString();
        }
        if (parent.getType() == CustomValue.CvType.OBJECT) {
            CustomValue.CvObject parentObject = parent.getAsObject();
            if (parentObject.containsKey("id")) {
                CustomValue id = parentObject.get("id");
                if (id.getType() == CustomValue.CvType.STRING) {
                    return id.getAsString();
                }
            }
        }
        return null;
    }

    private static boolean isLibrary(ModMetadata metadata) {
        if (!metadata.containsCustomValue("modmenu")) {
            return false;
        }
        CustomValue value = metadata.getCustomValue("modmenu");
        if (value.getType() != CustomValue.CvType.OBJECT) {
            return false;
        }
        CustomValue.CvObject object = value.getAsObject();
        if (!object.containsKey("badges")) {
            return false;
        }
        CustomValue badges = object.get("badges");
        if (badges.getType() != CustomValue.CvType.ARRAY) {
            return false;
        }
        for (CustomValue badge : badges.getAsArray()) {
            if (badge.getType() == CustomValue.CvType.STRING
                    && "library".equalsIgnoreCase(badge.getAsString())) {
                return true;
            }
        }
        return false;
    }

    /** The Celestia settings category registered by this mod, if any. */
    private static @Nullable String configCategory(String modId) {
        for (SettingsCategory category : SettingsRegistry.get().categories()) {
            String id = category.id();
            int separator = id.indexOf(':');
            String namespace = separator < 0 ? id : id.substring(0, separator);
            if (namespace.equals(modId)) {
                return id;
            }
        }
        return null;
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

    private record Rect(int x, int y, int width, int height) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    private record Row(ModEntry mod, int depth) {
    }

    private record ModEntry(String id, String name, String version, String description,
                            List<String> authors, @Nullable String homepage,
                            @Nullable String issues, boolean library,
                            @Nullable String parent,
                            @Nullable String configCategory,
                            ModContainer container,
                            @Nullable Path iconPath) {
    }

    /** The two-pane browser. It paints itself and handles its own mouse input. */
    private static final class ModBrowser extends AbstractWidget {
        private static final int PADDING = 4;
        private static final int GAP = 4;

        private final SettingsContent content;
        private final List<ModEntry> all;
        private final Map<String, List<ModEntry>> children = new LinkedHashMap<>();

        private ModBrowser(SettingsContent content, List<ModEntry> all) {
            super(0, 0, 10, 10, Component.empty());
            this.content = content;
            this.all = all;
            for (ModEntry mod : all) {
                if (mod.parent() != null) {
                    children.computeIfAbsent(mod.parent(), key -> new ArrayList<>()).add(mod);
                }
            }
        }

        private List<Row> rows() {
            List<Row> rows = new ArrayList<>();
            for (ModEntry mod : all) {
                if (mod.parent() != null) {
                    // Folded under a parent row.
                    continue;
                }
                if (!showLibraries && mod.library()) {
                    continue;
                }
                rows.add(new Row(mod, 0));
                List<ModEntry> nested = children.get(mod.id());
                if (nested != null && EXPANDED.contains(mod.id())) {
                    for (ModEntry child : nested) {
                        rows.add(new Row(child, 1));
                    }
                }
            }
            return rows;
        }

        private int topLevelCount() {
            int count = 0;
            for (ModEntry mod : all) {
                if (mod.parent() == null && (showLibraries || !mod.library())) {
                    count++;
                }
            }
            return count;
        }

        private int leftWidth() {
            return Math.clamp(width / 3, 96, 156);
        }

        private int listTop() {
            return getY() + HEADER_HEIGHT;
        }

        private int visibleRows() {
            return Math.max(1, (getY() + height - listTop()) / ROW);
        }

        @Nullable
        private ModEntry selected() {
            for (ModEntry mod : all) {
                if (mod.id().equals(selectedId)) {
                    return mod;
                }
            }
            return null;
        }

        private Rect toggleRect() {
            return new Rect(getX() + PADDING, getY() + 16, leftWidth() - PADDING * 2, 12);
        }

        private Rect[] actionRects(int rightX, int rightWidth) {
            int buttonY = getY() + height - 24;
            int buttonWidth = Math.max(40, (rightWidth - PADDING * 2 - GAP * 2) / 3);
            return new Rect[]{
                    new Rect(rightX + PADDING, buttonY, buttonWidth, 20),
                    new Rect(rightX + PADDING + buttonWidth + GAP, buttonY, buttonWidth, 20),
                    new Rect(rightX + PADDING + (buttonWidth + GAP) * 2, buttonY, buttonWidth, 20)
            };
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            Font font = Minecraft.getInstance().font;
            int x = getX();
            int y = getY();
            int bottom = y + height;
            int leftWidth = leftWidth();
            int rightX = x + leftWidth + 8;
            int rightWidth = width - leftWidth - 8;
            List<Row> rows = rows();

            graphics.fill(x, y, x + leftWidth, bottom, 0x55101820);
            graphics.fill(rightX, y, x + width, bottom, 0x44101820);
            graphics.fill(x + leftWidth + 3, y, x + leftWidth + 4, bottom, 0x55A8B2C1);

            graphics.text(font, Component.translatable(
                            "screen.celestias_setting_screen.mods.installed", topLevelCount()),
                    x + PADDING, y + 4, 0xFFF0F5FD, true);
            drawLibrariesToggle(graphics, font);

            drawList(graphics, font, rows, x, leftWidth);
            drawDetail(graphics, font, rightX, rightWidth);
        }

        private void drawLibrariesToggle(GuiGraphicsExtractor graphics, Font font) {
            Rect rect = toggleRect();
            boolean hover = rect.contains(graphics.mouseX(), graphics.mouseY());
            int top = rect.y() + 1;
            graphics.fill(rect.x(), top, rect.x() + 10, top + 10,
                    showLibraries ? 0xCC9FE7DF : hover ? 0xCC8B98AA : 0xCC5B6675);
            graphics.fill(rect.x() + 1, top + 1, rect.x() + 9, top + 9, 0xCC101820);
            if (showLibraries) {
                graphics.fill(rect.x() + 2, top + 3, rect.x() + 8, top + 8, 0xFF9FE7DF);
            }
            graphics.text(font, Component.translatable(
                            "screen.celestias_setting_screen.mods.libraries"),
                    rect.x() + 14, top + 1,
                    showLibraries ? 0xFFF0F5FD : 0xFF8B98AA, false);
        }

        private void drawList(GuiGraphicsExtractor graphics, Font font,
                              List<Row> rows, int x, int leftWidth) {
            int top = listTop();
            int bottom = getY() + height;
            int maxScroll = Math.max(0, rows.size() - visibleRows());
            listScroll = Math.clamp(listScroll, 0, maxScroll);

            int mouseX = graphics.mouseX();
            int mouseY = graphics.mouseY();
            graphics.enableScissor(x, top, x + leftWidth, bottom);
            for (int index = listScroll; index < rows.size(); index++) {
                int rowY = top + (index - listScroll) * ROW;
                if (rowY >= bottom) {
                    break;
                }
                Row row = rows.get(index);
                ModEntry mod = row.mod();
                boolean selected = mod.id().equals(selectedId);
                boolean hover = mouseX >= x && mouseX < x + leftWidth
                        && mouseY >= rowY && mouseY < rowY + ROW;
                if (selected) {
                    graphics.fill(x, rowY, x + leftWidth, rowY + ROW - 1, 0x664A5F9E);
                } else if (hover) {
                    graphics.fill(x, rowY, x + leftWidth, rowY + ROW - 1, 0x55303E66);
                }

                boolean hasChildren = children.containsKey(mod.id());
                int indent = row.depth() * CHILD_INDENT;
                if (hasChildren) {
                    graphics.text(font, Component.literal(
                                    EXPANDED.contains(mod.id()) ? "\u25BC" : "\u25B6"),
                            x + 3, rowY + 7, 0xFF9FE7DF, false);
                }

                int iconSize = row.depth() == 0 ? LIST_ICON : CHILD_ICON;
                int iconX = x + 12 + indent;
                int iconY = rowY + (ROW - iconSize) / 2 - 1;
                Identifier icon = icon(mod);
                if (icon != null) {
                    graphics.blit(icon, iconX, iconY, iconX + iconSize, iconY + iconSize,
                            0f, 1f, 0f, 1f);
                } else {
                    graphics.fill(iconX, iconY, iconX + iconSize, iconY + iconSize, 0xFF2A3560);
                    graphics.centeredText(font, initial(mod),
                            iconX + iconSize / 2, iconY + (row.depth() == 0 ? 4 : 2), 0xFFF6C64B);
                }

                String version = "v" + mod.version();
                int textX = iconX + iconSize + 4;
                int nameWidth = x + leftWidth - textX - 4;
                graphics.text(font, Component.literal(
                                font.plainSubstrByWidth(mod.name(), Math.max(10, nameWidth))),
                        textX, rowY + 4, 0xFFF0F5FD, true);
                graphics.text(font, Component.literal(
                                font.plainSubstrByWidth(version, Math.max(10, nameWidth))),
                        textX, rowY + 13, 0xFF8B98AA, false);
                if (selected) {
                    graphics.fill(x, rowY, x + 2, rowY + ROW - 1, 0xFF9FE7DF);
                }
            }
            graphics.disableScissor();

            if (maxScroll > 0) {
                int trackHeight = bottom - top;
                int thumbHeight = Math.max(10, trackHeight * visibleRows() / rows.size());
                int thumbY = top + (trackHeight - thumbHeight) * listScroll / maxScroll;
                graphics.fill(x + leftWidth - 2, top, x + leftWidth - 1, bottom, 0x33101820);
                graphics.fill(x + leftWidth - 2, thumbY, x + leftWidth - 1, thumbY + thumbHeight,
                        0x778B98AA);
            }

            ModEntry hovered = hoveredMod(rows, x, leftWidth, top, bottom, mouseX, mouseY);
            if (hovered != null && !hovered.description().isBlank()) {
                graphics.setComponentTooltipForNextFrame(font,
                        List.of(Component.literal(hovered.description())), mouseX, mouseY);
            }
        }

        @Nullable
        private ModEntry hoveredMod(List<Row> rows, int x, int leftWidth,
                                    int top, int bottom, int mouseX, int mouseY) {
            if (mouseX < x || mouseX >= x + leftWidth || mouseY < top || mouseY >= bottom) {
                return null;
            }
            int index = listScroll + (mouseY - top) / ROW;
            return index >= 0 && index < rows.size() ? rows.get(index).mod() : null;
        }

        private void drawDetail(GuiGraphicsExtractor graphics, Font font,
                                int rightX, int rightWidth) {
            ModEntry mod = selected();
            int y = getY();
            if (mod == null) {
                graphics.text(font, Component.translatable(
                                "screen.celestias_setting_screen.mods.none"),
                        rightX + PADDING, y + 6, 0xFF8B98AA, false);
                return;
            }

            int iconX = rightX + PADDING;
            int iconY = y + PADDING;
            Identifier icon = icon(mod);
            if (icon != null) {
                graphics.blit(icon, iconX, iconY, iconX + DETAIL_ICON, iconY + DETAIL_ICON,
                        0f, 1f, 0f, 1f);
            } else {
                graphics.fill(iconX, iconY, iconX + DETAIL_ICON, iconY + DETAIL_ICON, 0xFF2A3560);
                graphics.centeredText(font, initial(mod),
                        iconX + DETAIL_ICON / 2, iconY + 15, 0xFFF6C64B);
            }

            int textX = iconX + DETAIL_ICON + 6;
            int textWidth = rightX + rightWidth - textX - PADDING - 2;
            graphics.text(font, Component.literal(font.plainSubstrByWidth(mod.name(), textWidth)),
                    textX, y + 5, 0xFFF0F5FD, true);
            graphics.text(font, Component.literal("v" + mod.version()),
                    textX, y + 18, 0xFF9FE7DF, false);

            String authorLine = mod.authors().isEmpty()
                    ? ""
                    : Component.translatable("screen.celestias_setting_screen.mods.by",
                    String.join(", ", mod.authors())).getString();
            if (!authorLine.isBlank()) {
                graphics.text(font, Component.literal(
                                font.plainSubstrByWidth(authorLine, textWidth)),
                        textX, y + 29, 0xFF8B98AA, false);
            }
            graphics.text(font, Component.literal(
                            font.plainSubstrByWidth(mod.id(), textWidth)),
                    textX, y + 40, 0xFF6B7686, false);

            if (mod.library()) {
                Component tag = Component.translatable("screen.celestias_setting_screen.mods.library");
                graphics.text(font, tag, rightX + rightWidth - PADDING - font.width(tag),
                        y + 29, 0xFFF6C64B, false);
            }

            int descriptionTop = y + DETAIL_ICON + PADDING * 2 + 4;
            int descriptionBottom = y + height - 30;
            graphics.enableScissor(rightX + 2, descriptionTop, rightX + rightWidth - 2, descriptionBottom);
            String description = mod.description().isBlank()
                    ? Component.translatable("screen.celestias_setting_screen.mods.no_description").getString()
                    : mod.description();
            int textBottom = graphics.textWithWordWrap(font, Component.literal(description),
                    rightX + PADDING, descriptionTop, rightWidth - PADDING * 2, 0xFFC5CFE0);

            List<ModEntry> nested = children.get(mod.id());
            if (nested != null && !nested.isEmpty()) {
                int modulesTop = textBottom + 6;
                Component header = Component.translatable(
                        "screen.celestias_setting_screen.mods.modules", nested.size());
                graphics.text(font, header, rightX + PADDING, modulesTop, 0xFF9FE7DF, false);
                StringBuilder names = new StringBuilder();
                for (ModEntry child : nested) {
                    if (!names.isEmpty()) {
                        names.append(", ");
                    }
                    names.append(child.name());
                }
                graphics.textWithWordWrap(font, Component.literal(names.toString()),
                        rightX + PADDING, modulesTop + 11, rightWidth - PADDING * 2, 0xFF8B98AA);
            }
            graphics.disableScissor();

            Rect[] actions = actionRects(rightX, rightWidth);
            int mouseX = graphics.mouseX();
            int mouseY = graphics.mouseY();
            drawButton(graphics, font, actions[0],
                    Component.translatable("screen.celestias_setting_screen.mods.issues"),
                    mod.issues() != null, actions[0].contains(mouseX, mouseY));
            drawButton(graphics, font, actions[1],
                    Component.translatable("screen.celestias_setting_screen.mods.homepage"),
                    mod.homepage() != null, actions[1].contains(mouseX, mouseY));
            drawButton(graphics, font, actions[2],
                    Component.translatable("screen.celestias_setting_screen.mods.config"),
                    mod.configCategory() != null || ModMenuBridge.hasConfig(mod.container()),
                    actions[2].contains(mouseX, mouseY));
        }

        private void drawButton(GuiGraphicsExtractor graphics, Font font, Rect rect,
                                Component label, boolean enabled, boolean hovered) {
            int background = !enabled ? 0x55202830 : hovered ? 0x884A5F9E : 0x66303E66;
            graphics.fill(rect.x(), rect.y(), rect.x() + rect.width(), rect.y() + rect.height(),
                    background);
            graphics.fill(rect.x(), rect.y(), rect.x() + rect.width(), rect.y() + 1, 0x558B98AA);
            graphics.fill(rect.x(), rect.y() + rect.height() - 1,
                    rect.x() + rect.width(), rect.y() + rect.height(), 0x558B98AA);
            graphics.centeredText(font,
                    Component.literal(font.plainSubstrByWidth(label.getString(),
                            rect.width() - 6)),
                    rect.x() + rect.width() / 2, rect.y() + (rect.height() - 8) / 2,
                    enabled ? 0xFFF0F5FD : 0xFF6B7686);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
            if (!active || !visible || !event.isLeftMouse()
                    || !isMouseOver(event.x(), event.y())) {
                return false;
            }
            double mouseX = event.x();
            double mouseY = event.y();
            if (toggleRect().contains(mouseX, mouseY)) {
                showLibraries = !showLibraries;
                listScroll = 0;
                return true;
            }
            if (mouseX < getX() + leftWidth()) {
                List<Row> rows = rows();
                int index = listScroll + ((int) mouseY - listTop()) / ROW;
                if (mouseY >= listTop() && index >= 0 && index < rows.size()) {
                    Row row = rows.get(index);
                    boolean onExpander = row.depth() == 0 && children.containsKey(row.mod().id())
                            && mouseX <= getX() + 12;
                    if (onExpander) {
                        if (!EXPANDED.add(row.mod().id())) {
                            EXPANDED.remove(row.mod().id());
                        }
                        listScroll = Math.min(listScroll, Math.max(0, rows().size() - visibleRows()));
                    } else {
                        selectedId = row.mod().id();
                    }
                }
                return true;
            }

            ModEntry mod = selected();
            if (mod == null) {
                return true;
            }
            int rightX = getX() + leftWidth() + 8;
            Rect[] actions = actionRects(rightX, width - leftWidth() - 8);
            if (actions[0].contains(mouseX, mouseY)) {
                openUrl(mod.issues());
                return true;
            }
            if (actions[1].contains(mouseX, mouseY)) {
                openUrl(mod.homepage());
                return true;
            }
            if (actions[2].contains(mouseX, mouseY)) {
                openConfig(mod);
                return true;
            }
            return true;
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY,
                                     double scrollX, double scrollY) {
            if (!visible || !isMouseOver(mouseX, mouseY)
                    || mouseX >= getX() + leftWidth() || mouseY < listTop()) {
                return false;
            }
            List<Row> rows = rows();
            int maxScroll = Math.max(0, rows.size() - visibleRows());
            int next = Math.clamp(listScroll - (int) Math.signum(scrollY), 0, maxScroll);
            if (next == listScroll) {
                return false;
            }
            listScroll = next;
            return true;
        }

        private void openUrl(@Nullable String url) {
            if (url == null) {
                return;
            }
            try {
                com.mojang.blaze3d.Blaze3D.openUri(java.net.URI.create(url));
            } catch (RuntimeException error) {
                CelestiaSettingScreen.LOGGER.warn("Could not open {}", url, error);
            }
        }

        private void openConfig(ModEntry mod) {
            if (mod.configCategory() != null
                    && content.screen() instanceof CelestiaSettingsScreen shell) {
                shell.openCategory(mod.configCategory());
                return;
            }
            Screen screen = ModMenuBridge.createConfigScreen(mod.container(), content.screen());
            if (screen != null) {
                Minecraft.getInstance().gui.setScreen(screen);
            }
        }

        private static Component initial(ModEntry mod) {
            return Component.literal(mod.name().isBlank()
                    ? "?"
                    : mod.name().substring(0, 1).toUpperCase(Locale.ROOT));
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
