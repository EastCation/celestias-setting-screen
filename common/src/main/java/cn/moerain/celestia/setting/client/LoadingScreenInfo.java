package cn.moerain.celestia.setting.client;

import cn.moerain.celestia.setting.CelestiaSettingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.WorldStem;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DebugLevelSource;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldGenSettings;

import java.util.Optional;

/**
 * Information about the single-player world currently being loaded. It is
 * captured from the {@link WorldStem} before the integrated server starts and
 * read back by the level loading screen.
 */
public final class LoadingScreenInfo {
    private static final String[] TIPS = {
            "screen.celestias_setting_screen.loading.tip.1",
            "screen.celestias_setting_screen.loading.tip.2",
            "screen.celestias_setting_screen.loading.tip.3",
            "screen.celestias_setting_screen.loading.tip.4",
            "screen.celestias_setting_screen.loading.tip.5",
            "screen.celestias_setting_screen.loading.tip.6",
            "screen.celestias_setting_screen.loading.tip.7",
            "screen.celestias_setting_screen.loading.tip.8",
            "screen.celestias_setting_screen.loading.tip.9",
            "screen.celestias_setting_screen.loading.tip.10",
            "screen.celestias_setting_screen.loading.tip.11",
            "screen.celestias_setting_screen.loading.tip.12",
            "screen.celestias_setting_screen.loading.tip.13",
            "screen.celestias_setting_screen.loading.tip.14",
            "screen.celestias_setting_screen.loading.tip.15",
            "screen.celestias_setting_screen.loading.tip.16",
            "screen.celestias_setting_screen.loading.tip.17",
            "screen.celestias_setting_screen.loading.tip.18",
            "screen.celestias_setting_screen.loading.tip.19",
            "screen.celestias_setting_screen.loading.tip.20",
            "screen.celestias_setting_screen.loading.tip.21",
            "screen.celestias_setting_screen.loading.tip.22",
            "screen.celestias_setting_screen.loading.tip.23",
            "screen.celestias_setting_screen.loading.tip.24",
            "screen.celestias_setting_screen.loading.tip.25",
            "screen.celestias_setting_screen.loading.tip.26"
    };

    private static boolean hasWorld;
    private static long seed;
    private static String worldType = "normal";

    private LoadingScreenInfo() {
    }

    public static void capture(WorldStem stem) {
        if (stem == null) {
            return;
        }
        try {
            WorldGenSettings settings = stem.worldDataAndGenSettings().genSettings();
            seed = settings.options().seed();
            LevelStem overworld = settings.dimensions().dimensions().get(LevelStem.OVERWORLD);
            worldType = classify(overworld == null ? null : overworld.generator());
            hasWorld = true;
        } catch (RuntimeException error) {
            hasWorld = false;
            CelestiaSettingScreen.LOGGER.warn("Could not read world info for the loading screen", error);
        }
    }

    public static boolean hasWorld() {
        return hasWorld;
    }

    public static String seedText() {
        return Long.toString(seed);
    }

    public static Component worldTypeName() {
        return Component.translatable("screen.celestias_setting_screen.world_type." + worldType);
    }

    /**
     * Picks a stable tip for one loading screen instance, so it does not flicker
     * while the world is loading.
     */
    public static Component tip(Object screen) {
        String key = TIPS[Math.floorMod(System.identityHashCode(screen), TIPS.length)];
        return Component.translatable("screen.celestias_setting_screen.loading.tip",
                Component.translatable(key));
    }

    private static String classify(ChunkGenerator generator) {
        if (generator instanceof FlatLevelSource) {
            return "flat";
        }
        if (generator instanceof DebugLevelSource) {
            return "debug";
        }
        if (generator instanceof NoiseBasedChunkGenerator noise) {
            if (noise.getBiomeSource() instanceof FixedBiomeSource) {
                return "single_biome";
            }
            Optional<ResourceKey<NoiseGeneratorSettings>> key = noise.generatorSettings().unwrapKey();
            if (key.isPresent()) {
                ResourceKey<NoiseGeneratorSettings> value = key.get();
                if (value.equals(NoiseGeneratorSettings.LARGE_BIOMES)) {
                    return "large_biomes";
                }
                if (value.equals(NoiseGeneratorSettings.AMPLIFIED)) {
                    return "amplified";
                }
                if (value.equals(NoiseGeneratorSettings.FLOATING_ISLANDS)) {
                    return "floating_islands";
                }
            }
            return "normal";
        }
        return "custom";
    }
}
