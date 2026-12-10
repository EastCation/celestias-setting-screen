package com.terraformersmc.modmenu.api;

import java.util.Map;
import java.util.function.Consumer;

/**
 * Minimal stand-in for Mod Menu's entrypoint interface. It only contains the
 * members mods override; the static helpers of the real interface are not
 * needed to build a config screen and are intentionally omitted.
 */
public interface ModMenuApi {
    default ConfigScreenFactory<?> getModConfigScreenFactory() {
        return null;
    }

    default UpdateChecker getUpdateChecker() {
        return null;
    }

    default Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
        return Map.of();
    }

    default Map<String, UpdateChecker> getProvidedUpdateCheckers() {
        return Map.of();
    }

    default void attachModpackBadges(Consumer<String> consumer) {
    }
}
