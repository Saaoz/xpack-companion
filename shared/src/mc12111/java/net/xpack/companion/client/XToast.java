package net.xpack.companion.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;

/**
 * Base des toasts du mod, version 1.21.11. Le jeu sépare maintenant la mise à jour ({@code update}, qui
 * décide de la visibilité) du dessin ({@code render}) ; nos toasts décident de leur durée en dessinant,
 * donc la visibilité demandée est celle du dernier dessin. Voir le {@code XToast} de shared/src/main.
 */
abstract class XToast implements Toast {
    private Toast.Visibility wanted = Toast.Visibility.SHOW;
    private ToastManager manager;

    @Override
    public final Toast.Visibility getWantedVisibility() {
        return wanted;
    }

    @Override
    public final void update(ToastManager toasts, long fullyVisibleForMs) {
        manager = toasts;
    }

    @Override
    public final void render(GuiGraphics g, Font font, long fullyVisibleForMs) {
        if (manager != null) wanted = render(new Gfx(g), new ToastHost(manager), fullyVisibleForMs);
    }

    abstract Visibility render(Gfx g, ToastHost host, long timeSinceLastVisible);
}
