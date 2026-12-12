package com.drehverschluss.flaskborne.platform;

import com.drehverschluss.flaskborne.client.FlaskKeyMappings;
import com.drehverschluss.flaskborne.platform.services.IFlaskKeys;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

/** {@link IFlaskKeys} on NeoForge. Only loaded on a client ({@code Services.keys()}). */
public class NeoForgeFlaskKeys implements IFlaskKeys {
    @Override
    public int count() {
        return FlaskKeyMappings.COUNT;
    }

    @Override
    public Component keyMessage(int slot) {
        return FlaskKeyMappings.keyMessage(slot);
    }

    @Override
    public KeyMapping mapping(int slot) {
        return FlaskKeyMappings.mapping(slot);
    }
}
