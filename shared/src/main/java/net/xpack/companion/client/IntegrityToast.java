package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.world.item.ItemStack;
import net.xpack.companion.core.ToastLayout;

/**
 * Alerte « monde non comptabilisé » : raison courte de la détection, puis la touche pour contacter
 * le support, en alternance. Même style que les autres toasts XPack (#32), sans logo ; mise en
 * page : {@link ToastLayout#alert}. Reste {@link #DISPLAY_MS} ms pour laisser le temps de lire et de
 * réagir ; la phrase complète reste dans le chat. Les toasts ne sont pas cliquables, d'où la touche.
 */
final class IntegrityToast implements Toast {
    static final long DISPLAY_MS = ToastLayout.ALERT_MS;

    private final ToastLayout.Toast layout;
    private final ItemStack icon;

    /** {@code flaggedKey} : la phrase du chat ({@code xpack.flagged.*}), dont la version courte va dans le toast. */
    IntegrityToast(String flaggedKey, Object[] args, String keyName) {
        this.layout = ToastLayout.alert(flaggedKey, args, keyName, ToastStyle.TR, ToastStyle.width(Minecraft.getInstance().font));
        this.icon = ToastStyle.stack(layout.icon);
    }

    @Override
    public int width() {
        return layout.width;
    }

    @Override
    public int height() {
        return layout.height;
    }

    @Override
    public Visibility render(GuiGraphics g, ToastComponent toasts, long timeSinceLastVisible) {
        return ToastStyle.draw(g, toasts.getMinecraft().font, layout, icon, timeSinceLastVisible, Compat.toastTime(toasts, layout.durationMs));
    }
}
