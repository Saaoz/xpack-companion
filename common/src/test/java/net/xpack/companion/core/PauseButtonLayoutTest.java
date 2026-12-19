package net.xpack.companion.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

class PauseButtonLayoutTest {
    private static final int W = 400;
    private static final int H = 240;

    @Test
    void parDefautLeBlocResteOuIlEtaitEnHautAGaucheAQuatrePixels() {
        Config c = new Config();
        PauseButtonLayout.Position p = PauseButtonLayout.position(c);
        assertEquals(PauseButtonLayout.defaultPosition(), p);
        // Solo : ⚙ seul en (4, 4), puis le badge à sa droite, comme avant.
        PauseButtonLayout.Layout solo = PauseButtonLayout.layout(p, W, H, false, 100);
        assertEquals(4, solo.gear.x);
        assertEquals(4, solo.gear.y);
        assertNull(solo.team);
        assertEquals(28, solo.badge.x);
        assertEquals(10, solo.badge.y);
        // Multijoueur : le bouton Équipe garde sa place (28, 4), le badge passe à sa droite au lieu de le recouvrir.
        PauseButtonLayout.Layout multi = PauseButtonLayout.layout(p, W, H, true, 100);
        assertEquals(28, multi.team.x);
        assertEquals(4, multi.team.y);
        assertEquals(102, multi.badge.x);
    }

    @Test
    void aGaucheOrdreGearEquipeBadgeEtADroiteOrdreInverse() {
        PauseButtonLayout.Layout left = PauseButtonLayout.layout(PauseButtonLayout.preset(PauseButtonLayout.Corner.TOP_LEFT), W, H, true, 90);
        assertTrue(left.gear.x < left.team.x && left.team.x < left.badge.x);
        PauseButtonLayout.Layout right = PauseButtonLayout.layout(PauseButtonLayout.preset(PauseButtonLayout.Corner.TOP_RIGHT), W, H, true, 90);
        assertTrue(right.badge.x < right.team.x && right.team.x < right.gear.x);
        // Le ⚙ est collé au bord droit (marge de 4) et le badge, à gauche du bouton, n'est jamais coupé.
        assertEquals(W - 4 - PauseButtonLayout.BUTTON, right.gear.x);
        assertTrue(right.badge.x >= 0 && right.badge.x + right.badge.width <= right.team.x);
        assertEquals(PauseButtonLayout.blockWidth(true, 90), right.width);
    }

    @Test
    void lesQuatreCoinsPredefinisCollentLeBlocAuxBonsBords() {
        for (PauseButtonLayout.Corner corner : PauseButtonLayout.Corner.values()) {
            PauseButtonLayout.Layout l = PauseButtonLayout.layout(PauseButtonLayout.preset(corner), W, H, false, 0);
            assertEquals(corner.right() ? W - 4 - 20 : 4, l.x, corner.id);
            assertEquals(corner.bottom() ? H - 4 - 20 : 4, l.y, corner.id);
        }
    }

    @Test
    void leBlocEstToujoursRamenéDansLEcran() {
        // Fenêtre plus petite que la position enregistrée : le bloc ne sort pas.
        PauseButtonLayout.Layout l = PauseButtonLayout.layout(new PauseButtonLayout.Position(PauseButtonLayout.Corner.BOTTOM_RIGHT, 1500, 1500), 200, 100, true, 80);
        assertTrue(l.x >= 0 && l.y >= 0 && l.x + l.width <= 200 && l.y + 20 <= 100);
        // Écran plus étroit que le bloc : collé à gauche, sans valeur négative.
        PauseButtonLayout.Layout narrow = PauseButtonLayout.layout(PauseButtonLayout.defaultPosition(), 100, 50, true, 200);
        assertEquals(0, narrow.x);
        assertTrue(narrow.y >= 0);
        PauseButtonLayout.Layout tiny = PauseButtonLayout.layout(new PauseButtonLayout.Position(PauseButtonLayout.Corner.TOP_RIGHT, 50, 50), 10, 10, false, 0);
        assertEquals(0, tiny.x);
        assertEquals(0, tiny.y);
    }

    @Test
    void lePositionResteJusteQuandLEcranChange() {
        PauseButtonLayout.Position p = new PauseButtonLayout.Position(PauseButtonLayout.Corner.BOTTOM_RIGHT, 10, 30);
        PauseButtonLayout.Layout a = PauseButtonLayout.layout(p, 400, 240, false, 0);
        PauseButtonLayout.Layout b = PauseButtonLayout.layout(p, 800, 480, false, 0);
        assertEquals(400 - 10 - 20, a.x);
        assertEquals(240 - 30 - 20, a.y);
        assertEquals(800 - 10 - 20, b.x);
        assertEquals(480 - 30 - 20, b.y);
    }

    @Test
    void leGlissementRangeLaPositionParRapportAuCoinLePlusProche() {
        // Centre dans la moitié haut gauche.
        assertEquals(new PauseButtonLayout.Position(PauseButtonLayout.Corner.TOP_LEFT, 30, 40), PauseButtonLayout.nearest(30, 40, 20, W, H));
        // Centre dans la moitié bas droite : distances aux bords droit et bas.
        assertEquals(new PauseButtonLayout.Position(PauseButtonLayout.Corner.BOTTOM_RIGHT, 20, 10), PauseButtonLayout.nearest(W - 20 - 20, H - 10 - 20, 20, W, H));
        assertEquals(PauseButtonLayout.Corner.TOP_RIGHT, PauseButtonLayout.nearest(W - 30, 5, 20, W, H).corner);
        assertEquals(PauseButtonLayout.Corner.BOTTOM_LEFT, PauseButtonLayout.nearest(5, H - 25, 20, W, H).corner);
        // Aller-retour : ranger puis reposer redonne le même endroit.
        PauseButtonLayout.Position p = PauseButtonLayout.nearest(250, 150, PauseButtonLayout.blockWidth(true, 26), W, H);
        PauseButtonLayout.Layout l = PauseButtonLayout.layout(p, W, H, true, 26);
        assertEquals(250, l.x);
        assertEquals(150, l.y);
    }

    @Test
    void ledragDeplaceLeBlocSousLaSourisSansLeSortirDeLEcran() {
        assertEquals(100, PauseButtonLayout.dragTo(110, 60, 10, 5, 50, W, H)[0]);
        assertEquals(55, PauseButtonLayout.dragTo(110, 60, 10, 5, 50, W, H)[1]);
        int[] out = PauseButtonLayout.dragTo(-500, 9999, 10, 5, 50, W, H);
        assertEquals(0, out[0]);
        assertEquals(H - 20, out[1]);
        assertEquals(W - 50, PauseButtonLayout.dragTo(9999, 0, 0, 0, 50, W, H)[0]);
    }

    @Test
    void uneConfigurationAbsenteForgeeOuHorsLimitesDonneLaPlaceDOrigine() {
        Gson gson = new Gson();
        // Absente : les valeurs d'origine.
        assertEquals(PauseButtonLayout.defaultPosition(), PauseButtonLayout.position(gson.fromJson("{}", Config.class)));
        // Valide : lue telle quelle.
        assertEquals(new PauseButtonLayout.Position(PauseButtonLayout.Corner.BOTTOM_RIGHT, 12, 34),
                PauseButtonLayout.position(gson.fromJson("{\"pauseButtonCorner\":\"bottom_right\",\"pauseButtonDx\":12,\"pauseButtonDy\":34}", Config.class)));
        // Coin inconnu ou vide, décalage négatif ou énorme : la place d'origine, jamais une position à moitié forgée.
        for (String json : new String[] {
            "{\"pauseButtonCorner\":\"milieu\",\"pauseButtonDx\":12,\"pauseButtonDy\":34}",
            "{\"pauseButtonCorner\":\"\",\"pauseButtonDx\":12,\"pauseButtonDy\":34}",
            "{\"pauseButtonCorner\":null,\"pauseButtonDx\":12,\"pauseButtonDy\":34}",
            "{\"pauseButtonCorner\":\"bottom_right\",\"pauseButtonDx\":-1,\"pauseButtonDy\":34}",
            "{\"pauseButtonCorner\":\"bottom_right\",\"pauseButtonDx\":12,\"pauseButtonDy\":2147483647}",
            "{\"pauseButtonCorner\":\"bottom_right\",\"pauseButtonDx\":2001,\"pauseButtonDy\":0}"}) {
            assertEquals(PauseButtonLayout.defaultPosition(), PauseButtonLayout.position(gson.fromJson(json, Config.class)), json);
        }
    }

    @Test
    void reinitialiserRemetLaPlaceDOrigineEtLaPositionSeRelit() {
        Config c = new Config();
        PauseButtonLayout.set(c, new PauseButtonLayout.Position(PauseButtonLayout.Corner.TOP_RIGHT, 7, 9));
        assertEquals(new PauseButtonLayout.Position(PauseButtonLayout.Corner.TOP_RIGHT, 7, 9), PauseButtonLayout.position(c));
        PauseButtonLayout.reset(c);
        assertEquals(PauseButtonLayout.defaultPosition(), PauseButtonLayout.position(c));
        assertEquals("top_left", c.pauseButtonCorner);
        assertNotNull(PauseButtonLayout.Corner.parse("bottom_left"));
    }

    @Test
    void laPositionSurvitAUnRedemarrage() throws Exception {
        java.nio.file.Path file = java.nio.file.Files.createTempFile("xpack-config", ".json");
        try {
            Config c = new Config();
            PauseButtonLayout.set(c, new PauseButtonLayout.Position(PauseButtonLayout.Corner.BOTTOM_LEFT, 15, 25));
            c.save(file);
            assertEquals(new PauseButtonLayout.Position(PauseButtonLayout.Corner.BOTTOM_LEFT, 15, 25), PauseButtonLayout.position(Config.load(file)));
        } finally {
            java.nio.file.Files.deleteIfExists(file);
        }
    }
}
