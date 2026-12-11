package net.xpack.companion.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;

/**
 * Base des toasts du mod : ils dessinent dans {@link #render(Gfx, ToastHost, long)}, qui ne
 * dépend pas de la version du jeu. Ici, Minecraft 1.20 et plus ; les versions plus anciennes ont
 * leur propre {@code XToast} (même chemin dans {@code shared/src/mcXXXX}).
 */
abstract class XToast implements Toast {
    @Override
    public final Visibility render(GuiGraphics g, ToastComponent toasts, long timeSinceLastVisible) {
        return render(new Gfx(g), new ToastHost(toasts), timeSinceLastVisible);
    }

    abstract Visibility render(Gfx g, ToastHost host, long timeSinceLastVisible);
}
