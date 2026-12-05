package net.xpack.companion.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.world.item.ItemStack;
import net.xpack.companion.core.ToastLayout;
import net.xpack.companion.core.Ui;

/**
 * Toast « Succès XPack » (#39, refonte #32), distinct du toast vanilla d'advancement et affiché
 * après lui ({@link XPackToasts}). Plusieurs succès obtenus ensemble = un seul récapitulatif.
 * 160 × 32 (un emplacement de toast du jeu) ; mise en page : {@link ToastLayout#unlock}.
 */
final class XPackToast implements Toast {
    private final ToastLayout.Toast layout;
    private final ItemStack icon;

    private XPackToast(List<Ui.Unlock> unlocks) {
        this.layout = ToastLayout.unlock(unlocks, ToastStyle.TR, ToastStyle.width(Minecraft.getInstance().font));
        this.icon = ToastStyle.stack(layout.icon);
    }

    static XPackToast of(List<Ui.Unlock> unlocks) {
        return new XPackToast(unlocks);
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
