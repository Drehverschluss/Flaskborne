package com.drehverschluss.flaskborne.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import org.jetbrains.annotations.Nullable;

/** Client only: the registries of the level the player is in (the synced datapack registries included). */
public final class ClientRegistries {
    private ClientRegistries() {}

    @Nullable
    public static RegistryAccess current() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            return mc.level.registryAccess();
        }
        return mc.getConnection() != null ? mc.getConnection().registryAccess() : null;
    }
}
