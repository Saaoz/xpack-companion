package net.xpack.companion.legacy;

import java.util.Locale;
import net.minecraft.client.gui.FontRenderer;
import net.xpack.companion.core.Config;
import net.xpack.companion.core.PauseButtonLayout;
import net.xpack.companion.core.XPackCore;

/**
 * Bloc XPack du menu pause en 1.12.2 et 1.7.10 (#78) : le bouton ⚙ et le badge d'état, posés d'après le réglage du
 * joueur ({@link PauseButtonLayout}, le même calcul que les autres versions). Ces versions n'ont pas de bouton Équipe.
 * Les deux ports y prennent la place du bouton à l'ouverture du menu et celle du badge à chaque image.
 */
public final class PauseBlock {
    private static PauseButtonLayout.Layout last;
    private static boolean lastRight;

    private PauseBlock() {}

    /** Le bloc posé pour un écran de cette taille ; il devient celui que dessine {@link #drawBadge}. */
    public static PauseButtonLayout.Layout place(int screenW, int screenH) {
        PauseButtonLayout.Position position = PauseButtonLayout.position(config());
        PauseButtonLayout.Layout l = layout(position, screenW, screenH, false);
        last = l;
        lastRight = position.corner.right();
        return l;
    }

    /** Le bloc pour une position donnée (écran de réglage), avec ou sans bouton Équipe. */
    static PauseButtonLayout.Layout layout(PauseButtonLayout.Position position, int screenW, int screenH, boolean team) {
        return PauseButtonLayout.layout(position, screenW, screenH, team, badgeWidth());
    }

    private static Config config() {
        XPackCore core = Platform.core();
        return core == null ? new Config() : core.config();
    }

    private static int dotColor(XPackCore.Status status) {
        switch (status) {
            case COUNTED:
                return 0x55FF55;
            case OFFLINE:
            case UNLINKED:
                return 0xFFD24A;
            case NOT_COUNTED:
            case STARTED_LATE:
            case TRACKING_STOPPED:
                return 0xFF5555;
            default:
                return 0x888888;
        }
    }

    private static String text(XPackCore.Status status) {
        return Fmt.WHITE + "XPack · " + Fmt.GRAY + Lang.tr("xpack.badge." + status.name().toLowerCase(Locale.ROOT));
    }

    private static final String DOT = "● ";

    private static int width(FontRenderer font, XPackCore.Status status) {
        return font.getStringWidth(DOT) + font.getStringWidth(text(status));
    }

    /**
     * Largeur réservée au badge, 0 quand il n'est pas affiché : celle du plus long de ses textes (le texte change
     * pendant que le menu est ouvert, et le bloc ne doit pas bouger avec lui : à droite, la place du ⚙ en dépend).
     */
    static int badgeWidth() {
        XPackCore core = Platform.core();
        if (core == null || !core.config().badge) return 0;
        int max = 0;
        for (XPackCore.Status status : XPackCore.Status.values()) max = Math.max(max, width(Platform.font(), status));
        return max;
    }

    /** Dessine le badge dans sa place du dernier bloc posé (menu pause) ; rien quand il est coupé dans les réglages. */
    public static void drawBadge(int screenW, int screenH) {
        XPackCore core = Platform.core();
        if (core == null || !core.config().badge) return;
        PauseButtonLayout.Layout l = last != null ? last : place(screenW, screenH);
        if (l.badge == null) return;
        draw(l.badge, lastRight, core.status());
    }

    /** Dessine le badge à sa place ; à droite du bloc, le texte est aligné contre le bouton (à droite de sa place). */
    static void draw(PauseButtonLayout.Item at, boolean right, XPackCore.Status status) {
        FontRenderer font = Platform.font();
        int x = right ? at.x + at.width - width(font, status) : at.x;
        font.drawString(DOT, x, at.y, 0xFF000000 | dotColor(status));
        font.drawString(text(status), x + font.getStringWidth(DOT), at.y, 0xFFFFFF);
    }
}
