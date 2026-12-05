package net.xpack.companion.forge1122;

import net.xpack.companion.legacy.Lang;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.toasts.AdvancementToast;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.xpack.companion.core.ToastLayout;
import net.xpack.companion.core.Ui;

/**
 * Toasts XPack, au même dessin que les autres versions (refonte #32, étape 2 : #35). Toute la mise en
 * page (textes, lignes, gabarit compact, pastilles, cadre, logo, durée) est décidée par
 * {@link ToastLayout} dans {@code common} ; ici on ne fait que dessiner son résultat. Un
 * succès s'affiche dès la réponse du serveur (#210) ; paliers et alertes passent <b>après</b> ceux
 * du jeu. Les succès obtenus ensemble sont regroupés en un seul toast.
 */
public final class Toasts1122 {
    /** Petit délai après le dernier toast du jeu, pour ne pas s'intercaler dans une rafale de progrès. */
    private static final long QUIET_MS = 1_500;

    private static final Ui.Unlock.Tr TR = Lang::tr;
    /** Touche du support : la 1.12.2 n'a pas de raccourci, la commande en tient lieu. */
    private static final String SUPPORT_COMMAND = "/xpack support";

    private static final List<Ui.Unlock> unlocks = new ArrayList<>();
    private static final Deque<IToast> alerts = new ArrayDeque<>();
    private static final Deque<CompletionToast> completions = new ArrayDeque<>();
    private static long gameToastSeenAt;
    private static Field queueField;
    private static boolean lookedUp;

    /** Instance abonnée aux événements de dessin (coin choisi hors haut à droite). */
    Toasts1122() {}

    public static void unlocked(Ui.Unlock unlock) {
        unlocks.add(unlock);
    }

    public static void alert(String reason) {
        alerts.add(new AlertToast(reason));
    }

    public static void completed(String modpackName, int achievements, long playtimeTicks) {
        completions.add(new CompletionToast(100, ToastLayout.completed(achievements, playtimeTicks, modpackName, TR, width())));
    }

    public static void milestone(String modpackName, int tier, int achievements, int total) {
        completions.add(new CompletionToast(tier, ToastLayout.milestone(tier, achievements, total, modpackName, TR, width())));
    }

    /** Coin choisi dans les réglages ; en haut à droite, nos toasts passent par la file du jeu. */
    private static String corner() {
        return Client1122.core() == null ? "top_right" : Client1122.core().config().toastPosition("top_right");
    }

    /** Appelé à chaque tick client. */
    static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        placed.removeIf(p -> p.hiddenAt > 0 && now - p.hiddenAt >= SLIDE_MS);
        if (unlocks.isEmpty() && alerts.isEmpty() && completions.isEmpty()) return;
        GuiToast toasts = mc.getToastGui();
        boolean ownCorner = !"top_right".equals(corner());
        // L'alerte d'intégrité, en haut à droite avec le jeu, n'attend que lui.
        boolean gameBusy = toasts.getToast(AdvancementToast.class, IToast.NO_TOKEN) != null || queued(toasts) > 0;
        if (gameBusy) gameToastSeenAt = now;
        boolean gameQuiet = !gameBusy && now - gameToastSeenAt >= QUIET_MS;
        if (gameQuiet && !alerts.isEmpty()) toasts.add(alerts.poll());
        // Succès : tout de suite, sous le toast du jeu s'il est encore là (#210).
        if (!unlocks.isEmpty()) {
            show(toasts, new UnlockToast(new ArrayList<>(unlocks)), ownCorner, now);
            // Un seul son pour le toast : celui du plus rare des succès qu'il regroupe.
            Sounds1122.play(Client1122.core().config(), Ui.Unlock.rarest(unlocks).rarity, unlocks.size());
            unlocks.clear();
        }
        // Ailleurs qu'en haut à droite, rien ne se chevauche : pas besoin d'attendre le jeu.
        if (!ownCorner && !gameQuiet) return;
        // Palier (#60) : une fois le toast du dernier succès parti, avec son propre son.
        boolean unlockShown = toasts.getToast(UnlockToast.class, IToast.NO_TOKEN) != null || placed.stream().anyMatch(p -> p.toast instanceof UnlockToast);
        if (unlocks.isEmpty() && !completions.isEmpty() && !unlockShown) {
            CompletionToast toast = completions.poll();
            show(toasts, toast, ownCorner, now);
            if (toast.tier == 100) Sounds1122.playCompletion(Client1122.core().config());
            else Sounds1122.play(Client1122.core().config(), toast.tier == 75 ? "legendaire" : toast.tier == 50 ? "epique" : "rare");
        }
    }

    // ------------------------------------------------------------------ coin choisi (hors haut à droite)

    private static final long SLIDE_MS = 300;
    private static final int MARGIN = 4;
    private static final int GAP = 2;

    /** Un de nos toasts dessiné par nous, hors de la file du jeu. */
    private static final class Placed {
        final IToast toast;
        final long shownAt;
        /** Quand le toast a répondu « caché » : début du glissement de sortie (0 : encore affiché). */
        long hiddenAt;

        Placed(IToast toast, long shownAt) {
            this.toast = toast;
            this.shownAt = shownAt;
        }
    }

    private static final List<Placed> placed = new ArrayList<>();

    private static void show(GuiToast toasts, IToast toast, boolean ownCorner, long now) {
        if (ownCorner) placed.add(new Placed(toast, now));
        else toasts.add(toast);
    }

    /** En jeu, sans écran ouvert. */
    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || placed.isEmpty() || Minecraft.getMinecraft().currentScreen != null) return;
        draw(event.getResolution().getScaledWidth(), event.getResolution().getScaledHeight());
    }

    /** Par-dessus un écran, comme les toasts du jeu. */
    @SubscribeEvent
    public void onScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (placed.isEmpty()) return;
        ScaledResolution res = new ScaledResolution(Minecraft.getMinecraft());
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 300);
        draw(res.getScaledWidth(), res.getScaledHeight());
        GlStateManager.popMatrix();
    }

    /** Pile dans le coin choisi : depuis le bord haut ou bas, entrée et sortie par le côté. */
    private static void draw(int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getMinecraft();
        String corner = corner();
        boolean left = corner.endsWith("_left");
        boolean bottom = corner.startsWith("bottom");
        long now = System.currentTimeMillis();
        int width = ToastLayout.WIDTH;
        int y = bottom ? screenHeight - MARGIN : MARGIN;
        GlStateManager.enableBlend();
        for (Placed p : new ArrayList<>(placed)) {
            long age = now - p.shownAt;
            double slide = p.hiddenAt > 0 ? Math.max(0, 1 - (now - p.hiddenAt) / (double) SLIDE_MS) : Math.min(1, age / (double) SLIDE_MS);
            slide = 1 - (1 - slide) * (1 - slide);
            int hidden = (int) ((1 - slide) * (width + MARGIN));
            int x = left ? MARGIN - hidden : screenWidth - MARGIN - width + hidden;
            if (bottom) y -= ToastLayout.HEIGHT;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0);
            GlStateManager.color(1f, 1f, 1f, 1f);
            if (p.toast.draw(mc.getToastGui(), age) == IToast.Visibility.HIDE && p.hiddenAt == 0) p.hiddenAt = now;
            GlStateManager.popMatrix();
            y = bottom ? y - GAP : y + ToastLayout.HEIGHT + GAP;
        }
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    /** Toasts du jeu en attente : la file est privée, lue par réflexion. */
    private static int queued(GuiToast toasts) {
        if (!lookedUp) {
            lookedUp = true;
            try {
                queueField = ReflectionHelper.findField(GuiToast.class, "toastsQueue", "field_191792_h");
            } catch (RuntimeException e) {
                queueField = null;
            }
        }
        try {
            return queueField == null ? 0 : ((Collection<?>) queueField.get(toasts)).size();
        } catch (IllegalAccessException e) {
            return 0;
        }
    }

    // ------------------------------------------------------------------ dessin

    /** Largeur d'un texte avec la police actuelle du jeu. */
    private static ToastLayout.TextWidth width() {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        return font::getStringWidth;
    }

    /** Objet de l'icône ; une fiole d'expérience si l'objet est inconnu dans ce jeu. */
    private static ItemStack icon(String id) {
        Item item = id == null ? null : Item.getByNameOrId(id);
        return new ItemStack(item == null || item == Items.AIR ? Items.EXPERIENCE_BOTTLE : item);
    }

    /**
     * Un toast mis en page par {@link ToastLayout} : 160 × 32, un emplacement de toast du jeu. On
     * dessine ses rectangles, son icône (et le nombre d'un récapitulatif), ses textes et la barre du
     * temps restant ; la durée est celle de la mise en page.
     */
    private abstract static class LayoutToast implements IToast {
        private final ToastLayout.Toast layout;
        private final ItemStack icon;

        LayoutToast(ToastLayout.Toast layout) {
            this.layout = layout;
            this.icon = icon(layout.icon);
        }

        @Override
        public Visibility draw(GuiToast gui, long delta) {
            Minecraft mc = gui.getMinecraft();
            FontRenderer font = mc.fontRenderer;
            for (ToastLayout.Rect r : layout.background) Gui.drawRect(r.x0, r.y0, r.x1, r.y1, r.argb);
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(null, icon, ToastLayout.ICON_X, ToastLayout.ICON_Y);
            // Nombre de succès du récapitulatif : comme le nombre d'objets d'une pile, par-dessus l'icône.
            if (layout.badge != null) mc.getRenderItem().renderItemOverlayIntoGUI(font, icon, ToastLayout.ICON_X, ToastLayout.ICON_Y, layout.badge);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.enableBlend();
            // Moitié affichée : tranches de temps égales, l'une après l'autre.
            for (ToastLayout.Text t : layout.texts(layout.page(delta, layout.durationMs))) font.drawString(t.text, t.x, t.y, t.rgb);
            for (ToastLayout.Rect r : layout.bar(1 - delta / (double) layout.durationMs)) Gui.drawRect(r.x0, r.y0, r.x1, r.y1, r.argb);
            GlStateManager.color(1f, 1f, 1f, 1f);
            return delta >= layout.durationMs ? Visibility.HIDE : Visibility.SHOW;
        }
    }

    /** Toast « Succès XPack » : un succès, ou le récapitulatif de ceux obtenus ensemble. */
    private static final class UnlockToast extends LayoutToast {
        UnlockToast(List<Ui.Unlock> unlocks) {
            super(ToastLayout.unlock(unlocks, TR, width()));
        }
    }

    /** Palier du modpack (25/50/75 %) ou 100 %. */
    private static final class CompletionToast extends LayoutToast {
        final int tier;

        CompletionToast(int tier, ToastLayout.Toast layout) {
            super(layout);
            this.tier = tier;
        }
    }

    /**
     * Alerte « monde non comptabilisé » : 20 s, raison courte puis la commande du support. Le jeu ne
     * transmet que la phrase du chat : on retrouve sa clé pour afficher la version courte.
     */
    private static final class AlertToast extends LayoutToast {
        AlertToast(String reason) {
            super(layout(reason));
        }

        private static ToastLayout.Toast layout(String reason) {
            String key = reason;
            Object[] args = new Object[0];
            for (String k : new String[] {"creative", "spectator", "godmode"}) {
                if (reason.equals(Lang.tr("xpack.flagged." + k))) key = "xpack.flagged." + k;
            }
            // Mod de triche : le nom du mod est dans la phrase, entre les deux morceaux du modèle.
            String[] parts = Lang.tr("xpack.flagged.blacklist", "\u0001").split("\u0001", -1);
            if (parts.length == 2 && reason.length() >= parts[0].length() + parts[1].length() && reason.startsWith(parts[0]) && reason.endsWith(parts[1])) {
                key = "xpack.flagged.blacklist";
                args = new Object[] {reason.substring(parts[0].length(), reason.length() - parts[1].length())};
            }
            return ToastLayout.alert(key, args, SUPPORT_COMMAND, TR, width());
        }
    }
}
