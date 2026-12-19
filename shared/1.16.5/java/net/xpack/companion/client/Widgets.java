package net.xpack.companion.client;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Boutons et champs, version 1.16.5 : comme la 1.18.2 (pas de {@code Button.builder} ni de {@code Tooltip}),
 * et pas encore de {@code CycleButton} (1.17) : {@link Cycle} le remplace, avec le même affichage
 * (« libellé : valeur », textes du jeu {@code options.generic_value}, {@code options.on}/{@code options.off})
 * et les mêmes gestes (clic : valeur suivante, Maj+clic ou molette vers le haut : précédente).
 * Voir le {@code Widgets} de shared/commun.
 */
public final class Widgets {
    private static final int TOOLTIP_WIDTH = 200;
    private static final List<Boolean> ON_OFF = net.xpack.companion.core.J8.listOf(Boolean.TRUE, Boolean.FALSE);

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

    /** 1.16.5 : pas de texte d'aide dans un champ vide ({@code EditBox.setHint} date de la 1.19.3). */
    static void hint(EditBox box, Component hint) {}

    static void moveTo(AbstractWidget w, int x, int y) {
        w.x = x;
        w.y = y;
    }

    static int x(AbstractWidget w) {
        return w.x;
    }

    static int y(AbstractWidget w) {
        return w.y;
    }

    /** Zone de saisie du message au support : un champ sur une ligne, sans texte d'aide (comme en 1.18.2). */
    static AbstractWidget multiLine(Font font, int x, int y, int width, int height, Component placeholder, int limit,
                                    String value, Consumer<String> onChange) {
        EditBox box = new EditBox(font, x, y, width, 20, placeholder);
        box.setMaxLength(limit);
        box.setValue(value);
        box.setResponder(onChange);
        return box;
    }

    /** Bouton oui/non, « libellé : ON/OFF » ; chaque clic inverse la valeur et appelle {@code onChange}. */
    static AbstractWidget onOff(boolean initial, int x, int y, int width, int height, Component label, Consumer<Boolean> onChange) {
        return new Cycle<>(ON_OFF, initial, v -> Game.translatableKey(v ? "options.on" : "options.off"),
                x, y, width, height, label, onChange);
    }

    /** Bouton à valeurs, « libellé : valeur » ; chaque clic passe à la suivante (Maj : la précédente). */
    static <T> AbstractWidget cycle(List<T> values, T initial, Function<T, Component> display, int x, int y, int width, int height,
                                    Component label, Consumer<T> onChange) {
        return new Cycle<>(values, initial, display, x, y, width, height, label, onChange);
    }

    static boolean isCycle(AbstractWidget w) {
        return w instanceof Cycle;
    }

    static void pressCycle(AbstractWidget w) {
        ((Cycle<?>) w).onPress();
    }

    /** Équivalent du {@code CycleButton} de la 1.17+ (mêmes gestes, même texte). */
    static final class Cycle<T> extends Button {
        private final List<T> values;
        private final Function<T, Component> display;
        private final Component label;
        private final Consumer<T> onChange;
        private int index;
        private T value;

        Cycle(List<T> values, T initial, Function<T, Component> display, int x, int y, int width, int height,
              Component label, Consumer<T> onChange) {
            super(x, y, width, height, Game.empty(), b -> {});
            this.values = values;
            this.display = display;
            this.label = label;
            this.onChange = onChange;
            this.value = initial;
            this.index = values.indexOf(initial);
            updateMessage();
        }

        @Override
        public void onPress() {
            cycle(Screen.hasShiftDown() ? -1 : 1);
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
            if (delta > 0) cycle(-1);
            else if (delta < 0) cycle(1);
            return true;
        }

        private void cycle(int step) {
            index = Math.floorMod(index + step, values.size());
            value = values.get(index);
            updateMessage();
            onChange.accept(value);
        }

        private void updateMessage() {
            setMessage(Game.translatableKey("options.generic_value", label, display.apply(value)));
        }
    }
}
