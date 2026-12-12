package com.drehverschluss.flaskborne.config;

/** Frame of a flask slot in the HUD ({@code hud.frameStyle}). */
public enum FrameStyle {
    /** The hotbar socket of Hudscope, 24 x 24 (texture {@code flaskborne:hud/flask_socket}). */
    HUDSCOPE,
    /** One cell of the vanilla hotbar sprite {@code hud/hotbar}, cut out at runtime (resource packs apply), 22 x 22. */
    VANILLA
}
