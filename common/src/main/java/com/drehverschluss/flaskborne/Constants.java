package com.drehverschluss.flaskborne;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Ids and the logger shared by all modules. */
public final class Constants {
    public static final String MOD_ID = "flaskborne";
    public static final String MOD_NAME = "Flaskborne";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

    private Constants() {}
}
