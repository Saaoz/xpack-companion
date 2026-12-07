package net.xpack.companion.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Mise en page des toasts (#32, #34), mesurée avec une police qui imite celle du jeu. */
class ToastLayoutTest {

    /**
     * Avances de la police bitmap de Minecraft : 6 px par caractère, sauf les étroits (comme la
     * maquette de #32). Les lettres accentuées ont l'avance de leur lettre de base.
     */
    static final ToastLayout.TextWidth FONT = text -> {
        int w = 0;
        for (char c : text.toCharArray()) w += advance(c);
        return w;
    };

    static int advance(char c) {
        switch (c) {
            case 'i': case '!': case '.': case ',': case ':': case ';': case '|':
                return 2;
            case 'l': case '\'': case '`':
                return 3;
            case 't': case 'I': case ' ': case '·': case '[': case ']':
                return 4;
            case 'f': case 'k': case '<': case '>':
                return 5;
            case '…':
                return 8;
            default:
                return 6;
        }
    }

    static final Map<String, String> FR = new HashMap<>();
    static final Map<String, String> EN = new HashMap<>();

    static {
        String[][] fr = {
            {"xpack.rarity.commun", "Commun"}, {"xpack.rarity.peu_commun", "Peu commun"}, {"xpack.rarity.rare", "Rare"},
            {"xpack.rarity.epique", "Épique"}, {"xpack.rarity.legendaire", "Légendaire"},
            {"xpack.difficulty.hardcore", "Hardcore"}, {"xpack.difficulty.hard", "Difficile"},
            {"xpack.toast.root", "Onglet %s"}, {"xpack.toast.quest", "Quête terminée"}, {"xpack.toast.others", "et %s autres"},
            {"xpack.toast.othersOne", "et 1 autre"}, {"xpack.toast.pts", "+%s pts"}, {"xpack.toast.secret", "Secret"},
            {"xpack.toast.pct", "%s %%"}, {"xpack.toast.players", "%s %% des joueurs"},
            {"xpack.toast.milestone", "Palier %s %% atteint !"}, {"xpack.toast.milestoneDetail", "%s / %s succès"},
            {"xpack.toast.completed", "100 %% du modpack !"}, {"xpack.toast.completedDetail", "%s succès · %s h"},
            {"xpack.alert.title", "Monde non comptabilisé"}, {"xpack.alert.support", "Support : lien du chat"},
            {"xpack.alert.short.creative", "Mode créatif détecté"}, {"xpack.alert.short.blacklist", "Mod de triche : %s"},
            {"xpack.flagged.creative", "Mode créatif détecté : ce monde n'est plus comptabilisé sur XPack."},
            {"xpack.flagged.unknown", "Détection inconnue : ce monde n'est plus comptabilisé sur XPack."},
        };
        for (String[] kv : fr) FR.put(kv[0], kv[1]);
        String[][] en = {
            {"xpack.rarity.commun", "Common"}, {"xpack.rarity.rare", "Rare"}, {"xpack.rarity.epique", "Epic"}, {"xpack.rarity.legendaire", "Legendary"},
            {"xpack.toast.root", "%s tab"}, {"xpack.toast.quest", "Quest complete"}, {"xpack.toast.others", "and %s more"},
            {"xpack.toast.othersOne", "and 1 more"}, {"xpack.toast.pts", "+%s pts"}, {"xpack.toast.secret", "Secret"},
            {"xpack.toast.pct", "%s%%"}, {"xpack.toast.players", "%s%% of players"},
        };
        for (String[] kv : en) EN.put(kv[0], kv[1]);
    }

    /** Traduction comme le jeu : clé inconnue = la clé elle-même. */
    static Ui.Unlock.Tr tr(Map<String, String> lang) {
        return (key, args) -> lang.containsKey(key) ? String.format(java.util.Locale.ROOT, lang.get(key), args) : key;
    }

    static final Ui.Unlock.Tr TR_FR = tr(FR);
    static final Ui.Unlock.Tr TR_EN = tr(EN);

    static Ui.Unlock u(String name, String rarity, int points, double percent) {
        return new Ui.Unlock(name, points, rarity, "minecraft:diamond", percent, "normal");
    }

    static ToastLayout.Toast one(Ui.Unlock u, Ui.Unlock.Tr tr) {
        return ToastLayout.unlock(List.of(u), tr, FONT);
    }

    /** Aucun texte ne dépasse sa ligne, aucun ne touche le logo. */
    static void fits(ToastLayout.Toast t) {
        for (ToastLayout.Text x : t.texts) {
            int right = x.x + FONT.width(x.text);
            assertTrue(right <= ToastLayout.TEXT_X + ToastLayout.LINE, "déborde : " + x + " jusqu'à x = " + right);
            boolean besideLogo = t.logo && x.y < ToastLayout.LOGO_Y + 7 && x.y + 8 > ToastLayout.LOGO_Y;
            if (besideLogo) assertTrue(right <= ToastLayout.LOGO_X - 2, "touche le logo : " + x);
        }
    }

    // ------------------------------------------------------------------ succès

    @Test
    void communNomPuisRaretePointsADroiteSansPourcentage() {
        ToastLayout.Toast t = one(u("Âge de pierre", "commun", 5, 88), TR_FR);
        assertEquals("Âge de pierre | Commun | +5 pts", t.describe(0));
        assertFalse(t.compact);
        ToastLayout.Text name = t.texts.get(0);
        assertEquals(7, name.y);
        assertEquals(ToastLayout.WHITE, name.rgb);
        ToastLayout.Text pts = t.texts.get(t.texts.size() - 1);
        assertEquals(18, pts.y);
        assertEquals(ToastLayout.GOLD, pts.rgb);
        assertEquals(154, pts.x + FONT.width(pts.text), "points alignés à droite (x = 154)");
        assertEquals(1, t.pages);
        assertEquals(5_000, t.durationMs);
        fits(t);
    }

    @Test
    void pourcentageSeulementAPartirDeRare() {
        assertEquals("Acquérir du matériel | Peu commun | +10 pts", one(u("Acquérir du matériel", "peu_commun", 10, 31), TR_FR).describe(0));
        assertEquals("Chasseur de monstres | Rare |  · 12 % | +15 pts", one(u("Chasseur de monstres", "rare", 15, 12), TR_FR).describe(0));
        assertEquals("Diamonds! | Epic |  · 4% | +40 pts", one(u("Diamonds!", "epique", 40, 4), TR_EN).describe(0));
        assertEquals("Diamants ! | Épique |  · < 1 % | +40 pts", one(u("Diamants !", "epique", 40, 0.2), TR_FR).describe(0), "moins de 1 %");
        assertEquals("X | Rare | +15 pts", one(u("X", "rare", 15, -1), TR_FR).describe(0), "part inconnue (ancien serveur)");
    }

    @Test
    void dureeSelonLaRarete() {
        long[] expected = {5_000, 5_000, 6_000, 7_000, 7_000};
        String[] rarities = {"commun", "peu_commun", "rare", "epique", "legendaire"};
        for (int i = 0; i < 5; i++) {
            assertEquals(expected[i], one(u("A", rarities[i], 5, 50), TR_FR).durationMs, rarities[i]);
            assertEquals(expected[i], ToastLayout.duration(rarities[i]));
        }
    }

    @Test
    void pastillesEtCadreSelonLaRarete() {
        String[] rarities = {"commun", "peu_commun", "rare", "epique", "legendaire"};
        for (int rank = 0; rank < 5; rank++) {
            ToastLayout.Toast t = one(u("A", rarities[rank], 5, 50), TR_FR);
            int rgb = 0xFF000000 | Ui.Unlock.color(rarities[rank]);
            int filled = 0;
            int pips = 0;
            for (ToastLayout.Rect r : t.background) {
                if (r.y0 == 27 && r.y1 == 29 && r.x1 - r.x0 == 3) {
                    pips++;
                    if (r.argb == rgb) filled++;
                }
            }
            assertEquals(5, pips, rarities[rank]);
            assertEquals(rank + 1, filled, "pastilles remplies : " + rarities[rank]);
            ToastLayout.Rect border = t.background.get(0);
            assertEquals(rank >= 2 ? rgb : ToastLayout.BORDER, border.argb, "cadre coloré dès rare");
            boolean inner = t.background.stream().anyMatch(r -> r.x0 == 2 && r.y0 == 2);
            assertEquals(rank >= 3, inner, "cadre double pour épique et légendaire");
            assertEquals(rank == 4 ? ToastLayout.FILL_WARM : ToastLayout.FILL, t.background.get(1).argb, "fond chaud pour le légendaire");
            assertEquals(rgb & 0xFFFFFF, t.barRgb);
        }
    }

    @Test
    void logoXDoreEnHautADroite() {
        ToastLayout.Toast t = one(u("A", "commun", 5, 50), TR_FR);
        assertTrue(t.logo);
        List<ToastLayout.Rect> logo = new ArrayList<>();
        for (ToastLayout.Rect r : t.background) if (r.x0 >= ToastLayout.LOGO_X && r.y0 < 10 && r.x1 - r.x0 == 1) logo.add(r);
        assertEquals(33, logo.size(), "33 pixels dessinés dans la grille 7 × 7");
        int minX = 999, maxX = 0, minY = 999, maxY = 0;
        for (ToastLayout.Rect r : logo) {
            minX = Math.min(minX, r.x0);
            maxX = Math.max(maxX, r.x0);
            minY = Math.min(minY, r.y0);
            maxY = Math.max(maxY, r.y0);
        }
        assertEquals(150, minX);
        assertEquals(156, maxX, "3 px du bord droit");
        assertEquals(3, minY, "3 px du bord haut");
        assertEquals(9, maxY);
        assertTrue(logo.stream().anyMatch(r -> r.x0 == 150 && r.y0 == 3 && r.argb == 0xFFFFE27A), "H en haut à gauche");
        assertTrue(logo.stream().anyMatch(r -> r.x0 == 156 && r.y0 == 9 && r.argb == 0xFF9A6410), "S en bas à droite");
        assertEquals(118, ToastLayout.NAME_WITH_LOGO);
    }

    @Test
    void nomQuiTientSurUneLigneAvecLeLogo() {
        // 118 px tout juste : une ligne.
        String name = "abcdefghijklmnopqrs"; // 19 × 6 = 114 px, « i », « l » et « k » plus étroits
        ToastLayout.Toast t = one(u(name, "rare", 15, 12), TR_FR);
        assertFalse(t.compact);
        fits(t);
    }

    @Test
    void nomLongSurDeuxLignesCompactes() {
        ToastLayout.Toast t = one(u("Nous avons besoin d'aller plus profond", "rare", 15, 12), TR_FR);
        assertTrue(t.compact);
        assertEquals("Nous avons besoin | d'aller plus profond | Rare |  · 12 % | +15 pts", t.describe(0));
        assertEquals(3, t.texts.get(0).y);
        assertEquals(12, t.texts.get(1).y);
        assertEquals(21, t.texts.get(2).y);
        assertEquals(1, t.pages, "plus de bascule pour les noms : le nom reste entier tout le long");
        fits(t);
    }

    @Test
    void nomTropLongCoupeParDesPointsDeSuspensionSurLaDeuxiemeLigne() {
        ToastLayout.Toast t = one(u("Nous avons besoin d'aller toujours plus profond, bien au-delà du Nether, jusqu'au bout du monde", "epique", 40, 4), TR_FR);
        assertTrue(t.compact);
        assertTrue(t.texts.get(1).text.endsWith("…"), t.texts.get(1).text);
        assertEquals(12, t.texts.get(1).y);
        fits(t);
    }

    @Test
    void deuxiemeLigneDuNomSousLeLogoPrendTouteLaLargeur() {
        assertEquals(List.of("aaaa", "bbbb cccc"), ToastLayout.wrap("aaaa bbbb cccc", 30, 60, 2, FONT));
        ToastLayout.Toast t = one(u("Supercalifragilisticexpialidociousement fantastique", "commun", 5, 50), TR_FR);
        assertTrue(t.compact);
        assertTrue(FONT.width(t.texts.get(1).text) > ToastLayout.NAME_WITH_LOGO, "2e ligne au-delà de 118 px : " + t.texts.get(1).text);
        fits(t);
    }

    @Test
    void motSansEspacePlusLargeQueLaLigneCoupeALaLettre() {
        ToastLayout.Toast t = one(u("Supercalifragilisticexpialidociousement", "commun", 5, 50), TR_FR);
        assertTrue(t.compact);
        String rows = (t.texts.get(0).text + t.texts.get(1).text).replace("…", "");
        assertTrue("Supercalifragilisticexpialidociousement".startsWith(rows), rows);
        assertTrue(FONT.width(t.texts.get(0).text) > 100, "1re ligne remplie");
        fits(t);
    }

    @Test
    void cadreDoubleInterrompuAuDessusDuTexteEnGabaritCompact() {
        ToastLayout.Toast compact = one(u("Nous avons besoin d'aller plus profond", "legendaire", 150, 0.4), TR_FR);
        ToastLayout.Toast normal = one(u("Libérer l'End", "legendaire", 150, 0.4), TR_FR);
        // Liseré du haut : en gabarit compact, seulement au-dessus de l'icône (x 2 à 27) et dans le coin droit (155 à 157).
        assertTrue(compact.background.stream().anyMatch(r -> r.y0 == 2 && r.x0 == 2 && r.x1 == 28));
        assertTrue(compact.background.stream().anyMatch(r -> r.y0 == 29 && r.x0 == 155 && r.x1 == 158));
        assertFalse(compact.background.stream().anyMatch(r -> (r.y0 == 2 || r.y0 == 29) && r.x0 <= 30 && r.x1 >= 150), "pas de liseré au-dessus du texte");
        assertTrue(normal.background.stream().anyMatch(r -> r.y0 == 2 && r.x0 == 2 && r.x1 == 158), "gabarit normal : liseré entier");
    }

    @Test
    void detailsQuiNeTiennentPasEnSecondeMoitie() {
        // Légendaire FR : « Légendaire · < 1 % » + « +150 pts » ne tient pas → la part passe en 2e moitié, en toutes lettres.
        ToastLayout.Toast t = one(new Ui.Unlock("Libérer l'End", 225, "legendaire", "minecraft:dragon_egg", 0.4, "hardcore"), TR_FR);
        assertEquals(2, t.pages);
        assertEquals("Libérer l'End | Légendaire | +225 pts", t.describe(0));
        assertEquals("Libérer l'End | Hardcore · < 1 %", t.describe(1), "les deux détails, en court");
        assertEquals("Libérer l'End | < 1 % des joueurs", one(u("Libérer l'End", "legendaire", 150, 0.4), TR_FR).describe(1), "seul : en toutes lettres");
        assertEquals(0, t.page(0, 7_000));
        assertEquals(0, t.page(3_499, 7_000));
        assertEquals(1, t.page(3_500, 7_000));
        assertEquals(1, t.page(9_000, 7_000), "après la fin : la 2e moitié");
        fits(t);
    }

    @Test
    void quetePointsEtLibelleQueteTerminee() {
        ToastLayout.Toast t = one(new Ui.Unlock("Première forge", 10, "peu_commun", null, 31, null, true), TR_FR);
        assertEquals("Première forge | Quête terminée | +10 pts", t.describe(0));
        assertEquals("minecraft:book", t.icon, "livre pour une quête sans icône");
        assertEquals(Ui.Unlock.color("peu_commun"), t.texts.get(1).rgb);
    }

    @Test
    void progresRacineAfficheLOnglet() {
        ToastLayout.Toast fr = one(new Ui.Unlock("Minecraft", 5, "commun", "minecraft:grass_block", 88, null).labelled("Minecraft", false), TR_FR);
        assertEquals("Onglet Minecraft | Commun | +5 pts", fr.describe(0));
        ToastLayout.Toast en = one(new Ui.Unlock("Minecraft", 5, "commun", "minecraft:grass_block", 88, null).labelled("Minecraft", false), TR_EN);
        assertEquals("Minecraft tab | Common | +5 pts", en.describe(0));
    }

    @Test
    void succesCacheSuffixeSecret() {
        ToastLayout.Toast t = one(new Ui.Unlock("Chat caché", 15, "rare", null, 12, null).labelled(null, true), TR_FR);
        assertEquals("Chat caché | Rare |  · Secret | +15 pts", t.describe(0));
        assertEquals("Chat caché | 12 % des joueurs", t.describe(1), "la part ne tient plus : 2e moitié");
        assertEquals("minecraft:experience_bottle", t.icon, "fiole pour un succès sans icône");
        ToastLayout.Toast en = one(new Ui.Unlock("Hidden Cat", 5, "commun", null, 12, null).labelled(null, true), TR_EN);
        assertEquals("Hidden Cat | Common |  · Secret | +5 pts", en.describe(0));
    }

    @Test
    void difficulteNormaleNonAfficheeEtAucunBonus() {
        assertEquals("A | Rare |  · 12 % | +15 pts", one(new Ui.Unlock("A", 15, "rare", null, 12, "normal"), TR_FR).describe(0));
        ToastLayout.Toast hard = one(new Ui.Unlock("A", 22, "commun", null, 12, "hardcore"), TR_FR);
        assertEquals("A | Commun | +22 pts", hard.describe(0));
        assertEquals("A | Hardcore", hard.describe(1), "la difficulté ne tient pas à côté des points : 2e moitié");
        for (ToastLayout.Text x : hard.texts) assertFalse(x.text.contains("×"), "pas de bonus : le mod ne lit pas le coefficient");
    }

    @Test
    void recapitulatifPlusRareCompteEtTotal() {
        List<Ui.Unlock> three = List.of(u("Chasseur de monstres", "rare", 15, 12), u("Âge de pierre", "commun", 5, 88),
                new Ui.Unlock("Diamants !", 40, "epique", "minecraft:diamond", 4, null));
        ToastLayout.Toast t = ToastLayout.unlock(three, TR_FR, FONT);
        assertEquals("Diamants ! | et 2 autres | +60 pts", t.describe(0));
        assertEquals("3", t.badge);
        assertEquals("minecraft:diamond", t.icon);
        assertEquals(ToastLayout.GREY, t.texts.get(1).rgb);
        assertEquals(7_000, t.durationMs, "récapitulatif : durée du plus rare (épique)");
        assertEquals(0xFF000000 | Ui.Unlock.color("epique"), t.background.get(0).argb, "cadre du plus rare");
        ToastLayout.Toast two = ToastLayout.unlock(List.of(u("A", "commun", 5, 88), u("B", "commun", 5, 88)), TR_EN, FONT);
        assertEquals(5_000, two.durationMs, "récapitulatif de succès communs : 5 s");
        assertEquals("A | and 1 more | +10 pts", two.describe(0));
        assertNull(one(u("A", "commun", 5, 88), TR_FR).badge);
    }

    @Test
    void lotMixteNeCompteQueLesPointsDesSucces() {
        Ui.Unlock success = new Ui.Unlock("A", 8, "commun", null, -1, null);
        Ui.Unlock quest = new Ui.Unlock("Q", 5, "commun", null, -1, null, true);
        assertEquals("A | et 1 autre | +8 pts", ToastLayout.unlock(List.of(success, quest), TR_FR, FONT).describe(0));
        assertEquals("Q | Quête terminée | +5 pts", one(quest, TR_FR).describe(0), "toujours « pts », quêtes comprises");
    }

    @Test
    void sansPointsPasDEtiquette() {
        assertEquals("A | Commun", one(u("A", "commun", 0, 88), TR_FR).describe(0));
    }

    @Test
    void barreDuTempsRestantDUnPixel() {
        ToastLayout.Toast t = one(u("A", "rare", 15, 12), TR_FR);
        List<ToastLayout.Rect> full = t.bar(1);
        assertEquals(2, full.size());
        assertEquals(30, full.get(1).y0);
        assertEquals(31, full.get(1).y1);
        assertEquals(159, full.get(1).x1);
        assertEquals(80, t.bar(0.5).get(1).x1);
        assertEquals(1, t.bar(0).size(), "plus que le fond");
    }

    // ------------------------------------------------------------------ autres toasts

    @Test
    void palierBronzeArgentOrAvecLeModpackEnSecondeMoitie() {
        ToastLayout.Toast t25 = ToastLayout.milestone(25, 12, 48, "Prominence II : Hasturian Era", TR_FR, FONT);
        assertEquals("Palier 25 % atteint ! | 12 / 48 succès", t25.describe(0));
        assertTrue(t25.describe(1).startsWith("Palier 25 % atteint ! | Prominence II"), t25.describe(1));
        assertTrue(t25.describe(1).endsWith("…"), "nom de modpack trop long : coupé");
        assertEquals("minecraft:brick", t25.icon);
        assertEquals(0xFF000000 | ToastLayout.BRONZE, t25.background.get(0).argb);
        assertEquals(8_000, t25.durationMs);
        assertEquals(1, t25.page(4_000, 8_000));
        assertTrue(t25.logo);
        ToastLayout.Toast t75 = ToastLayout.milestone(75, 36, 48, null, TR_FR, FONT);
        assertEquals("minecraft:gold_ingot", t75.icon);
        assertEquals(1, t75.pages, "sans nom de modpack : une seule moitié");
        assertTrue(t75.background.stream().anyMatch(r -> r.x0 == 2 && r.y0 == 2), "cadre double à 75 %");
        long filled = t75.background.stream().filter(r -> r.y0 == 27 && r.argb == (0xFF000000 | ToastLayout.MEDAL_GOLD)).count();
        assertEquals(3, filled, "3 paliers franchis sur 4");
        assertEquals("minecraft:iron_ingot", ToastLayout.milestone(50, 24, 48, null, TR_FR, FONT).icon);
        fits(t25);
    }

    @Test
    void centPourCentStyleLegendaire() {
        ToastLayout.Toast t = ToastLayout.completed(48, 31 * 72_000L, "Prominence II : Hasturian Era", TR_FR, FONT);
        assertEquals("100 % du modpack ! | 48 succès · 31 h", t.describe(0));
        assertEquals("minecraft:nether_star", t.icon);
        assertEquals(ToastLayout.FILL_WARM, t.background.get(1).argb);
        assertEquals("100 % du modpack ! | 1 succès · 1 h", ToastLayout.completed(1, 10, null, TR_FR, FONT).describe(0), "au moins 1 h");
        fits(t);
    }

    @Test
    void alerteRenvoieAuLienDuChat() {
        ToastLayout.Toast t = ToastLayout.alert("xpack.flagged.creative", new Object[0], TR_FR, FONT);
        assertEquals("Monde non comptabilisé | Support : lien du chat", t.describe(1));
    }

    @Test
    void alerteRaisonCourteSupportEnAlternanceSansLogo() {
        ToastLayout.Toast t = ToastLayout.alert("xpack.flagged.creative", new Object[0], TR_FR, FONT);
        assertEquals("Monde non comptabilisé | Mode créatif détecté", t.describe(0));
        assertEquals("Monde non comptabilisé | Support : lien du chat", t.describe(1));
        assertFalse(t.describe(1).contains("["), "plus de touche dans l'alerte (#45)");
        assertFalse(t.logo);
        assertNull(t.badge);
        assertEquals("minecraft:barrier", t.icon);
        assertEquals(20_000, t.durationMs);
        assertEquals(0, t.page(4_999, 20_000));
        assertEquals(1, t.page(5_000, 20_000));
        assertEquals(0, t.page(10_000, 20_000));
        assertEquals(1, t.page(19_999, 20_000));
        assertFalse(t.background.stream().anyMatch(r -> r.y0 == 27), "pas de pastilles");
        assertFalse(t.background.stream().anyMatch(r -> r.x0 >= ToastLayout.LOGO_X && r.x1 - r.x0 == 1), "pas de logo");
        fits(t);
    }

    @Test
    void alerteModDeTricheEtRaisonSansVersionCourte() {
        ToastLayout.Toast t = ToastLayout.alert("xpack.flagged.blacklist", new Object[] {"Wurst Client Hacked Client Pro"}, TR_FR, FONT);
        assertTrue(t.describe(0).startsWith("Monde non comptabilisé | Mod de triche : Wurst"));
        assertTrue(t.describe(0).endsWith("…"));
        ToastLayout.Toast unknown = ToastLayout.alert("xpack.flagged.unknown", new Object[0], TR_FR, FONT);
        assertTrue(unknown.describe(0).contains("Détection inconnue"), "phrase du chat coupée à défaut de version courte");
        fits(t);
        fits(unknown);
    }

    // ------------------------------------------------------------------ texte

    @Test
    void decoupeEnMotsEntiers() {
        assertEquals(List.of("aa bb", "cc"), ToastLayout.wrap("aa bb cc", 30, 2, FONT));
        assertEquals(List.of("aa bb cc"), ToastLayout.wrap("aa bb cc", 100, 2, FONT));
        assertEquals(List.of("aaaa", "bbb…"), ToastLayout.wrap("aaaa bbbb cccc dddd", 30, 2, FONT));
        assertEquals(List.of("aaaaa", "aaaaa"), ToastLayout.wrap("aaaaaaaaaa", 30, 2, FONT), "mot trop long coupé à la lettre");
        assertEquals("ab…", ToastLayout.fit("abcdef", 20, FONT));
        assertEquals("abc", ToastLayout.fit("abc", 18, FONT));
        assertEquals("a…", ToastLayout.fit("a bcdef", 16, FONT), "pas d'espace avant les points de suspension");
    }

    @Test
    void aucunTexteNeDepasseDansLesCasDeLaMaquette() {
        String[] names = {"Âge de pierre", "Acquérir du matériel", "Chasseur de monstres", "Diamants !", "Libérer l'End", "Nous avons besoin d'aller plus profond",
            "Destinations touristiques brûlantes", "Comment en sommes-nous arrivés là ?", "Hot Tourist Destinations", "We Need to Go Much Deeper Than That",
            "Énergie sans fin dans les grottes profondes"};
        String[] rarities = {"commun", "peu_commun", "rare", "epique", "legendaire"};
        for (String n : names) {
            for (String r : rarities) {
                for (Ui.Unlock.Tr t : List.of(TR_FR, TR_EN)) {
                    fits(one(new Ui.Unlock(n, 225, r, null, 0.4, "hardcore").labelled(null, true), t));
                    fits(one(new Ui.Unlock(n, 5, r, null, 88, null, true), t));
                }
            }
        }
    }
}
