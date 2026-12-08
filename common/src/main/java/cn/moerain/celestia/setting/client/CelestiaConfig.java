package cn.moerain.celestia.setting.client;

import cn.moerain.celestia.setting.CelestiaSettingScreen;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;
import dev.architectury.platform.Platform;
import net.minecraft.util.GsonHelper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Small client config shared by every mod using the Celestia shell. */
public final class CelestiaConfig {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .setStrictness(Strictness.STRICT)
            .create();
    private static final Path FILE = Platform.getConfigFolder()
            .resolve("celestias-setting-screen/config.json");

    private static boolean loaded;
    private static boolean restyleVanillaScreens = true;

    private CelestiaConfig() {
    }

    public static synchronized boolean restyleVanillaScreens() {
        load();
        return restyleVanillaScreens;
    }

    public static synchronized void setRestyleVanillaScreens(boolean value) {
        load();
        if (restyleVanillaScreens != value) {
            restyleVanillaScreens = value;
            save();
        }
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (!Files.isRegularFile(FILE)) {
            return;
        }
        try {
            JsonObject root = GsonHelper.parse(Files.readString(FILE));
            restyleVanillaScreens = GsonHelper.getAsBoolean(root, "restyle_vanilla_screens", true);
        } catch (IOException | RuntimeException error) {
            CelestiaSettingScreen.LOGGER.warn("Could not read {}", FILE, error);
        }
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            JsonObject root = new JsonObject();
            root.addProperty("restyle_vanilla_screens", restyleVanillaScreens);
            Files.writeString(FILE, GSON.toJson(root));
        } catch (IOException error) {
            CelestiaSettingScreen.LOGGER.warn("Could not write {}", FILE, error);
        }
    }
}
