package net.xpack.companion.legacy;

import java.net.URI;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.xpack.companion.core.Config;
import net.xpack.companion.core.J8;
import net.xpack.companion.core.XPackCore;

/**
 * Réglages du mod (#40), même disposition que les autres versions : envoi des données, toasts et
 * badge, son des succès (choix, volume, écoute), liaison du compte Minecraft en cours, « monde de
 * test » et contact du support pour le monde ouvert. Ouvert par le bouton ⚙ du menu pause ou {@code /xpack settings}.
 */
public final class SettingsScreen extends LegacyGuiScreen {
    private static final int ROW = 22;
    private static final List<Integer> VOLUMES = J8.listOf(0, 20, 40, 60, 80, 100);
    private static final int SENDING = 1, TOASTS = 2, BADGE = 3, SOUND = 4, VOLUME = 5, LISTEN = 6, LINK = 7, OPEN_SITE = 8, COPY = 9, CANCEL = 10, PRACTICE = 11, SUPPORT = 12, DONE = 13, PREVIEW = 14, POSITION = 15, DELAY = 16, SERVER = 17, PAUSE_BUTTON = 18, SPEEDRUN = 19;
    /** Prochaine rareté jouée par « Écouter » : on passe de commun à légendaire, clic après clic. */
    private static int listened;
    private final GuiScreen parent;
    /** État affiché : les boutons sont reconstruits quand il change (code reçu, liaison terminée…). */
    private String shownState = "";
    private int codeY = -1;
    /** Pas vertical entre deux lignes de boutons, d'après la place disponible ({@link #layout}). */
    private int step = ROW;
    /** Lignes de texte du bas (statut, confidentialité) : masquées seulement quand les boutons ne tiennent pas autrement. */
    private boolean showStatus = true, showPrivacy = true;

    /**
     * Place {@code rows} lignes de boutons entre le texte du haut (jusqu'à y=43) et le bas de l'écran, au-dessus de
     * {@code lines} lignes de texte (2 : statut à {@code height - 58} et confidentialité ; 1 : confidentialité ; 0 :
     * « Terminé » seulement). Resserre le pas (22 → 20) et remonte la première ligne (50 → 46) au besoin : la fenêtre
     * par défaut du jeu (854x480, interface x2) ne fait que 240 de haut et les boutons passaient sous « Terminé ».
     * Renvoie le y de la première ligne et fixe {@link #step}, ou -1 si rien ne tient avec ces lignes de texte.
     */
    private int layout(int rows, int lines) {
        int bottom = height - (lines >= 2 ? 62 : lines == 1 ? 48 : 32);
        showStatus = lines >= 2;
        showPrivacy = lines >= 1;
        for (int s = ROW; s >= 20; s--) {
            for (int top : new int[] {50, 46}) {
                if (top + (rows - 1) * s + 20 <= bottom) {
                    step = s;
                    return top;
                }
            }
        }
        step = 20;
        return lines > 0 ? -1 : 46; // écran minuscule : au plus serré
    }

    public SettingsScreen(GuiScreen parent) {
        this.parent = parent;
        // Docker local a pu démarrer depuis le lancement du jeu.
        XPackCore core = Platform.core();
        if (core != null) core.refreshLocalServer();
    }

    private static String uuid() {
        return Platform.profileId();
    }

    private static String name() {
        return Minecraft.getMinecraft().getSession().getUsername();
    }

    /** Coupe le texte d'un bouton pour qu'il ne déborde pas (petits écrans, grandes polices). */
    private String fit(String text, int buttonWidth) {
        return font().getStringWidth(text) <= buttonWidth - 6 ? text : font().trimStringToWidth(text, buttonWidth - 6 - font().getStringWidth("…")) + "…";
    }

    private static String onOff(boolean on) {
        return I18n.format(on ? "options.on" : "options.off");
    }

    private static String listenLabel() {
        return Lang.tr("xpack.settings.listen", Lang.tr("xpack.rarity." + Platform.RARITIES.get(listened)));
    }

    @Override
    public void initGui() {
        buttonList.clear();
        XPackCore core = Platform.core();
        if (core == null) {
            buttonList.add(new GuiButton(DONE, width / 2 - 100, height / 2, 200, 20, I18n.format("gui.done")));
            return;
        }
        shownState = state(core);
        Config c = core.config();
        int x = width / 2 - 155;
        XPackCore.LinkState link = core.linkState();
        boolean codeShown = !core.isLinked(uuid()) && link != null && link.userCode() != null;
        int rows = 4 + (core.localServerFound() || c.usesLocalServer() ? 1 : 0) + (codeShown ? 3 : 1);
        boolean worldRows = core.inWorld();
        int all = rows + (worldRows ? 2 : 0);
        // D'abord la ligne de statut (le badge du menu pause la montre aussi), puis, pendant une liaison, « monde de
        // test » et support (ils reviennent une fois le compte lié), et en dernier le texte de confidentialité.
        int y = layout(all, 2);
        if (y < 0) y = layout(all, 1);
        if (y < 0 && worldRows && codeShown) {
            worldRows = false;
            y = layout(rows, 1);
        }
        if (y < 0) y = layout(rows + (worldRows ? 2 : 0), 0);
        buttonList.add(new GuiButton(SENDING, x, y, 200, 20, fit(Lang.tr("xpack.settings.sending") + ": " + onOff(Boolean.TRUE.equals(c.consented) && c.enabled), 200)));
        // « Speedrun… » à côté de « Envoi » (#47), comme les versions récentes.
        buttonList.add(new GuiButton(SPEEDRUN, x + 205, y, 105, 20, fit(Lang.tr("xpack.settings.speedrun"), 105)));
        y += step;
        buttonList.add(new GuiButton(TOASTS, x, y, 100, 20, fit(Lang.tr("xpack.settings.toasts") + ": " + onOff(c.toasts), 100)));
        // Toast d'essai : voir le dessin, les textes et le son d'un succès.
        buttonList.add(new GuiButton(PREVIEW, x + 105, y, 100, 20, fit(Lang.tr("xpack.settings.preview"), 100)));
        buttonList.add(new GuiButton(BADGE, x + 210, y, 100, 20, fit(Lang.tr("xpack.settings.badge") + ": " + onOff(c.badge), 100)));

        // Son des succès (#59) : choix du son, volume, et écoute d'une rareté à chaque clic.
        y += step;
        String sound = Platform.PRESETS.contains(c.sound) ? c.sound : "carillon";
        int volume = VOLUMES.contains(c.soundVolume) ? c.soundVolume : 80;
        buttonList.add(new GuiButton(SOUND, x, y, 120, 20, fit(Lang.tr("xpack.settings.sound") + ": " + Lang.tr("xpack.settings.sound." + sound), 120)));
        buttonList.add(new GuiButton(VOLUME, x + 130, y, 85, 20, fit(Lang.tr("xpack.settings.volume") + ": " + volume + " %", 85)));
        buttonList.add(new GuiButton(LISTEN, x + 225, y, 85, 20, fit(listenLabel(), 85)));

        // Toasts de succès : coin de l'écran et délai avant l'apparition (le bouton « Essai » les montre).
        y += step;
        buttonList.add(new GuiButton(POSITION, x, y, 150, 20, Lang.tr("xpack.settings.position") + ": " + Lang.tr("xpack.settings.position." + c.toastPosition(Platform.DEFAULT_TOAST_POSITION))));
        buttonList.add(new GuiButton(DELAY, x + 160, y, 150, 20, Lang.tr("xpack.settings.delay") + ": " + Lang.tr("xpack.settings.delay.value", c.toastDelay)));

        // Serveur de développement sur ce PC (Docker local) : proposé seulement s'il répond.
        if (core.localServerFound() || c.usesLocalServer()) {
            y += step;
            GuiButton server = new GuiButton(SERVER, x, y, 310, 20, Lang.tr(c.usesLocalServer() ? "xpack.settings.server.local" : "xpack.settings.server.online"));
            server.enabled = core.canSwitchServer();
            buttonList.add(server);
        }

        // Compte : lier / délier le compte Minecraft actuellement connecté.
        y += step;
        codeY = -1;
        if (core.isLinked(uuid())) {
            buttonList.add(new GuiButton(LINK, x, y, 310, 20, Fmt.RED + Lang.tr("xpack.settings.unlink", name())));
        } else if (link != null && link.userCode() != null) {
            buttonList.add(new GuiButton(OPEN_SITE, x, y, 150, 20, Lang.tr("xpack.settings.openSite")));
            buttonList.add(new GuiButton(COPY, x + 160, y, 150, 20, Lang.tr("xpack.settings.copyCode")));
            y += step;
            codeY = y + 6;
            y += step;
            buttonList.add(new GuiButton(CANCEL, x, y, 310, 20, I18n.format("gui.cancel")));
        } else {
            GuiButton start = new GuiButton(LINK, x, y, 310, 20, Lang.tr(link == null ? "xpack.settings.link" : link.failed() ? "xpack.settings.linkRetry" : "xpack.settings.linkWaiting"));
            start.enabled = link == null || link.failed();
            buttonList.add(start);
        }

        // Monde ouvert : le déclarer « monde de test » (rien n'est envoyé, rien n'est signalé), ou écrire au support.
        if (worldRows) {
            y += step;
            GuiButton practice = new GuiButton(PRACTICE, x, y, 310, 20, Lang.tr(core.isPracticeWorld() ? "xpack.settings.practiceOn" : "xpack.settings.practice"));
            practice.enabled = !core.isPracticeWorld();
            buttonList.add(practice);
            y += step;
            GuiButton support = new GuiButton(SUPPORT, x, y, 310, 20, Lang.tr("xpack.settings.support"));
            support.enabled = core.canContactSupport();
            buttonList.add(support);
        }
        // Dernière ligne : place du bloc XPack du menu pause (#78), à côté de « Terminé » (pas de ligne en plus : le plus
        // petit écran du jeu n'en a déjà plus de libre).
        buttonList.add(new GuiButton(PAUSE_BUTTON, x, height - 28, 150, 20, fit(Lang.tr("xpack.settings.pausebutton"), 150)));
        buttonList.add(new GuiButton(DONE, x + 160, height - 28, 150, 20, I18n.format("gui.done")));
    }

    private String state(XPackCore core) {
        XPackCore.LinkState l = core.linkState();
        return core.isLinked(uuid()) + "|" + (l == null ? "-" : l.userCode() + l.failed()) + "|" + core.inWorld() + core.isPracticeWorld() + "|" + core.localServerFound() + core.config().usesLocalServer();
    }

    @Override
    public void updateScreen() {
        XPackCore core = Platform.core();
        if (core != null && !state(core).equals(shownState)) initGui();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        XPackCore core = Platform.core();
        if (core == null || button.id == DONE) {
            mc.displayGuiScreen(parent);
            return;
        }
        Config c = core.config();
        XPackCore.LinkState link = core.linkState();
        switch (button.id) {
            case SENDING:
                boolean on = !(Boolean.TRUE.equals(c.consented) && c.enabled);
                // Couper l'envoi dans un monde comptabilisé est définitif pour ce monde : on demande d'abord.
                // Affiché tout de suite, pas par LegacyUi.ask : sa file ne passe qu'une fois tous les écrans fermés,
                // la question n'apparaissait qu'après la fermeture du menu.
                if (!on && core.sendingOffStopsWorld()) {
                    mc.displayGuiScreen(new PromptScreen(Lang.tr("xpack.settings.sendingOffTitle"), LegacyUi.text(Lang.tr("xpack.settings.sendingOffConfirm")),
                            I18n.format("gui.yes"), I18n.format("gui.no"), true, ok -> {
                                if (ok) {
                                    c.enabled = false;
                                    core.saveConfig();
                                }
                                mc.displayGuiScreen(this);
                            }));
                    return;
                }
                if (on) core.setConsent(true);
                c.enabled = on;
                core.saveConfig();
                break;
            case PREVIEW:
                core.previewToast(Lang.tr("xpack.toast.preview"));
                break;
            case TOASTS:
                c.toasts = !c.toasts;
                core.saveConfig();
                break;
            case BADGE:
                c.badge = !c.badge;
                core.saveConfig();
                break;
            case SOUND:
                c.sound = Platform.PRESETS.get((Math.max(0, Platform.PRESETS.indexOf(c.sound)) + 1) % Platform.PRESETS.size());
                core.saveConfig();
                break;
            case VOLUME:
                c.soundVolume = VOLUMES.get((Math.max(0, VOLUMES.indexOf(c.soundVolume)) + 1) % VOLUMES.size());
                core.saveConfig();
                break;
            case POSITION:
                c.toastPosition = Config.TOAST_POSITIONS.get((Config.TOAST_POSITIONS.indexOf(c.toastPosition(Platform.DEFAULT_TOAST_POSITION)) + 1) % Config.TOAST_POSITIONS.size());
                core.saveConfig();
                break;
            case DELAY:
                c.toastDelay = Config.TOAST_DELAYS.get((Math.max(0, Config.TOAST_DELAYS.indexOf(c.toastDelay)) + 1) % Config.TOAST_DELAYS.size());
                core.saveConfig();
                break;
            case LISTEN:
                Platform.resetCombo();
                Platform.playSound(c, Platform.RARITIES.get(listened));
                listened = (listened + 1) % Platform.RARITIES.size();
                break;
            case LINK:
                if (core.isLinked(uuid())) core.unlink(uuid());
                else core.startLinking(uuid(), name());
                break;
            case OPEN_SITE:
                if (link != null && link.url() != null) confirmOpenLink(link.url());
                break;
            case COPY:
                if (link != null && link.userCode() != null) setClipboardString(link.userCode());
                break;
            case CANCEL:
                core.cancelLinking();
                break;
            case PRACTICE:
                // Définitif pour ce monde : on demande d'abord, comme les versions récentes (ConfirmScreen).
                // Affiché tout de suite, pas par LegacyUi.ask (sa file attend que tous les écrans soient fermés).
                mc.displayGuiScreen(new PromptScreen(Lang.tr("xpack.settings.practiceConfirmTitle"), LegacyUi.text(Lang.tr("xpack.settings.practiceConfirm")),
                        I18n.format("gui.yes"), I18n.format("gui.no"), true, ok -> {
                            if (ok) core.markWorldPractice();
                            mc.displayGuiScreen(this);
                        }));
                return;
            case SPEEDRUN:
                mc.displayGuiScreen(new SpeedrunScreen(this));
                return;
            case PAUSE_BUTTON:
                mc.displayGuiScreen(new PauseButtonScreen(this));
                return;
            case SERVER:
                core.useLocalServer(!c.usesLocalServer());
                initGui();
                return;
            case SUPPORT:
                mc.displayGuiScreen(new SupportScreen(this));
                return;
            default:
                break;
        }
        initGui();
    }

    /** Demande confirmation avant d'ouvrir le lien (comme ConfirmLinkScreen en 1.20/1.21) : l'adresse vient de la configuration, pas de confiance. */
    private void confirmOpenLink(String url) {
        mc.displayGuiScreen(new PromptScreen(Lang.tr("xpack.link.confirm.title"),
                J8.listOf(new PromptScreen.Section(null, Lang.tr("xpack.link.confirm.body")), new PromptScreen.Section(null, Fmt.AQUA + url)),
                Lang.tr("xpack.link.confirm.open"), Lang.tr("xpack.link.confirm.cancel"), true, ok -> {
                    if (ok) openLink(url);
                    mc.displayGuiScreen(this);
                }));
    }

    /** Navigateur du système, par réflexion comme le jeu : java.awt peut manquer sur certaines installations. */
    private static void openLink(String url) {
        try {
            Class<?> desktop = Class.forName("java.awt.Desktop");
            Object d = desktop.getMethod("getDesktop").invoke(null);
            desktop.getMethod("browse", URI.class).invoke(d, new URI(url));
        } catch (Throwable ignored) {
            setClipboardString(url); // à défaut, le lien est copié
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(font(), Lang.tr("xpack.settings.title"), width / 2, 20, 0xFFFFFF);
        XPackCore core = Platform.core();
        if (core != null) {
            String linked = Lang.tr(core.isLinked(uuid()) ? "xpack.settings.linked" : "xpack.settings.unlinked", name());
            drawCenteredString(font(), Fmt.GRAY + linked, width / 2, 34, 0xAAAAAA);
            XPackCore.LinkState link = core.linkState();
            if (codeY >= 0 && link != null && link.userCode() != null) {
                drawCenteredString(font(), Fmt.GREEN + "" + Fmt.BOLD + Lang.tr("xpack.settings.code", link.userCode()), width / 2, codeY, 0xFFFFFF);
            }
            if (showStatus) drawCenteredString(font(), Fmt.GRAY + Lang.tr("xpack.badge." + core.status().name().toLowerCase(java.util.Locale.ROOT)), width / 2, height - 58, 0xAAAAAA);
            if (showPrivacy) drawCenteredString(font(), Fmt.DARK_GRAY + Lang.tr("xpack.settings.privacy"), width / 2, height - 44, 0x777777);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
