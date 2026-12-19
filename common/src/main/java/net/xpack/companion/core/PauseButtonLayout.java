package net.xpack.companion.core;

/**
 * Place du bloc XPack du menu pause (#78) : le bouton ⚙, le bouton Équipe (multijoueur) et le badge d'état forment un
 * seul bloc, déplaçable par le joueur. Pur Java : le calcul est partagé par toutes les versions du mod et testé ici,
 * le dessin et la souris restent dans chaque client.
 *
 * <p>La position est rangée par rapport au coin le plus proche de l'écran (coin + deux décalages en pixels
 * d'interface) : elle reste juste quand la fenêtre ou l'échelle de l'interface change, et le bloc est toujours ramené
 * dans l'écran. Une valeur absente, inconnue ou hors limites dans le fichier de configuration donne la place d'origine
 * (haut gauche, à 4 pixels des bords).
 */
public final class PauseButtonLayout {
    /** Coin de l'écran auquel le bloc est accroché. */
    public enum Corner {
        TOP_LEFT("top_left", false, false),
        TOP_RIGHT("top_right", true, false),
        BOTTOM_LEFT("bottom_left", false, true),
        BOTTOM_RIGHT("bottom_right", true, true);

        public final String id;
        private final boolean right;
        private final boolean bottom;

        Corner(String id, boolean right, boolean bottom) {
            this.id = id;
            this.right = right;
            this.bottom = bottom;
        }

        public boolean right() {
            return right;
        }

        public boolean bottom() {
            return bottom;
        }

        /** Le coin d'identifiant donné, ou null s'il est vide ou inconnu. */
        public static Corner parse(String id) {
            for (Corner c : values()) if (c.id.equals(id)) return c;
            return null;
        }
    }

    /** Taille du bouton ⚙ (carré) et hauteur du bloc. */
    public static final int BUTTON = 20;
    /** Largeur du bouton Équipe. */
    public static final int TEAM_WIDTH = 70;
    /** Espace entre deux éléments du bloc. */
    public static final int GAP = 4;
    /** Marge d'origine : (4, 4) depuis le coin haut gauche, la place du bouton avant #78. */
    public static final int DEFAULT_MARGIN = 4;
    /** Décalage maximal accepté dans le fichier de configuration (au-delà : valeur forgée, place d'origine). */
    public static final int MAX_OFFSET = 2000;
    /** Le texte du badge est centré sur la hauteur du bouton : 6 pixels sous le haut du bloc (police de 8). */
    public static final int BADGE_TEXT_DY = 6;

    private PauseButtonLayout() {}

    /** Coin et décalages depuis les bords de ce coin, tels qu'enregistrés. */
    public static final class Position {
        public final Corner corner;
        public final int dx;
        public final int dy;

        public Position(Corner corner, int dx, int dy) {
            this.corner = corner;
            this.dx = dx;
            this.dy = dy;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Position && ((Position) o).corner == corner && ((Position) o).dx == dx && ((Position) o).dy == dy;
        }

        @Override
        public int hashCode() {
            return corner.hashCode() * 31 * 31 + dx * 31 + dy;
        }

        @Override
        public String toString() {
            return corner.id + " " + dx + "," + dy;
        }
    }

    /** Un élément du bloc : coin haut gauche en pixels d'interface, largeur. */
    public static final class Item {
        public final int x;
        public final int y;
        public final int width;

        Item(int x, int y, int width) {
            this.x = x;
            this.y = y;
            this.width = width;
        }
    }

    /** Éléments du bloc posés sur l'écran. {@code team} et {@code badge} sont null quand ils ne sont pas affichés. */
    public static final class Layout {
        public final int x;
        public final int y;
        public final int width;
        public final int height = BUTTON;
        public final Item gear;
        public final Item team;
        public final Item badge;

        Layout(int x, int y, int width, Item gear, Item team, Item badge) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.gear = gear;
            this.team = team;
            this.badge = badge;
        }

        public boolean contains(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }

    /** La place d'origine : haut gauche, à 4 pixels. */
    public static Position defaultPosition() {
        return new Position(Corner.TOP_LEFT, DEFAULT_MARGIN, DEFAULT_MARGIN);
    }

    /** Position prête pour un coin : à 4 pixels des bords. Sert aux quatre positions toutes prêtes. */
    public static Position preset(Corner corner) {
        return new Position(corner, DEFAULT_MARGIN, DEFAULT_MARGIN);
    }

    /** Position de la configuration ; tout ce qui est absent, inconnu ou hors limites ramène la place d'origine. */
    public static Position position(Config c) {
        Corner corner = Corner.parse(c.pauseButtonCorner);
        if (corner == null || c.pauseButtonDx < 0 || c.pauseButtonDx > MAX_OFFSET || c.pauseButtonDy < 0 || c.pauseButtonDy > MAX_OFFSET) return defaultPosition();
        return new Position(corner, c.pauseButtonDx, c.pauseButtonDy);
    }

    public static void set(Config c, Position p) {
        c.pauseButtonCorner = p.corner.id;
        c.pauseButtonDx = p.dx;
        c.pauseButtonDy = p.dy;
    }

    /** Remet la place d'origine (« Réinitialiser »). */
    public static void reset(Config c) {
        set(c, defaultPosition());
    }

    /** Largeur du bloc : ⚙, plus le bouton Équipe et le badge (largeur du texte, 0 : pas de badge) quand ils sont là. */
    public static int blockWidth(boolean team, int badgeWidth) {
        return BUTTON + (team ? GAP + TEAM_WIDTH : 0) + (badgeWidth > 0 ? GAP + badgeWidth : 0);
    }

    /**
     * Pose le bloc sur l'écran. Le bloc est ramené dans l'écran, même si la position enregistrée le sortirait (fenêtre
     * plus petite, interface plus grande). À gauche l'ordre est ⚙, Équipe, badge ; à droite il est inversé (badge,
     * Équipe, ⚙) pour que le badge, dont la largeur change avec son texte, ne soit jamais coupé.
     */
    public static Layout layout(Position p, int screenW, int screenH, boolean team, int badgeWidth) {
        int w = blockWidth(team, badgeWidth);
        int x = p.corner.right() ? screenW - w - p.dx : p.dx;
        int y = p.corner.bottom() ? screenH - BUTTON - p.dy : p.dy;
        x = Math.max(0, Math.min(x, Math.max(0, screenW - w)));
        y = Math.max(0, Math.min(y, Math.max(0, screenH - BUTTON)));
        Item gear;
        Item teamItem = null;
        Item badgeItem = null;
        if (p.corner.right()) {
            int cx = x;
            if (badgeWidth > 0) {
                badgeItem = new Item(cx, y + BADGE_TEXT_DY, badgeWidth);
                cx += badgeWidth + GAP;
            }
            if (team) {
                teamItem = new Item(cx, y, TEAM_WIDTH);
                cx += TEAM_WIDTH + GAP;
            }
            gear = new Item(cx, y, BUTTON);
        } else {
            gear = new Item(x, y, BUTTON);
            int cx = x + BUTTON + GAP;
            if (team) {
                teamItem = new Item(cx, y, TEAM_WIDTH);
                cx += TEAM_WIDTH + GAP;
            }
            if (badgeWidth > 0) badgeItem = new Item(cx, y + BADGE_TEXT_DY, badgeWidth);
        }
        return new Layout(x, y, w, gear, teamItem, badgeItem);
    }

    /**
     * Position à ranger pour un bloc dont le coin haut gauche est ici (après un glissement) : le coin le plus proche
     * est celui de la moitié de l'écran où tombe le centre du bloc. Les décalages sont les distances du bloc à ce
     * coin, ramenées dans l'écran.
     */
    public static Position nearest(int x, int y, int blockW, int screenW, int screenH) {
        int cx = x + blockW / 2;
        int cy = y + BUTTON / 2;
        boolean right = cx * 2 >= screenW;
        boolean bottom = cy * 2 >= screenH;
        Corner corner = bottom ? (right ? Corner.BOTTOM_RIGHT : Corner.BOTTOM_LEFT) : (right ? Corner.TOP_RIGHT : Corner.TOP_LEFT);
        int dx = right ? screenW - (x + blockW) : x;
        int dy = bottom ? screenH - (y + BUTTON) : y;
        return new Position(corner, Math.max(0, Math.min(dx, Math.max(0, screenW - blockW))), Math.max(0, Math.min(dy, Math.max(0, screenH - BUTTON))));
    }

    /** Coin haut gauche du bloc quand la souris, saisie à {@code (grabX, grabY)} dans le bloc, est en {@code (mouseX, mouseY)}, borné à l'écran. */
    public static int[] dragTo(double mouseX, double mouseY, int grabX, int grabY, int blockW, int screenW, int screenH) {
        int x = (int) Math.round(mouseX) - grabX;
        int y = (int) Math.round(mouseY) - grabY;
        return new int[] {Math.max(0, Math.min(x, Math.max(0, screenW - blockW))), Math.max(0, Math.min(y, Math.max(0, screenH - BUTTON)))};
    }
}
