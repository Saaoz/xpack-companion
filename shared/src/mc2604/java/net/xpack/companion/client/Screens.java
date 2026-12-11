package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

/**
 * Version 26.4 : comme en 26.2 (shared/src/mc2602), {@code AbstractWidget.visible} n'étant plus public
 * ({@code isVisible()}). Voir le {@code Screens} de shared/src/main.
 */
public final class Screens {
    private Screens() {}

    /** Ouvre un écran ({@code null} : retour au jeu). */
    public static void set(Minecraft mc, Screen screen) {
        mc.gui.setScreen(screen);
    }

    /** Écran ouvert, ou {@code null} en jeu. */
    public static Screen current(Minecraft mc) {
        return mc.gui.screen();
    }

    /** Interface masquée par F1. */
    static boolean hideGui(Minecraft mc) {
        return mc.gui.hud.isHidden();
    }

    /** Widget affiché (test de bout en bout seulement). */
    static boolean isVisible(AbstractWidget w) {
        return w.isVisible();
    }
}
