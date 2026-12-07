package net.xpack.companion.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mise en page des toasts XPack (refonte #32, référence #34), en Java pur : quels textes, sur quelle
 * ligne, gabarit normal ou compact, découpe des noms longs, pastilles, cadre, logo, durée. Les
 * portages ne font que dessiner le résultat ({@link Toast}) : des rectangles pleins, une icône
 * d'objet, des textes sans ombre, la barre du temps restant. Aucune classe de Minecraft ici ; la
 * largeur des textes est mesurée par le jeu ({@link TextWidth}, police Unicode comprise).
 *
 * <p>Gabarit (pixels de l'interface) : 160 × 32 (un emplacement de toast du jeu), icône 16 × 16 en
 * (8, 8), 5 pastilles 3 × 2 sous l'icône (y = 27), texte de x = 30 à 154 (124 px), barre du temps de
 * 1 px en y = 30. Normal : nom en y = 7, rareté et points en y = 18. Compact (nom sur 2 lignes) :
 * y = 3, 12 et 21. Logo « X » doré 7 × 7 en (150, 3), sauf sur les alertes : la 1re ligne du nom passe
 * alors à 118 px (la 2e ligne du gabarit compact, sous le logo, garde 124 px).
 */
public final class ToastLayout {

    /** Largeur d'un texte en pixels de l'interface, mesurée avec la police du jeu. */
    public interface TextWidth {
        int width(String text);
    }

    public static final int WIDTH = 160;
    public static final int HEIGHT = 32;
    public static final int ICON_X = 8;
    public static final int ICON_Y = 8;
    public static final int TEXT_X = 30;
    /** Ligne de texte pleine : x = 30 à 154. */
    public static final int LINE = 124;
    /** Écart entre le texte de gauche de la ligne de rareté et les points. */
    static final int GAP = 8;
    public static final int LOGO_X = 150;
    public static final int LOGO_Y = 3;
    /** Ligne du nom à côté du logo : 2 px d'air avant lui. */
    public static final int NAME_WITH_LOGO = LOGO_X - 2 - TEXT_X;
    static final int[] NORMAL_Y = {7, 18};
    static final int[] COMPACT_Y = {3, 12, 21};

    public static final int WHITE = 0xFFFFFF;
    public static final int GREY = 0xA3B1C2;
    public static final int GOLD = 0xFFD166;
    public static final int BRONZE = 0xD08A4A;
    public static final int SILVER = 0xD0D6DE;
    public static final int MEDAL_GOLD = 0xFFD45A;
    public static final int ORANGE = 0xFFB347;
    static final int BORDER = 0xFF3D4B60;
    static final int FILL = 0xF0141A23;
    /** Fond chaud des légendaires et du 100 %. */
    static final int FILL_WARM = 0xF0261C10;
    static final int BAR_BACK = 0xFF0B0F15;
    static final int PIP_OFF = 0xFF2A3544;
    /** Liseré intérieur atténué : épique (violet) et palier de 75 % (or). */
    static final int EPIC_INNER = 0x80B47CFF;
    static final int MEDAL_INNER = 0x80FFD45A;

    /** Durée selon le rang de la rareté (commun … légendaire) ; un récapitulatif prend celle du plus rare. */
    static final long[] DURATION_MS = {5_000, 5_000, 6_000, 7_000, 7_000};
    static final long MILESTONE_MS = 8_000;
    /** Alerte d'intégrité : 20 s, la touche du support reste active pendant ce temps. */
    public static final long ALERT_MS = 20_000;
    private static final long TICKS_PER_HOUR = 72_000;

    /** Logo XPack : X doré, variante C (#34), dessiné pixel par pixel. H clair, M moyen, S ombre. */
    static final String[] LOGO = {
        "HH...MM",
        "HHM.MMS",
        ".HMMMS.",
        "..MMS..",
        ".MMSMS.",
        "MMS.MSS",
        "MS...SS",
    };
    static final int LOGO_H = 0xFFFFE27A;
    static final int LOGO_M = 0xFFE0A21B;
    static final int LOGO_S = 0xFF9A6410;

    private static final String SEP = " · ";
    private static final String ELLIPSIS = "…";

    private ToastLayout() {}

    /** Rectangle plein, coins (x0, y0) inclus et (x1, y1) exclus, couleur ARGB. */
    public static final class Rect {
        public final int x0;
        public final int y0;
        public final int x1;
        public final int y1;
        public final int argb;

        Rect(int x0, int y0, int x1, int y1, int argb) {
            this.x0 = x0;
            this.y0 = y0;
            this.x1 = x1;
            this.y1 = y1;
            this.argb = argb;
        }

        @Override
        public String toString() {
            return "Rect[" + x0 + "," + y0 + " → " + x1 + "," + y1 + " #" + Integer.toHexString(argb) + "]";
        }
    }

    /** Texte sans ombre ; {@code page} : -1 sur toutes les moitiés, sinon 0 (1re) ou 1 (2e). */
    public static final class Text {
        public final String text;
        public final int x;
        public final int y;
        /** Couleur RVB (sans alpha). */
        public final int rgb;
        public final int page;

        Text(String text, int x, int y, int rgb, int page) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.rgb = rgb;
            this.page = page;
        }

        @Override
        public String toString() {
            return text + "@" + x + "," + y + (page < 0 ? "" : " p" + page);
        }
    }

    /** Un toast mis en page, prêt à dessiner. */
    public static final class Toast {
        public final int width = WIDTH;
        public final int height = HEIGHT;
        /** Durée d'affichage avant l'option d'accessibilité du jeu (1.21). */
        public final long durationMs;
        /** Fond, cadre, pastilles et logo, à dessiner dans l'ordre avant l'icône et les textes. */
        public final List<Rect> background;
        /** Objet de l'icône (« minecraft:diamond »), dessiné en ({@link #ICON_X}, {@link #ICON_Y}). */
        public final String icon;
        /** Nombre dessiné sur l'icône comme celui d'une pile d'objets (récapitulatif), ou null. */
        public final String badge;
        public final List<Text> texts;
        /** Couleur RVB de la barre du temps restant. */
        public final int barRgb;
        /** 1, ou 2 quand une seconde moitié porte ce qui ne tient pas (détails, modpack, support). */
        public final int pages;
        /** Tranches de temps égales, les moitiés alternent de l'une à l'autre. */
        final int slots;
        /** Nom sur deux lignes (y = 3, 12, 21). */
        public final boolean compact;
        public final boolean logo;

        Toast(long durationMs, List<Rect> background, String icon, String badge, List<Text> texts, int barRgb, int pages, int slots, boolean compact, boolean logo) {
            this.durationMs = durationMs;
            this.background = Collections.unmodifiableList(background);
            this.icon = icon;
            this.badge = badge;
            this.texts = Collections.unmodifiableList(texts);
            this.barRgb = barRgb;
            this.pages = pages;
            this.slots = slots;
            this.compact = compact;
            this.logo = logo;
        }

        /** Moitié affichée après {@code elapsedMs} sur {@code shownMs} (durée réelle, option du jeu comprise). */
        public int page(double elapsedMs, double shownMs) {
            if (pages < 2 || shownMs <= 0) return 0;
            int slot = (int) Math.floor(Math.max(0, elapsedMs) * slots / shownMs);
            return Math.min(slot, slots - 1) % pages;
        }

        /** Textes de la moitié {@code page}. */
        public List<Text> texts(int page) {
            List<Text> out = new ArrayList<>();
            for (Text t : texts) if (t.page < 0 || t.page == page) out.add(t);
            return out;
        }

        /** Barre du temps restant ({@code left} de 1 à 0) : le fond, puis la partie colorée. */
        public List<Rect> bar(double left) {
            int filled = (int) Math.round((WIDTH - 2) * Math.max(0, Math.min(1, left)));
            List<Rect> out = new ArrayList<>();
            out.add(new Rect(1, HEIGHT - 2, WIDTH - 1, HEIGHT - 1, BAR_BACK));
            if (filled > 0) out.add(new Rect(1, HEIGHT - 2, 1 + filled, HEIGHT - 1, 0xFF000000 | barRgb));
            return out;
        }

        /** Tout le texte de la moitié, pour les journaux et les tests. */
        public String describe(int page) {
            StringBuilder sb = new StringBuilder();
            for (Text t : texts(page)) sb.append(sb.length() == 0 ? "" : " | ").append(t.text);
            return sb.toString();
        }
    }

    // ------------------------------------------------------------------ succès

    /** Durée d'un succès seul selon sa rareté. */
    public static long duration(String rarity) {
        return DURATION_MS[Ui.Unlock.rank(rarity)];
    }

    /** Ligne du nom : « Onglet Minecraft » pour un progrès racine, sinon le nom. */
    static String title(Ui.Unlock u, Ui.Unlock.Tr tr) {
        return u.tab != null ? tr.tr("xpack.toast.root", u.tab) : u.name;
    }

    /** Icône : celle du progrès ; à défaut un livre pour une quête, la fiole d'expérience pour un succès. */
    static String icon(Ui.Unlock u) {
        return u.item != null && !u.item.isEmpty() && !"minecraft:air".equals(u.item) ? u.item : u.quest ? "minecraft:book" : "minecraft:experience_bottle";
    }

    /**
     * Toast d'un succès, ou récapitulatif de plusieurs succès arrivés ensemble (icône, cadre et nom du
     * plus rare, « et N autres », total des points).
     */
    public static Toast unlock(List<Ui.Unlock> unlocks, Ui.Unlock.Tr tr, TextWidth w) {
        Ui.Unlock best = Ui.Unlock.rarest(unlocks);
        boolean many = unlocks.size() > 1;
        int rank = Ui.Unlock.rank(best.rarity);
        int rgb = Ui.Unlock.color(best.rarity);

        // Ligne de rareté : mot court (ou « Quête terminée », ou « et N autres »), suffixes gris, points à droite.
        int total = Ui.Unlock.totalPoints(unlocks);
        String pts = total > 0 ? tr.tr("xpack.toast.pts", total) : null;
        int budget = LINE - (pts == null ? 0 : w.width(pts) + GAP);
        String first;
        int firstRgb;
        List<String[]> suffixes = new ArrayList<>(); // {court, long}
        if (many) {
            int others = unlocks.size() - 1;
            first = others == 1 ? tr.tr("xpack.toast.othersOne") : tr.tr("xpack.toast.others", others);
            firstRgb = GREY;
        } else {
            first = best.quest ? tr.tr("xpack.toast.quest") : tr.tr("xpack.rarity." + best.rarity);
            firstRgb = rgb;
            if (best.secret) {
                String s = tr.tr("xpack.toast.secret");
                suffixes.add(new String[] {s, s});
            }
            // « Normal » est le cas courant : seule une autre difficulté mérite la place. Le bonus (×1,5)
            // n'est pas affiché : le mod ne lit pas le coefficient, les points l'incluent déjà (#32).
            if (best.difficulty != null && !"normal".equals(best.difficulty)) {
                String d = tr.tr("xpack.difficulty." + best.difficulty);
                suffixes.add(new String[] {d, d});
            }
            // Part des joueurs à partir de « rare » seulement : en dessous, trompeuse quand il y a peu de joueurs.
            long p = best.shownPercent();
            if (rank >= 2 && p >= 0) {
                String n = p == 0 ? "< 1" : String.valueOf(p);
                suffixes.add(new String[] {tr.tr("xpack.toast.pct", n), tr.tr("xpack.toast.players", n)});
            }
        }
        first = fit(first, budget, w);
        String left = first;
        int kept = 0;
        for (String[] s : suffixes) {
            String cand = left + SEP + s[0];
            if (w.width(cand) > budget) break;
            left = cand;
            kept++;
        }
        List<String[]> extras = suffixes.subList(kept, suffixes.size());

        // Nom : une ligne s'il tient, sinon deux lignes (gabarit compact), la 2e coupée par « … » au besoin.
        String name = title(best, tr);
        List<Text> texts = new ArrayList<>();
        boolean compact = w.width(name) > NAME_WITH_LOGO;
        int y2;
        if (!compact) {
            texts.add(new Text(name, TEXT_X, NORMAL_Y[0], WHITE, -1));
            y2 = NORMAL_Y[1];
        } else {
            List<String> rows = wrap(name, NAME_WITH_LOGO, LINE, 2, w); // 2e ligne sous le logo : toute la largeur (124 px)
            for (int i = 0; i < rows.size(); i++) texts.add(new Text(rows.get(i), TEXT_X, COMPACT_Y[i], WHITE, -1));
            y2 = COMPACT_Y[2];
        }
        int page = extras.isEmpty() ? -1 : 0;
        texts.add(new Text(first, TEXT_X, y2, firstRgb, page));
        int x = TEXT_X + w.width(first);
        for (int i = 0; i < kept; i++) {
            String s = SEP + suffixes.get(i)[0];
            texts.add(new Text(s, x, y2, GREY, page));
            x += w.width(s);
        }
        if (pts != null) texts.add(new Text(pts, TEXT_X + LINE - w.width(pts), y2, GOLD, page));
        if (!extras.isEmpty()) texts.add(new Text(details(extras, w), TEXT_X, y2, GREY, 1));

        List<Rect> bg = new ArrayList<>();
        frame(bg, rank < 2 ? 0 : rank == 2 ? 1 : 2, rgb, rank == 4 ? 0xFF000000 | rgb : EPIC_INNER, rank == 4, compact);
        pips(bg, rank + 1, 5, rgb);
        logo(bg);
        return new Toast(DURATION_MS[rank], bg, icon(best), many ? String.valueOf(unlocks.size()) : null, texts, rgb, extras.isEmpty() ? 1 : 2, 2, compact, true);
    }

    /**
     * 2e moitié : les détails qui n'ont pas tenu. Le plus de détails possible, en toutes lettres si ça
     * tient, sinon en court ; à défaut le premier, coupé.
     */
    static String details(List<String[]> extras, TextWidth w) {
        for (int k = extras.size(); k >= 1; k--) {
            for (int form = 1; form >= 0; form--) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < k; i++) sb.append(i == 0 ? "" : SEP).append(extras.get(i)[form]);
                if (w.width(sb.toString()) <= LINE) return sb.toString();
            }
        }
        return fit(extras.get(0)[0], LINE, w);
    }

    // ------------------------------------------------------------------ paliers, 100 %, alerte

    /** Palier 25/50/75 % : bronze, argent, or ; pastilles = paliers franchis sur 4 ; nom du modpack en 2e moitié. */
    public static Toast milestone(int tier, int achievements, int total, String modpackName, Ui.Unlock.Tr tr, TextWidth w) {
        int rgb = tier >= 75 ? MEDAL_GOLD : tier >= 50 ? SILVER : BRONZE;
        String icon = tier >= 75 ? "minecraft:gold_ingot" : tier >= 50 ? "minecraft:iron_ingot" : "minecraft:brick";
        List<Rect> bg = new ArrayList<>();
        frame(bg, tier >= 75 ? 2 : 1, rgb, MEDAL_INNER, false, false);
        pips(bg, Math.max(0, Math.min(4, tier / 25)), 4, rgb);
        logo(bg);
        return twoLines(bg, icon, tr.tr("xpack.toast.milestone", tier), rgb, tr.tr("xpack.toast.milestoneDetail", achievements, total), modpackName, MILESTONE_MS, rgb, true, w);
    }

    /** Modpack terminé à 100 % : style légendaire (cadre doré double, fond chaud, 5 pastilles), étoile du Nether. */
    public static Toast completed(int achievements, long playtimeTicks, String modpackName, Ui.Unlock.Tr tr, TextWidth w) {
        long hours = Math.max(1, Math.round(playtimeTicks / (double) TICKS_PER_HOUR));
        List<Rect> bg = new ArrayList<>();
        frame(bg, 2, MEDAL_GOLD, 0xFF000000 | MEDAL_GOLD, true, false);
        pips(bg, 5, 5, MEDAL_GOLD);
        logo(bg);
        return twoLines(bg, "minecraft:nether_star", tr.tr("xpack.toast.completed"), MEDAL_GOLD, tr.tr("xpack.toast.completedDetail", achievements, hours), modpackName, MILESTONE_MS,
                MEDAL_GOLD, true, w);
    }

    /**
     * Alerte d'intégrité (monde non comptabilisé) : barrière, cadre orange simple, ni pastilles ni logo.
     * 1re moitié : la raison courte ({@code xpack.alert.short.*}, sinon la phrase du chat coupée) ;
     * 2e moitié : la touche du support. Les moitiés alternent toutes les 5 s pendant 20 s.
     */
    public static Toast alert(String flaggedKey, Object[] args, String keyName, Ui.Unlock.Tr tr, TextWidth w) {
        String shortKey = flaggedKey.startsWith("xpack.flagged.") ? "xpack.alert.short." + flaggedKey.substring("xpack.flagged.".length()) : flaggedKey;
        String reason = tr.tr(shortKey, args);
        if (reason == null || reason.equals(shortKey)) reason = tr.tr(flaggedKey, args);
        List<Rect> bg = new ArrayList<>();
        frame(bg, 1, ORANGE, 0, false, false);
        List<Text> texts = new ArrayList<>();
        texts.add(new Text(fit(tr.tr("xpack.alert.title"), LINE, w), TEXT_X, NORMAL_Y[0], ORANGE, -1));
        texts.add(new Text(fit(reason, LINE, w), TEXT_X, NORMAL_Y[1], WHITE, 0));
        texts.add(new Text(fit(keyName == null || keyName.isEmpty() ? tr.tr("xpack.alert.supportNoKey") : tr.tr("xpack.alert.support", keyName), LINE, w), TEXT_X, NORMAL_Y[1], GREY, 1));
        return new Toast(ALERT_MS, bg, "minecraft:barrier", null, texts, ORANGE, 2, 4, false, false);
    }

    private static Toast twoLines(List<Rect> bg, String icon, String line1, int rgb1, String line2, String modpackName, long ms, int barRgb, boolean logo, TextWidth w) {
        boolean second = modpackName != null && !modpackName.trim().isEmpty();
        List<Text> texts = new ArrayList<>();
        texts.add(new Text(fit(line1, logo ? NAME_WITH_LOGO : LINE, w), TEXT_X, NORMAL_Y[0], rgb1, -1));
        texts.add(new Text(fit(line2, LINE, w), TEXT_X, NORMAL_Y[1], GREY, second ? 0 : -1));
        if (second) texts.add(new Text(fit(modpackName.trim(), LINE, w), TEXT_X, NORMAL_Y[1], WHITE, 1));
        return new Toast(ms, bg, icon, null, texts, barRgb, second ? 2 : 1, 2, false, logo);
    }

    // ------------------------------------------------------------------ dessin commun

    /**
     * Cadre : {@code style} 0 = bord gris, 1 = bord de la couleur, 2 = double (liseré intérieur
     * {@code inner}). {@code broken} : liseré du haut et du bas interrompu au-dessus du texte (gabarit
     * compact), pour que les accents et jambages ne le touchent pas.
     */
    static void frame(List<Rect> out, int style, int rgb, int inner, boolean warm, boolean broken) {
        out.add(new Rect(0, 0, WIDTH, HEIGHT, style == 0 ? BORDER : 0xFF000000 | rgb));
        out.add(new Rect(1, 1, WIDTH - 1, HEIGHT - 1, warm ? FILL_WARM : FILL));
        if (style < 2) return;
        for (int y : new int[] {2, HEIGHT - 3}) {
            if (broken) {
                out.add(new Rect(2, y, 28, y + 1, inner));
                out.add(new Rect(WIDTH - 5, y, WIDTH - 2, y + 1, inner));
            } else {
                out.add(new Rect(2, y, WIDTH - 2, y + 1, inner));
            }
        }
        out.add(new Rect(2, 3, 3, HEIGHT - 3, inner));
        out.add(new Rect(WIDTH - 3, 3, WIDTH - 2, HEIGHT - 3, inner));
    }

    /** {@code max} pastilles 3 × 2 sous l'icône, les {@code filled} premières de la couleur. */
    static void pips(List<Rect> out, int filled, int max, int rgb) {
        for (int i = 0; i < max; i++) out.add(new Rect(7 + 4 * i, 27, 10 + 4 * i, 29, i < filled ? 0xFF000000 | rgb : PIP_OFF));
    }

    /** Logo X doré, un rectangle par pixel. */
    static void logo(List<Rect> out) {
        for (int j = 0; j < LOGO.length; j++) {
            for (int i = 0; i < LOGO[j].length(); i++) {
                char c = LOGO[j].charAt(i);
                if (c == '.') continue;
                int argb = c == 'H' ? LOGO_H : c == 'M' ? LOGO_M : LOGO_S;
                out.add(new Rect(LOGO_X + i, LOGO_Y + j, LOGO_X + i + 1, LOGO_Y + j + 1, argb));
            }
        }
    }

    // ------------------------------------------------------------------ texte

    /** Le texte s'il tient dans {@code width}, sinon coupé et terminé par « … ». */
    public static String fit(String text, int width, TextWidth w) {
        if (w.width(text) <= width) return text;
        int end = text.length();
        while (end > 0) {
            if (Character.isLowSurrogate(text.charAt(end - 1)) && end > 1) end--;
            end--;
            String cut = trimEnd(text.substring(0, end));
            if (w.width(cut + ELLIPSIS) <= width) return cut + ELLIPSIS;
        }
        return ELLIPSIS;
    }

    /**
     * Découpe en lignes de {@code width} au plus, mots entiers (un mot trop long seul est coupé à la
     * lettre). Au-delà de {@code maxRows}, la dernière ligne reçoit tout le reste, coupé par « … ».
     */
    public static List<String> wrap(String text, int width, int maxRows, TextWidth w) {
        return wrap(text, width, width, maxRows, w);
    }

    /** Comme {@link #wrap(String, int, int, TextWidth)}, la 1re ligne en {@code firstWidth} au plus (place du logo), les autres en {@code width}. */
    public static List<String> wrap(String text, int firstWidth, int restWidth, int maxRows, TextWidth w) {
        List<String> rows = new ArrayList<>();
        int n = text.length();
        int i = 0;
        while (rows.size() < maxRows) {
            int width = rows.isEmpty() ? firstWidth : restWidth;
            while (i < n && text.charAt(i) == ' ') i++;
            if (i >= n) break;
            if (rows.size() == maxRows - 1) {
                rows.add(fit(trimEnd(text.substring(i)), width, w));
                break;
            }
            // Le plus de mots entiers possible.
            int end = -1;
            int from = i;
            while (true) {
                int space = text.indexOf(' ', from);
                int e = space < 0 ? n : space;
                if (e > i && w.width(text.substring(i, e)) <= width) end = e;
                else if (e > i) break;
                if (space < 0) break;
                from = space + 1;
            }
            if (end < 0) {
                // Un seul mot plus large que la ligne : coupé à la lettre.
                end = i + 1;
                if (Character.isHighSurrogate(text.charAt(i)) && end < n) end++;
                while (end < n && text.charAt(end) != ' ') {
                    int next = end + (Character.isHighSurrogate(text.charAt(end)) && end + 1 < n ? 2 : 1);
                    if (w.width(text.substring(i, next)) > width) break;
                    end = next;
                }
            }
            rows.add(trimEnd(text.substring(i, end)));
            i = end;
        }
        return rows;
    }

    private static String trimEnd(String s) {
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == ' ') end--;
        return s.substring(0, end);
    }
}
