package net.xpack.companion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;

/** Base des toasts du mod, version 1.19.2 ({@code render(PoseStack, …)}). Voir le {@code XToast} de shared/src/main. */
abstract class XToast implements Toast {
    @Override
    public final Visibility render(PoseStack pose, ToastComponent toasts, long timeSinceLastVisible) {
        return render(new Gfx(pose), new ToastHost(toasts), timeSinceLastVisible);
    }

    abstract Visibility render(Gfx g, ToastHost host, long timeSinceLastVisible);
}
