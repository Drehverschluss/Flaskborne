package com.drehverschluss.flaskborne.platform.services;

import net.minecraft.core.RegistryAccess;
import org.jetbrains.annotations.Nullable;

/** Facts about the loader and the installed mods. */
public interface IPlatformHelper {
    /** "NeoForge" or "Fabric". */
    String getPlatformName();

    /** Is a mod with this id installed (valid once mod loading has started). */
    boolean isModLoaded(String modId);

    /** Running in a development environment (Gradle run). */
    boolean isDevelopmentEnvironment();

    /** "development" or "production". */
    default String getEnvironmentName() {
        return isDevelopmentEnvironment() ? "development" : "production";
    }

    /**
     * The registries of the side this code runs on: the client level's on the client thread, the server's on the
     * server thread. Null when there is none (title screen, before the server started). Needed where vanilla passes
     * no registries, e.g. {@code Item#getName(ItemStack)}.
     */
    @Nullable
    RegistryAccess currentRegistries();
}
