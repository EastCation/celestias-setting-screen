package com.terraformersmc.modmenu.api;

/** Minimal stand-in for Mod Menu's update channel enum. */
public enum UpdateChannel {
    ALPHA,
    BETA,
    RELEASE;

    public static UpdateChannel getUserPreference() {
        return RELEASE;
    }
}
