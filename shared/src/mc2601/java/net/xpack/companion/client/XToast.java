package net.xpack.companion.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;

/**
 * Base des toasts du mod, version 26.x : comme en 1.21.11 ({@code update}, puis dessin), le dessin
 * s'appelant maintenant {@code extractRenderState(GuiGraphicsExtractor, …)}. Voir le {@code XToast} de
 * shared/src/mc12111.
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
    public final void extractRenderState(GuiGraphicsExtractor g, Font font, long fullyVisibleForMs) {
        if (manager != null) wanted = render(new Gfx(g), new ToastHost(manager), fullyVisibleForMs);
    }

    abstract Visibility render(Gfx g, ToastHost host, long timeSinceLastVisible);
}
