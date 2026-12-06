package net.xpack.companion.client;

import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/**
 * Boutons et champs des écrans du mod, créés de la même façon dans toutes les versions. Ici,
 * Minecraft 1.20 et plus ({@code Button.builder}, {@code Tooltip}) ; les versions plus anciennes ont
 * leur propre {@code Widgets} (même chemin dans {@code shared/src/mcXXXX}).
 */
public final class Widgets {
    private Widgets() {}

    public static Button button(Component message, Button.OnPress onPress, int x, int y, int width, int height) {
        return Button.builder(message, onPress).bounds(x, y, width, height).build();
    }

    /** Bouton avec une bulle d'aide au survol ({@code tooltip} null : pas de bulle). */
    public static Button button(Component message, Button.OnPress onPress, int x, int y, int width, int height, Component tooltip) {
        Button.Builder b = Button.builder(message, onPress).bounds(x, y, width, height);
        if (tooltip != null) b.tooltip(Tooltip.create(tooltip));
        return b.build();
    }

    /** Texte gris affiché dans un champ vide. */
    static void hint(EditBox box, Component hint) {
        box.setHint(hint);
    }

    static int x(AbstractWidget w) {
        return w.getX();
    }

    static int y(AbstractWidget w) {
        return w.getY();
    }

    /** Zone de saisie de plusieurs lignes (message au support), avec texte d'aide quand elle est vide. */
    static AbstractWidget multiLine(Font font, int x, int y, int width, int height, Component placeholder, int limit,
                                    String value, Consumer<String> onChange) {
        MultiLineEditBox box = new MultiLineEditBox(font, x, y, width, height, placeholder, Game.empty());
        box.setCharacterLimit(limit);
        box.setValue(value);
        box.setValueListener(onChange);
        return box;
    }
}
