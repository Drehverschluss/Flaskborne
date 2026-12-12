package com.drehverschluss.flaskborne.platform;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.platform.services.IFlaskKeys;
import com.drehverschluss.flaskborne.platform.services.IFlaskNetwork;
import com.drehverschluss.flaskborne.platform.services.IFlaskSlots;
import com.drehverschluss.flaskborne.platform.services.IManaBridge;
import com.drehverschluss.flaskborne.platform.services.IPlatformHelper;
import java.util.ServiceLoader;

/**
 * The loader specific parts of Flaskborne, behind small interfaces (MultiLoader template pattern). Every loader module
 * ships one implementation per interface and lists it in {@code META-INF/services/<interface>}; Java's
 * {@link ServiceLoader} finds it. Common code only talks to these fields, never to NeoForge or Fabric classes.
 */
public final class Services {
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);
    /** The flask slots (NeoForge: Curios). */
    public static final IFlaskSlots SLOTS = load(IFlaskSlots.class);
    /** Sending packets. */
    public static final IFlaskNetwork NETWORK = load(IFlaskNetwork.class);
    /** Mana through the mana mod (NeoForge: RunelessRPG), or {@link IManaBridge#NONE}. */
    public static final IManaBridge MANA = load(IManaBridge.class);

    private Services() {}

    /** The drink keys. Client only: loaded on first use, so a dedicated server never touches the client classes. */
    public static IFlaskKeys keys() {
        return ClientHolder.KEYS;
    }

    /** Loads the one implementation of a service the current loader module provides. */
    public static <T> T load(Class<T> clazz) {
        T service = ServiceLoader.load(clazz)
                .findFirst()
                .orElseThrow(() -> new NullPointerException("Failed to load service for " + clazz.getName()));
        Constants.LOG.debug("Loaded {} for service {}", service, clazz);
        return service;
    }

    private static final class ClientHolder {
        static final IFlaskKeys KEYS = load(IFlaskKeys.class);
    }
}
