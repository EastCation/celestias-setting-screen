package cn.moerain.celestia.setting.fabric;

import cn.moerain.celestia.setting.CelestiaSettingScreen;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Opens a mod's config screen through the {@code modmenu} entrypoint even when
 * Mod Menu itself is not installed.
 *
 * <p>The Mod Menu API classes are shipped as resources ({@code celestia/modmenu-stub})
 * and are defined inside a private class loader. Because they never touch the
 * game class path, installing the real Mod Menu keeps its own classes untouched;
 * in that case the built-in mod list is hidden anyway and this bridge is not
 * used.</p>
 */
public final class ModMenuBridge {
    private static final String API_PACKAGE = "com.terraformersmc.modmenu.api.";
    private static final String MODMENU_PACKAGE = "com.terraformersmc.modmenu.";
    private static final String STUB_ROOT = "celestia/modmenu-stub/";
    private static final String API_BYTES = "com/terraformersmc/modmenu/api/";

    private static final Map<String, Optional<Handle>> HANDLES = new HashMap<>();

    private ModMenuBridge() {
    }

    public static boolean hasConfig(ModContainer container) {
        return handle(container) != null;
    }

    public static @Nullable Screen createConfigScreen(ModContainer container, Screen parent) {
        Handle handle = handle(container);
        if (handle == null) {
            return null;
        }
        try {
            Class<?> factoryType = handle.loader().loadClass(API_PACKAGE + "ConfigScreenFactory");
            Object screen = factoryType.getMethod("create", Screen.class)
                    .invoke(handle.factory(), parent);
            return screen instanceof Screen result ? result : null;
        } catch (Throwable error) {
            CelestiaSettingScreen.LOGGER.warn("Could not open the Mod Menu config screen for {}",
                    container.getMetadata().getId(), error);
            return null;
        }
    }

    private static @Nullable Handle handle(ModContainer container) {
        String id = container.getMetadata().getId();
        Optional<Handle> cached = HANDLES.get(id);
        if (cached != null) {
            return cached.orElse(null);
        }
        Handle handle = instantiate(container);
        HANDLES.put(id, Optional.ofNullable(handle));
        return handle;
    }

    private static @Nullable Handle instantiate(ModContainer container) {
        // This fallback only exists without Mod Menu. If it is present the real
        // API and the Mod Menu screen take over.
        if (FabricLoader.getInstance().isModLoaded("modmenu")) {
            return null;
        }
        String entrypoint = modMenuEntrypoint(container);
        if (entrypoint == null) {
            return null;
        }
        try {
            BridgeLoader loader = new BridgeLoader(ModMenuBridge.class.getClassLoader(), container, entrypoint);
            Class<?> type = loader.loadClass(entrypoint);
            Constructor<?> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            Object instance = constructor.newInstance();
            Class<?> api = loader.loadClass(API_PACKAGE + "ModMenuApi");
            Object factory = api.getMethod("getModConfigScreenFactory").invoke(instance);
            if (factory == null) {
                return null;
            }
            return new Handle(loader, factory);
        } catch (Throwable error) {
            CelestiaSettingScreen.LOGGER.warn("Could not create the Mod Menu entrypoint {} of {}",
                    entrypoint, container.getMetadata().getId(), error);
            return null;
        }
    }

    /** Reads the first class name from the mod's {@code modmenu} entrypoint. */
    private static @Nullable String modMenuEntrypoint(ModContainer container) {
        Optional<Path> metadata = container.findPath("fabric.mod.json");
        if (metadata.isEmpty()) {
            return null;
        }
        try (InputStream in = Files.newInputStream(metadata.get())) {
            JsonObject root = JsonParser.parseString(
                    new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonElement entrypoints = root.get("entrypoints");
            if (entrypoints == null || !entrypoints.isJsonObject()) {
                return null;
            }
            JsonElement modmenu = entrypoints.getAsJsonObject().get("modmenu");
            if (modmenu == null || !modmenu.isJsonArray()) {
                return null;
            }
            for (JsonElement element : modmenu.getAsJsonArray()) {
                String value = entrypointValue(element);
                if (value != null && !value.isBlank()) {
                    return value;
                }
            }
        } catch (Exception error) {
            CelestiaSettingScreen.LOGGER.warn("Could not read the Mod Menu entrypoint of {}",
                    container.getMetadata().getId(), error);
        }
        return null;
    }

    private static @Nullable String entrypointValue(JsonElement element) {
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            return element.getAsString();
        }
        if (element.isJsonObject()) {
            JsonElement value = element.getAsJsonObject().get("value");
            if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
                return value.getAsString();
            }
        }
        return null;
    }

    private record Handle(ClassLoader loader, Object factory) {
    }

    /**
     * A throw-away parent-first loader that only isolates the Mod Menu API
     * classes and the entrypoint class (plus classes from the same jar that
     * implement or reference the API). Everything else is shared with the game.
     */
    private static final class BridgeLoader extends ClassLoader {
        private final ModContainer container;
        private final String entrypoint;
        private final Map<String, byte[]> local = new HashMap<>();

        private BridgeLoader(ClassLoader parent, ModContainer container, String entrypoint) {
            super("celestia-modmenu-bridge", parent);
            this.container = container;
            this.entrypoint = entrypoint;
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            byte[] bytes = isolatedBytes(name);
            if (bytes == null) {
                return super.loadClass(name, resolve);
            }
            synchronized (getClassLoadingLock(name)) {
                Class<?> type = findLoadedClass(name);
                if (type == null) {
                    type = defineClass(name, bytes, 0, bytes.length);
                }
                if (resolve) {
                    resolveClass(type);
                }
                return type;
            }
        }

        private byte @Nullable [] isolatedBytes(String name) {
            if (name.startsWith(MODMENU_PACKAGE)) {
                return stubBytes(name);
            }
            if (name.equals(entrypoint) || name.startsWith(entrypoint + "$")) {
                return modBytes(name);
            }
            if (isPlatform(name)) {
                return null;
            }
            byte[] cached = local.get(name);
            if (cached != null) {
                return cached;
            }
            byte[] bytes = modBytes(name);
            if (bytes != null && referencesApi(bytes)) {
                local.put(name, bytes);
                return bytes;
            }
            return null;
        }

        private byte @Nullable [] stubBytes(String name) {
            return resource(STUB_ROOT + name.replace('.', '/') + ".class");
        }

        private byte @Nullable [] modBytes(String name) {
            Optional<Path> path = container.findPath(name.replace('.', '/') + ".class");
            if (path.isEmpty()) {
                return null;
            }
            try {
                return Files.readAllBytes(path.get());
            } catch (Exception error) {
                return null;
            }
        }

        private byte @Nullable [] resource(String path) {
            try (InputStream in = getParent().getResourceAsStream(path)) {
                return in == null ? null : in.readAllBytes();
            } catch (Exception error) {
                return null;
            }
        }

        private static boolean isPlatform(String name) {
            return name.startsWith("java.")
                    || name.startsWith("javax.")
                    || name.startsWith("jdk.")
                    || name.startsWith("sun.")
                    || name.startsWith("net.minecraft.")
                    || name.startsWith("com.mojang.")
                    || name.startsWith("net.fabricmc.")
                    || name.startsWith("org.spongepowered.")
                    || name.startsWith("org.jspecify.")
                    || name.startsWith("com.google.");
        }

        /** True when the class file mentions the Mod Menu API in its constant pool. */
        private static boolean referencesApi(byte[] bytes) {
            byte[] needle = API_BYTES.getBytes(StandardCharsets.US_ASCII);
            int last = bytes.length - needle.length;
            search:
            for (int i = 0; i <= last; i++) {
                for (int j = 0; j < needle.length; j++) {
                    if (bytes[i + j] != needle[j]) {
                        continue search;
                    }
                }
                return true;
            }
            return false;
        }
    }
}
