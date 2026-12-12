package com.drehverschluss.flaskborne.platform.services;

import java.nio.file.Path;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** Facts about the loader and the installed mods. */
public interface IPlatformHelper {
    /** "NeoForge" or "Fabric". */
    String getPlatformName();

    /** Is a mod with this id installed (valid once mod loading has started). */
    boolean isModLoaded(String modId);

    /** Running on a physical client (false on a dedicated server). */
    boolean isClient();

    /** Display name of an installed mod, or the id itself if there is no such mod. */
    String modName(String modId);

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

    /** The game's config folder ({@code config/}); Flaskborne's files are in {@code config/flaskborne/}. */
    Path getConfigDir();

    /**
     * Is this a fake player (Create deployer, MineColonies citizen, other machines)? NeoForge: {@code isFakePlayer()},
     * true for every {@code FakePlayer}. The UUID cannot tell: deployers and MineColonies use the owner's UUID.
     */
    boolean isFakePlayer(ServerPlayer player);
}
