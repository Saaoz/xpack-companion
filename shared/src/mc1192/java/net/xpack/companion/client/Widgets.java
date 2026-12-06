package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Boutons et champs, version 1.19.2 : pas encore de {@code Button.builder} ni de {@code Tooltip}
 * (la bulle d'aide est dessinée par le bouton, sur l'écran ouvert). Voir le {@code Widgets} de shared/src/main.
 */
public final class Widgets {
    private static final int TOOLTIP_WIDTH = 200;

    private Widgets() {}

    public static Button button(Component message, Button.OnPress onPress, int x, int y, int width, int height) {
        return new Button(x, y, width, height, message, onPress);
    }

    /** Bouton avec une bulle d'aide au survol ({@code tooltip} null : pas de bulle). */
    public static Button button(Component message, Button.OnPress onPress, int x, int y, int width, int height, Component tooltip) {
        if (tooltip == null) return button(message, onPress, x, y, width, height);
        return new Button(x, y, width, height, message, onPress, (b, pose, mouseX, mouseY) -> {
            Minecraft mc = Minecraft.getInstance();
            Screen screen = mc.screen;
            if (screen != null) screen.renderTooltip(pose, mc.font.split(tooltip, TOOLTIP_WIDTH), mouseX, mouseY);
        });
    }

    /** 1.19.2 : pas de texte d'aide dans un champ vide ({@code EditBox.setHint} date de la 1.19.3). */
    static void hint(EditBox box, Component hint) {}

    static int x(AbstractWidget w) {
        return w.x;
    }

    static int y(AbstractWidget w) {
        return w.y;
    }
}
