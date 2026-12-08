package cn.moerain.celestia.setting.api;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Global registry of settings categories. Mods register their categories once
 * (usually from their client initializer) and every Celestia settings screen
 * created afterwards will show them.
 */
public final class SettingsRegistry {
    private static final SettingsRegistry INSTANCE = new SettingsRegistry();

    private final List<SettingsCategory> categories = new ArrayList<>();
    private String updateUrl = "https://github.com/EastCation/celestias-setting-screen/releases/latest";

    private SettingsRegistry() {
    }

    public static SettingsRegistry get() {
        return INSTANCE;
    }

    public void register(SettingsCategory category) {
        Objects.requireNonNull(category, "category");
        categories.removeIf(existing -> existing.id().equals(category.id()));
        categories.add(category);
    }

    public void unregister(String id) {
        categories.removeIf(existing -> existing.id().equals(id));
    }

    public List<SettingsCategory> categories() {
        List<SettingsCategory> sorted = new ArrayList<>(categories);
        sorted.sort(Comparator.comparingInt(SettingsCategory::order));
        return List.copyOf(sorted);
    }

    public String updateUrl() {
        return updateUrl;
    }

    public void updateUrl(String url) {
        this.updateUrl = Objects.requireNonNull(url, "url");
    }
}
