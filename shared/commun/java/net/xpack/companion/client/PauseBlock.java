package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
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
    private static AbstractWidget gearButton;
    private static AbstractWidget teamButton;

    private PauseBlock() {}

    /** Le bloc posé pour un écran de cette taille, d'après le réglage du joueur ; il devient celui que dessine le badge. */
    public static PauseButtonLayout.Layout place(Minecraft mc, int screenW, int screenH, boolean team) {
        XPackCore core = XPackClient.core();
        Config c = core == null ? new Config() : core.config();
        PauseButtonLayout.Position position = PauseButtonLayout.position(c);
        PauseButtonLayout.Layout l = PauseButtonLayout.layout(position, screenW, screenH, team, StatusBadge.width(mc));
        last = l;
        gearButton = null;
        teamButton = null;
        lastRight = position.corner.right();
        return l;
    }

    /** Le bouton ⚙ ajouté au menu pause, pour {@link #keepInPlace}. */
    public static void gear(AbstractWidget button) {
        gearButton = button;
    }

    /** Le bouton Équipe ajouté au menu pause, pour {@link #keepInPlace}. */
    public static void team(AbstractWidget button) {
        teamButton = button;
    }

    /**
     * Remet les boutons à la place choisie par le joueur. D'autres mods décalent tous les boutons du menu pause après nous
     * (Mod Menu, 12 pixels vers le haut ou le bas pour insérer « Mods ») : le ⚙ sortait de l'écran et se séparait du badge,
     * vu dans DarkRPG et Create Astral (Fabric 1.18.2). Appelé à chaque image, avant le dessin.
     */
    public static void keepInPlace() {
        PauseButtonLayout.Layout l = last;
        if (l == null) return;
        if (gearButton != null && !at(gearButton, l.gear)) Widgets.moveTo(gearButton, l.gear.x, l.gear.y);
        if (teamButton != null && l.team != null && !at(teamButton, l.team)) Widgets.moveTo(teamButton, l.team.x, l.team.y);
    }

    /** Écart entre le bouton ⚙ et sa place, pour le test en jeu : null s'il est bien placé. */
    static String misplaced() {
        if (last == null || gearButton == null) return "bouton absent";
        if (at(gearButton, last.gear)) return null;
        return "en " + Widgets.x(gearButton) + "," + Widgets.y(gearButton) + " au lieu de " + last.gear.x + "," + last.gear.y;
    }

    private static boolean at(AbstractWidget w, PauseButtonLayout.Item item) {
        return Widgets.x(w) == item.x && Widgets.y(w) == item.y;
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
