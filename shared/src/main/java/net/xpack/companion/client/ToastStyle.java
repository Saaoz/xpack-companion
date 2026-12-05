package net.xpack.companion.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.xpack.companion.core.ToastLayout;
import net.xpack.companion.core.Ui;

/**
 * Dessin des toasts XPack (#32, #34). Toute la mise en page (textes, lignes, gabarit, pastilles,
 * cadre, logo, durée) est décidée par {@link ToastLayout} dans {@code common} ; ici, on ne fait
 * que dessiner ses rectangles, son icône et ses textes, mesurés avec la police du jeu.
 */
final class ToastStyle {
    /** Traductions du mod pour {@link ToastLayout}. */
    static final Ui.Unlock.Tr TR = (key, args) -> Texts.tr(key, args).getString();

    private ToastStyle() {}

    /** Largeur d'un texte avec la police actuelle du jeu (police Unicode comprise). */
    static ToastLayout.TextWidth width(Font font) {
        return font::width;
    }

    /** Objet de l'icône ; la fiole d'expérience si l'objet est inconnu dans ce jeu. */
    static ItemStack stack(String id) {
        ItemStack stack = id == null ? null : Compat.stackOf(id);
        return stack == null || stack.isEmpty() ? new ItemStack(Items.EXPERIENCE_BOTTLE) : stack;
    }

    /**
     * Dessine le toast après {@code elapsed} ms sur {@code shown} (durée réelle, option du jeu
     * comprise) ; « caché » une fois le temps écoulé.
     */
    static Toast.Visibility draw(GuiGraphics g, Font font, ToastLayout.Toast layout, ItemStack icon, long elapsed, double shown) {
        for (ToastLayout.Rect r : layout.background) g.fill(r.x0, r.y0, r.x1, r.y1, r.argb);
        g.renderItem(icon, ToastLayout.ICON_X, ToastLayout.ICON_Y);
        // Nombre de succès du récapitulatif : comme le nombre d'objets d'une pile, par-dessus l'icône.
        if (layout.badge != null) g.renderItemDecorations(font, icon, ToastLayout.ICON_X, ToastLayout.ICON_Y, layout.badge);
        for (ToastLayout.Text t : layout.texts(layout.page(elapsed, shown))) g.drawString(font, t.text, t.x, t.y, t.rgb, false);
        for (ToastLayout.Rect r : layout.bar(1 - elapsed / shown)) g.fill(r.x0, r.y0, r.x1, r.y1, r.argb);
        return elapsed >= shown ? Toast.Visibility.HIDE : Toast.Visibility.SHOW;
    }
}
