package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

/**
 * Écran ouvert, interface masquée (F1) et visibilité d'un widget : jusqu'à la 26.1, sur {@code Minecraft} et
 * {@code Options} ; depuis la 26.2, sur {@code Minecraft.gui} (shared/src/mc2602) ; en 26.4, {@code AbstractWidget.visible}
 * n'est plus public (shared/src/mc2604). Charnière facultative : une couche qui n'en a pas besoin ne la remplace pas.
 */
public final class Screens {
    private Screens() {}

    /** Ouvre un écran ({@code null} : retour au jeu). */
    public static void set(Minecraft mc, Screen screen) {
        mc.setScreen(screen);
    }

    /** Écran ouvert, ou {@code null} en jeu. */
    public static Screen current(Minecraft mc) {
        return mc.screen;
    }

    /** Interface masquée par F1. */
    static boolean hideGui(Minecraft mc) {
        return mc.options.hideGui;
    }

    /** Widget affiché (test de bout en bout seulement). */
    static boolean isVisible(AbstractWidget w) {
        return w.visible;
    }
}
