package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.xpack.companion.mixin.ToastComponentAccessor;

/** Le gestionnaire de toasts du jeu, version 26.2 et plus ({@code Minecraft.gui.toastManager()}). Voir le {@code ToastHost} de shared/src/main. */
public final class ToastHost {
    private final ToastManager toasts;

    public ToastHost(ToastManager toasts) {
        this.toasts = toasts;
    }

    public static ToastHost of(Minecraft mc) {
        return new ToastHost(mc.gui.toastManager());
    }

    Font font() {
        return toasts.getMinecraft().font;
    }

    /** Durée d'affichage, allongée par l'option d'accessibilité « durée des notifications ». */
    double time(long ms) {
        return ms * toasts.getNotificationDisplayTimeMultiplier();
    }

    void add(XToast toast) {
        toasts.addToast(toast);
    }

    boolean shows(Class<? extends XToast> type) {
        return toasts.getToast(type, Toast.NO_TOKEN) != null;
    }

    boolean showsGameAdvancement() {
        return toasts.getToast(AdvancementToast.class, Toast.NO_TOKEN) != null;
    }

    boolean queuedByGame() {
        try {
            return !((ToastComponentAccessor) toasts).xpack$queued().isEmpty();
        } catch (ClassCastException | LinkageError e) {
            return false;
        }
    }
}
