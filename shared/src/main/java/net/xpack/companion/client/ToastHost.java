package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.xpack.companion.mixin.ToastComponentAccessor;

/**
 * Le gestionnaire de toasts du jeu, vu par le mod. Il existe pour que {@link XToast}, {@link XPackToasts}
 * et les mixins ne nomment pas {@code ToastComponent}, devenu {@code ToastManager} en 1.21.2 : les
 * versions récentes ont leur propre {@code ToastHost} (même chemin dans {@code shared/src/mcXXXX}).
 * Ici, Minecraft 1.16 à 1.21.1.
 */
public final class ToastHost {
    private final ToastComponent toasts;

    public ToastHost(ToastComponent toasts) {
        this.toasts = toasts;
    }

    public static ToastHost of(Minecraft mc) {
        return new ToastHost(mc.getToasts());
    }

    Font font() {
        return toasts.getMinecraft().font;
    }

    /** Durée d'affichage, allongée par l'option d'accessibilité « durée des notifications ». */
    double time(long ms) {
        return Compat.toastTime(toasts, ms);
    }

    void add(XToast toast) {
        toasts.addToast(toast);
    }

    /** Un de nos toasts est affiché ou en attente dans la file du jeu. */
    boolean shows(Class<? extends XToast> type) {
        return toasts.getToast(type, Toast.NO_TOKEN) != null;
    }

    /** Un toast de succès du jeu est affiché. */
    boolean showsGameAdvancement() {
        return toasts.getToast(AdvancementToast.class, Toast.NO_TOKEN) != null;
    }

    /** File d'attente du jeu (mixin facultatif) : sans lui, on ne sait pas si le jeu a des toasts en attente, on suppose que non. */
    boolean queuedByGame() {
        try {
            return !((ToastComponentAccessor) toasts).xpack$queued().isEmpty();
        } catch (ClassCastException | LinkageError e) {
            return false;
        }
    }
}
