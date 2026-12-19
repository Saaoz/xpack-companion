package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.xpack.companion.core.Config;
import net.xpack.companion.core.PauseButtonLayout;
import net.xpack.companion.core.XPackCore;

/**
 * Place du bloc XPack du menu pause (#78) : ⚙, bouton Équipe et badge, posés d'après le réglage du joueur
 * ({@link PauseButtonLayout}, partagé par toutes les versions). {@code PauseScreenMixin} y prend la place des boutons à
 * l'ouverture du menu ; {@link StatusBadge} y prend celle du badge à chaque image.
 */
public final class PauseBlock {
    private static PauseButtonLayout.Layout last;
    private static boolean lastRight;

    private PauseBlock() {}

    /** Le bloc posé pour un écran de cette taille, d'après le réglage du joueur ; il devient celui que dessine le badge. */
    public static PauseButtonLayout.Layout place(Minecraft mc, int screenW, int screenH, boolean team) {
        XPackCore core = XPackClient.core();
        Config c = core == null ? new Config() : core.config();
        PauseButtonLayout.Position position = PauseButtonLayout.position(c);
        PauseButtonLayout.Layout l = PauseButtonLayout.layout(position, screenW, screenH, team, StatusBadge.width(mc));
        last = l;
        lastRight = position.corner.right();
        return l;
    }

    /** Place du badge dans le dernier bloc posé, ou null si le badge n'y est pas. Sans bloc posé (mixin du bouton absent) : la place d'origine. */
    static PauseButtonLayout.Item badge(Minecraft mc, int screenW, int screenH) {
        PauseButtonLayout.Layout l = last != null ? last : place(mc, screenW, screenH, false);
        return l.badge;
    }

    /** Le bloc est contre le bord droit : le badge est à gauche du bouton. */
    static boolean rightSide() {
        return lastRight;
    }

    static boolean cornerIsRight(PauseButtonLayout.Position p) {
        return p.corner.right();
    }
}
