package com.terraformersmc.modmenu.api;

import net.minecraft.client.gui.screens.Screen;

/** Minimal stand-in for Mod Menu's config screen factory. */
public interface ConfigScreenFactory<S extends Screen> {
    S create(Screen parent);
}
