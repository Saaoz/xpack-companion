package net.xpack.companion.client;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

/**
 * Boutons et champs des écrans du mod, version 1.21.11 : {@code MultiLineEditBox} se crée par un
 * constructeur de widget, {@code CycleButton.builder} demande une valeur de départ et un clic est un
 * événement ({@code MouseButtonEvent}). Voir le {@code Widgets} de shared/commun.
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

    static void moveTo(AbstractWidget w, int x, int y) {
        w.setX(x);
        w.setY(y);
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
        MultiLineEditBox box = new MultiLineEditBox.Builder().setX(x).setY(y).setPlaceholder(placeholder)
                .build(font, width, height, Game.empty());
        box.setCharacterLimit(limit);
        box.setValue(value);
        box.setValueListener(onChange);
        return box;
    }

    /** Bouton oui/non, « libellé : ON/OFF » ; chaque clic inverse la valeur et appelle {@code onChange}. */
    static AbstractWidget onOff(boolean initial, int x, int y, int width, int height, Component label, Consumer<Boolean> onChange) {
        return CycleButton.onOffBuilder(initial).create(x, y, width, height, label, (b, v) -> onChange.accept(v));
    }

    /** Bouton à valeurs, « libellé : valeur » ; chaque clic passe à la suivante (Maj : la précédente). */
    static <T> AbstractWidget cycle(List<T> values, T initial, Function<T, Component> display, int x, int y, int width, int height,
                                    Component label, Consumer<T> onChange) {
        return CycleButton.builder(display).withValues(values).withInitialValue(initial)
                .create(x, y, width, height, label, (b, v) -> onChange.accept(v));
    }

    /** Vrai pour un bouton créé par {@link #onOff} ou {@link #cycle} (test des écrans, SmokeTest). */
    static boolean isCycle(AbstractWidget w) {
        return w instanceof CycleButton;
    }

    /** Presse un bouton à valeurs comme un clic gauche (SmokeTest). */
    static void pressCycle(AbstractWidget w) {
        ((CycleButton<?>) w).onPress(new MouseButtonEvent(0, 0, new MouseButtonInfo(0, 0)));
    }
}
