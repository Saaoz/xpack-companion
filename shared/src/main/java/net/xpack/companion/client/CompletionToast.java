package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.world.item.ItemStack;
import net.xpack.companion.core.ToastLayout;

/**
 * Toast d'un palier du modpack (#60) : « Palier 25/50/75 % atteint » (bronze, argent, or) ou
 * « 100 % du modpack » (style légendaire). Même style que le toast d'un succès (#32) ; mise en
 * page : {@link ToastLayout#milestone} et {@link ToastLayout#completed}. Affiché après le toast
 * des succès du même lot ({@link XPackToasts}).
 */
final class CompletionToast implements Toast {
    private final int tier;
    private final ToastLayout.Toast layout;
    private final ItemStack icon;

    private CompletionToast(int tier, ToastLayout.Toast layout) {
        this.tier = tier;
        this.layout = layout;
        this.icon = ToastStyle.stack(layout.icon);
    }

    static CompletionToast completed(String modpackName, int achievements, long playtimeTicks) {
        return new CompletionToast(100, ToastLayout.completed(achievements, playtimeTicks, modpackName, ToastStyle.TR, ToastStyle.width(Minecraft.getInstance().font)));
    }

    static CompletionToast milestone(String modpackName, int tier, int achievements, int total) {
        return new CompletionToast(tier, ToastLayout.milestone(tier, achievements, total, modpackName, ToastStyle.TR, ToastStyle.width(Minecraft.getInstance().font)));
    }

    int tier() {
        return tier;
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
