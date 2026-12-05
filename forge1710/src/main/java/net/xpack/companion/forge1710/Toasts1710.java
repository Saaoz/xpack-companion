package net.xpack.companion.forge1710;

import net.xpack.companion.legacy.Lang;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.xpack.companion.core.ToastLayout;
import net.xpack.companion.core.Ui;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Toasts XPack (refonte #32, étape 3 #36), au même dessin que les versions 1.20 / 1.21 : toute la mise
 * en page (textes, gabarit normal ou compact, pastilles, cadre, logo, pages, durée) est décidée par
 * {@link ToastLayout} dans {@code common} ; ici on ne fait que dessiner son résultat en GL11
 * (rectangles, icône d'objet, textes sans ombre, barre du temps). La 1.7.10 n'a pas de système de
 * toasts (il date de la 1.12) : la pile (emplacements de 32 px), le glissement d'entrée et de sortie
 * sont dessinés ici, dans le coin choisi dans les réglages ; en bas à droite par défaut : en haut à
 * droite, ils passaient derrière la fenêtre d'achievement du jeu. L'alerte anti-triche reste en haut
 * à droite. Les succès obtenus ensemble sont regroupés en un seul toast ; un palier attend que le
 * toast des succès soit parti.
 */
public final class Toasts1710 {
    private static final int GAP = 2;
    private static final int MARGIN = 4;
    private static final long SLIDE_MS = 300;
    /** La 1.7.10 n'a pas de touche pour le support : la 2e moitié de l'alerte nomme la commande. */
    private static final String SUPPORT_COMMAND = "/xpack support";

    private static final Ui.Unlock.Tr TR = Lang::tr;
    private static final RenderItem ITEMS = new RenderItem();

    /** Un toast à l'écran ou en attente. */
    private static final class Toast {
        static final int UNLOCK = 0, COMPLETION = 1, ALERT = 2;
        final int kind;
        final int tier;
        /** Mise en page (calculée à l'affichage, sur le fil du jeu, avec la police et la langue du moment). */
        ToastLayout.Toast layout;
        ItemStack icon;
        long shownAt;

        Toast(int kind, int tier, ToastLayout.Toast layout) {
            this.kind = kind;
            this.tier = tier;
            this.layout = layout;
            this.icon = icon(layout.icon);
        }
    }

    /** Un toast pas encore mis en page : construit au moment de l'afficher, sur le fil du jeu. */
    private interface Builder {
        Toast build(ToastLayout.TextWidth w);
    }

    private static final List<Ui.Unlock> unlocks = new ArrayList<>();
    private static final Deque<Builder> alerts = new ArrayDeque<>();
    private static final Deque<Builder> completions = new ArrayDeque<>();
    private static final List<Toast> active = new ArrayList<>();

    public static void unlocked(Ui.Unlock unlock) {
        unlocks.add(unlock);
    }

    /** Alerte d'intégrité : {@code reason} est la phrase du chat, déjà traduite (la version courte en est retrouvée). */
    public static void alert(String reason) {
        alerts.add(w -> {
            String[] key = flaggedKey(reason);
            return new Toast(Toast.ALERT, 0, ToastLayout.alert(key[0], key.length > 1 ? new Object[] {key[1]} : new Object[0], SUPPORT_COMMAND, TR, w));
        });
    }

    private static final String[] FLAGGED = {"creative", "spectator", "godmode", "blacklist"};

    /**
     * Retrouve la clé {@code xpack.flagged.*} (et son paramètre) d'une phrase déjà traduite, pour que
     * {@link ToastLayout#alert} en tire la raison courte. À défaut, la phrase elle-même sert de clé :
     * elle est alors affichée entière, coupée à la largeur du toast.
     */
    private static String[] flaggedKey(String reason) {
        for (String name : FLAGGED) {
            String key = "xpack.flagged." + name;
            String template = Lang.tr(key);
            if (template.equals(key)) continue;
            String[] parts = template.split("%s", -1);
            StringBuilder regex = new StringBuilder();
            for (int i = 0; i < parts.length; i++) regex.append(i == 0 ? "" : "(.*)").append(Pattern.quote(parts[i]));
            Matcher m = Pattern.compile(regex.toString(), Pattern.DOTALL).matcher(reason);
            if (m.matches()) return m.groupCount() > 0 ? new String[] {key, m.group(1)} : new String[] {key};
        }
        return new String[] {reason};
    }

    public static void completed(String modpackName, int achievements, long playtimeTicks) {
        completions.add(w -> new Toast(Toast.COMPLETION, 100, ToastLayout.completed(achievements, playtimeTicks, modpackName, TR, w)));
    }

    public static void milestone(String modpackName, int tier, int achievements, int total) {
        completions.add(w -> new Toast(Toast.COMPLETION, tier, ToastLayout.milestone(tier, achievements, total, modpackName, TR, w)));
    }

    /** Appelé à chaque tick client : retire les toasts finis, en met de nouveaux à l'écran. */
    static void tick() {
        long now = System.currentTimeMillis();
        active.removeIf(t -> now - t.shownAt >= t.layout.durationMs + SLIDE_MS);
        if (unlocks.isEmpty() && alerts.isEmpty() && completions.isEmpty()) return;
        ToastLayout.TextWidth w = Minecraft.getMinecraft().fontRenderer::getStringWidth;
        if (!alerts.isEmpty()) show(alerts.poll().build(w), now);
        if (!unlocks.isEmpty()) {
            List<Ui.Unlock> list = new ArrayList<>(unlocks);
            String rarest = Ui.Unlock.rarest(list).rarity;
            show(new Toast(Toast.UNLOCK, 0, ToastLayout.unlock(list, TR, w)), now);
            // Un seul son pour le toast : celui du plus rare des succès qu'il regroupe.
            Sounds1710.play(Client1710.core().config(), rarest, list.size());
            unlocks.clear();
        }
        // Palier (#60) : une fois le toast du dernier succès parti, avec son propre son.
        if (unlocks.isEmpty() && !completions.isEmpty() && active.stream().noneMatch(t -> t.kind == Toast.UNLOCK)) {
            Toast t = completions.poll().build(w);
            show(t, now);
            if (t.tier == 100) Sounds1710.playCompletion(Client1710.core().config());
            else Sounds1710.play(Client1710.core().config(), t.tier == 75 ? "legendaire" : t.tier == 50 ? "epique" : "rare");
        }
    }

    private static void show(Toast t, long now) {
        t.shownAt = now;
        active.add(t);
    }

    /** Objet de l'icône ; la fiole d'expérience si l'objet est inconnu en 1.7.10 ; la TNT à la place de la barrière (absente avant la 1.8). */
    private static ItemStack icon(String id) {
        if ("minecraft:barrier".equals(id)) return new ItemStack(Item.getItemFromBlock(Blocks.tnt));
        Object item = id == null ? null : Item.itemRegistry.getObject(id);
        return new ItemStack(item instanceof Item ? (Item) item : Items.experience_bottle);
    }

    /** Dessine un toast en (0, 0) du repère courant : fond, icône, pastille du nombre, textes de la moitié affichée, barre du temps. */
    private static void drawToast(Minecraft mc, FontRenderer font, Toast t, long age) {
        ToastLayout.Toast layout = t.layout;
        for (ToastLayout.Rect r : layout.background) Gui.drawRect(r.x0, r.y0, r.x1, r.y1, r.argb);

        // Icône : comme dans l'inventaire (éclairage plat, profondeur pour les blocs), puis le nombre de succès d'un récapitulatif.
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.enableGUIStandardItemLighting();
        ITEMS.renderItemAndEffectIntoGUI(font, mc.getTextureManager(), t.icon, ToastLayout.ICON_X, ToastLayout.ICON_Y);
        if (layout.badge != null) ITEMS.renderItemOverlayIntoGUI(font, mc.getTextureManager(), t.icon, ToastLayout.ICON_X, ToastLayout.ICON_Y, layout.badge);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);

        // Textes sans ombre ; la police a besoin de la transparence.
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        for (ToastLayout.Text x : layout.texts(layout.page(age, layout.durationMs))) font.drawString(x.text, x.x, x.y, 0xFF000000 | x.rgb, false);

        for (ToastLayout.Rect r : layout.bar(1 - age / (double) layout.durationMs)) Gui.drawRect(r.x0, r.y0, r.x1, r.y1, r.argb);
    }

    /** En jeu, sans écran ouvert. */
    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL || active.isEmpty() || Minecraft.getMinecraft().currentScreen != null) return;
        draw(event.resolution.getScaledWidth(), event.resolution.getScaledHeight());
    }

    /** Par-dessus un écran (réglages, inventaire, machine) : comme les toasts des versions récentes. */
    @SubscribeEvent
    public void onScreen(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (active.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        GL11.glPushMatrix();
        GL11.glTranslatef(0, 0, 300); // devant les objets dessinés par l'écran
        draw(res.getScaledWidth(), res.getScaledHeight());
        GL11.glPopMatrix();
    }

    /** Coin par défaut en 1.7.10 : le haut à droite est la place de la fenêtre d'achievement du jeu. */
    public static final String DEFAULT_POSITION = "bottom_right";

    private static void draw(int screenWidth, int screenHeight) {
        String corner = Client1710.core() == null ? DEFAULT_POSITION : Client1710.core().config().toastPosition(DEFAULT_POSITION);
        List<Toast> alertList = new ArrayList<>();
        List<Toast> successes = new ArrayList<>();
        for (Toast t : active) (t.kind == Toast.ALERT ? alertList : successes).add(t);
        // État GL du HUD, rendu tel quel après nous : l'icône (éclairage, profondeur) et la pastille du nombre le modifient.
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean rescale = GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL);
        boolean texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            // L'alerte anti-triche reste en haut à droite ; les succès vont dans le coin choisi.
            drawStack(alertList, "top_right", screenWidth, screenHeight);
            drawStack(successes, corner, screenWidth, screenHeight);
        } finally {
            set(GL11.GL_BLEND, blend);
            set(GL11.GL_LIGHTING, lighting);
            set(GL11.GL_DEPTH_TEST, depth);
            set(GL11.GL_ALPHA_TEST, alpha);
            set(GL12.GL_RESCALE_NORMAL, rescale);
            set(GL11.GL_TEXTURE_2D, texture);
            GL11.glColor4f(1f, 1f, 1f, 1f);
        }
    }

    private static void set(int capability, boolean on) {
        if (on) GL11.glEnable(capability);
        else GL11.glDisable(capability);
    }

    /** Pile de toasts dans un coin : emplacements de 32 px depuis le bord haut ou bas, entrée et sortie par le côté. */
    private static void drawStack(List<Toast> toasts, String corner, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRenderer;
        long now = System.currentTimeMillis();
        boolean left = corner.endsWith("_left");
        boolean bottom = corner.startsWith("bottom");
        int y = bottom ? screenHeight - MARGIN : MARGIN;
        for (Toast t : toasts) {
            long age = now - t.shownAt;
            long shown = t.layout.durationMs;
            // Glissement d'entrée au début, de sortie à la fin.
            double slide = age < SLIDE_MS ? age / (double) SLIDE_MS : age > shown ? Math.max(0, 1 - (age - shown) / (double) SLIDE_MS) : 1;
            slide = 1 - (1 - slide) * (1 - slide);
            int width = t.layout.width;
            int height = t.layout.height;
            int hidden = (int) ((1 - slide) * (width + MARGIN));
            int x = left ? MARGIN - hidden : screenWidth - MARGIN - width + hidden;
            if (bottom) y -= height;
            GL11.glPushMatrix();
            GL11.glTranslatef(x, y, 0);
            drawToast(mc, font, t, age);
            GL11.glPopMatrix();
            y = bottom ? y - GAP : y + height + GAP;
        }
    }
}
