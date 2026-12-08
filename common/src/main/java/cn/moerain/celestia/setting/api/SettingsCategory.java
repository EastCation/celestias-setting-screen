package cn.moerain.celestia.setting.api;

import net.minecraft.network.chat.Component;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * One entry in the settings sidebar.
 *
 * <pre>{@code
 * SettingsRegistry.get().register(SettingsCategory.builder("example")
 *         .title(Component.literal("Example"))
 *         .tooltip(Component.literal("Example options"))
 *         .order(100)
 *         .content(content -> {
 *             content.section(Component.literal("General"));
 *             content.toggle(Component.literal("Enabled"), null,
 *                     ExampleConfig::enabled, ExampleConfig::setEnabled);
 *         })
 *         .build());
 * }</pre>
 */
public final class SettingsCategory {
    private final String id;
    private final Component title;
    private final Component tooltip;
    private final int order;
    private final Consumer<SettingsContent> content;

    private SettingsCategory(Builder builder) {
        this.id = builder.id;
        this.title = builder.title;
        this.tooltip = builder.tooltip;
        this.order = builder.order;
        this.content = builder.content;
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    public String id() {
        return id;
    }

    public Component title() {
        return title;
    }

    public Component tooltip() {
        return tooltip;
    }

    public int order() {
        return order;
    }

    public void build(SettingsContent content) {
        this.content.accept(content);
    }

    public static final class Builder {
        private final String id;
        private Component title;
        private Component tooltip;
        private int order = 100;
        private Consumer<SettingsContent> content = ignored -> {
        };

        private Builder(String id) {
            this.id = Objects.requireNonNull(id, "id");
        }

        public Builder title(Component title) {
            this.title = title;
            return this;
        }

        public Builder title(String translationKey) {
            return title(Component.translatable(translationKey));
        }

        public Builder tooltip(Component tooltip) {
            this.tooltip = tooltip;
            return this;
        }

        public Builder tooltip(String translationKey) {
            return tooltip(Component.translatable(translationKey));
        }

        public Builder order(int order) {
            this.order = order;
            return this;
        }

        public Builder content(Consumer<SettingsContent> content) {
            this.content = Objects.requireNonNull(content, "content");
            return this;
        }

        public SettingsCategory build() {
            Objects.requireNonNull(title, "title");
            if (tooltip == null) {
                tooltip = title;
            }
            return new SettingsCategory(this);
        }
    }
}
