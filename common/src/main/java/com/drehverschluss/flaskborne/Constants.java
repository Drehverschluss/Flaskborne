package com.drehverschluss.flaskborne;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Ids and the logger shared by all modules. */
public final class Constants {
    public static final String MOD_ID = "flaskborne";
    public static final String MOD_NAME = "Flaskborne";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

    /** Id of the Curios slot type (and of the Accessories slot) that holds the flasks. */
    public static final String SLOT_ID = "flask";

    private Constants() {}

    /** {@code flaskborne:<path>} */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
