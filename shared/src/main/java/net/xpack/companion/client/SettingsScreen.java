package net.xpack.companion.client;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.User;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.xpack.companion.core.Config;
import net.xpack.companion.core.XPackCore;

/**
 * Réglages du mod (#40). Ouvert par le bouton ⚙ du menu pause, par Mod Menu (Fabric) ou par la
 * liste des mods (NeoForge). Envoi des données, toasts, badge, liaison du compte Minecraft en
 * cours (aussi depuis le menu principal) et « monde de test » pour le monde ouvert.
 */
public final class SettingsScreen extends XScreen {
    /** Hauteur d'une ligne : 8 lignes au plus tiennent au-dessus du texte du bas en échelle d'interface 4 (1080p). */
    private static final int ROW = 22;
    private static final List<Integer> VOLUMES = net.xpack.companion.core.J8.listOf(0, 20, 40, 60, 80, 100);
    private final Screen parent;
    /** État affiché : les boutons sont reconstruits quand il change (code reçu, liaison terminée…). */
    private String shownState = "";
    private int codeY = -1;

    public SettingsScreen(Screen parent) {
        super(Texts.tr("xpack.settings.title"));
        this.parent = parent;
        // Docker local a pu démarrer depuis le lancement du jeu.
        XPackCore core = XPackClient.core();
        if (core != null) core.refreshLocalServer();
    }

    @Override
    protected void init() {
        XPackCore core = XPackClient.core();
        if (core == null) {
            addRenderableWidget(Widgets.button(Game.translatableKey("gui.done"), b -> onClose(), width / 2 - 100, height / 2, 200, 20));
            return;
        }
        shownState = state(core);
        Config c = core.config();
        User user = minecraft.getUser();
        String uuid = Compat.userUuid(minecraft);
        int x = width / 2 - 155;
        int y = 50;
        addRenderableWidget(Widgets.onOff(Boolean.TRUE.equals(c.consented) && c.enabled,
                x, y, 175, 20, Texts.tr("xpack.settings.sending"), v -> {
                    if (v) core.setConsent(true);
                    c.enabled = v;
                    core.saveConfig();
                }));
        // Touche de l'alerte de détection (K par défaut ; vide = aucune). Un clic, puis la touche voulue.
        supportKeyButton = addRenderableWidget(Widgets.button(supportKeyLabel(c), b -> {
            capturingSupportKey = true;
            b.setMessage(supportKeyLabel(c));
        }, x + 180, y, 130, 20, Texts.tr("xpack.settings.supportKey.hint")));
        y += ROW;
        addRenderableWidget(Widgets.onOff(c.toasts, x, y, 100, 20, Texts.tr("xpack.settings.toasts"), v -> {
            c.toasts = v;
            core.saveConfig();
        }));
        // Toast d'essai : voir le dessin, les textes et le son d'un succès.
        addRenderableWidget(Widgets.button(Texts.tr("xpack.settings.preview"), b -> core.previewToast(Texts.tr("xpack.toast.preview").getString()), x + 105, y, 100, 20));
        addRenderableWidget(Widgets.onOff(c.badge, x + 210, y, 100, 20, Texts.tr("xpack.settings.badge"), v -> {
            c.badge = v;
            core.saveConfig();
        }));

        // Son des succès (#59) : choix du son, volume, et écoute d'une rareté à chaque clic.
        y += ROW;
        addRenderableWidget(Widgets.<String>cycle(XPackSounds.PRESETS, XPackSounds.PRESETS.contains(c.sound) ? c.sound : "carillon", p -> Texts.tr("xpack.settings.sound." + p),
                x, y, 120, 20, Texts.tr("xpack.settings.sound"), v -> {
                    c.sound = v;
                    core.saveConfig();
                }));
        addRenderableWidget(Widgets.<Integer>cycle(VOLUMES, VOLUMES.contains(c.soundVolume) ? c.soundVolume : 80, v -> Game.literal(v + " %"),
                x + 130, y, 85, 20, Texts.tr("xpack.settings.volume"), v -> {
                    c.soundVolume = v;
                    core.saveConfig();
                }));
        addRenderableWidget(Widgets.button(listenLabel(), b -> {
            XPackSounds.resetCombo();
            XPackSounds.play(c, XPackSounds.RARITIES.get(listened));
            listened = (listened + 1) % XPackSounds.RARITIES.size();
            b.setMessage(listenLabel());
        }, x + 225, y, 85, 20));

        // Toasts de succès : coin de l'écran et délai avant l'apparition (le bouton « Essai » les montre).
        y += ROW;
        addRenderableWidget(Widgets.<String>cycle(Config.TOAST_POSITIONS, c.toastPosition("top_right"), p -> Texts.tr("xpack.settings.position." + p),
                x, y, 150, 20, Texts.tr("xpack.settings.position"), v -> {
                    c.toastPosition = v;
                    core.saveConfig();
                }));
        addRenderableWidget(Widgets.<Integer>cycle(Config.TOAST_DELAYS, Config.TOAST_DELAYS.contains(c.toastDelay) ? c.toastDelay : 0, s -> Texts.tr("xpack.settings.delay.value", s),
                x + 160, y, 150, 20, Texts.tr("xpack.settings.delay"), v -> {
                    c.toastDelay = v;
                    core.saveConfig();
                }));

        // Serveur de développement sur ce PC (Docker local) : proposé seulement s'il répond.
        if (core.localServerFound() || c.usesLocalServer()) {
            y += ROW;
            Button server = Widgets.button(Texts.tr(c.usesLocalServer() ? "xpack.settings.server.local" : "xpack.settings.server.online"), b -> {
                core.useLocalServer(!c.usesLocalServer());
                rebuildWidgets();
            }, x, y, 310, 20, core.canSwitchServer() ? null : Texts.tr("xpack.settings.server.inWorld"));
            server.active = core.canSwitchServer();
            addRenderableWidget(server);
        }

        // Compte : lier / délier le compte Minecraft actuellement connecté.
        y += ROW;
        XPackCore.LinkState link = core.linkState();
        codeY = -1;
        if (core.isLinked(uuid)) {
            addRenderableWidget(Widgets.button(Texts.tr("xpack.settings.unlink", user.getName()).withStyle(ChatFormatting.RED), b -> {
                core.unlink(uuid);
                rebuildWidgets();
            }, x, y, 310, 20));
        } else if (link != null && link.userCode() != null) {
            addRenderableWidget(Widgets.button(Texts.tr("xpack.settings.openSite"), b -> Compat.openLink(this, link.url()), x, y, 150, 20));
            addRenderableWidget(Widgets.button(Texts.tr("xpack.settings.copyCode"), b -> minecraft.keyboardHandler.setClipboard(link.userCode()), x + 160, y, 150, 20));
            y += ROW;
            codeY = y + 6;
            y += ROW;
            addRenderableWidget(Widgets.button(Game.translatableKey("gui.cancel"), b -> {
                core.cancelLinking();
                rebuildWidgets();
            }, x, y, 310, 20));
        } else {
            Button start = Widgets.button(Texts.tr(link == null ? "xpack.settings.link" : link.failed() ? "xpack.settings.linkRetry" : "xpack.settings.linkWaiting"), b -> {
                core.startLinking(uuid, user.getName());
                rebuildWidgets();
            }, x, y, 310, 20);
            start.active = link == null || link.failed();
            addRenderableWidget(start);
        }

        // Monde ouvert : le déclarer « monde de test » (rien n'est envoyé, rien n'est signalé).
        if (core.inWorld()) {
            y += ROW;
            Button practice = Widgets.button(Texts.tr(core.isPracticeWorld() ? "xpack.settings.practiceOn" : "xpack.settings.practice"), b ->
                    minecraft.setScreen(new ConfirmScreen(ok -> {
                        if (ok) core.markWorldPractice();
                        minecraft.setScreen(this);
                    }, Texts.tr("xpack.settings.practiceConfirmTitle"), Texts.tr("xpack.settings.practiceConfirm"))), x, y, 310, 20);
            practice.active = !core.isPracticeWorld();
            addRenderableWidget(practice);
            y += ROW;
            Button support = Widgets.button(Texts.tr("xpack.settings.support"), b -> minecraft.setScreen(new SupportScreen(this)), x, y, 310, 20);
            support.active = core.canContactSupport();
            addRenderableWidget(support);
        }
        addRenderableWidget(Widgets.button(Texts.tr("xpack.settings.speedrun"), b -> minecraft.setScreen(new SpeedrunScreen(this)), width / 2 - 155, height - 28, 150, 20));
        addRenderableWidget(Widgets.button(Game.translatableKey("gui.done"), b -> onClose(), width / 2 + 5, height - 28, 150, 20));
    }

    private Button supportKeyButton;
    private boolean capturingSupportKey;

    private Component supportKeyLabel(Config c) {
        String shown = capturingSupportKey ? Texts.tr("xpack.settings.supportKey.press").getString()
                : c.supportKey != null && c.supportKey.trim().isEmpty() ? Texts.tr("xpack.settings.supportKey.none").getString()
                : XPackClient.supportKeyName();
        return Texts.tr("xpack.settings.supportKey", shown);
    }

    /** Capture de la touche de l'alerte : Échap annule, Suppr ou Retour arrière = aucune touche. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        XPackCore core = XPackClient.core();
        if (capturingSupportKey && core != null) {
            if (keyCode != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
                boolean none = keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
                core.config().supportKey = none ? "" : com.mojang.blaze3d.platform.InputConstants.getKey(keyCode, scanCode).getName();
                core.saveConfig();
            }
            capturingSupportKey = false;
            if (supportKeyButton != null) supportKeyButton.setMessage(supportKeyLabel(core.config()));
            return true; // Échap annule le réglage sans fermer l'écran
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Prochaine rareté jouée par « Écouter » : on passe de commun à légendaire, clic après clic. */
    private static int listened;

    private static Component listenLabel() {
        return Texts.tr("xpack.settings.listen", Texts.tr("xpack.rarity." + XPackSounds.RARITIES.get(listened)));
    }

    private String state(XPackCore core) {
        XPackCore.LinkState l = core.linkState();
        return core.isLinked(Compat.userUuid(minecraft)) + "|" + (l == null ? "-" : l.userCode() + l.failed())
                + "|" + core.inWorld() + core.isPracticeWorld() + "|" + core.localServerFound() + core.config().usesLocalServer();
    }

    @Override
    public void tick() {
        XPackCore core = XPackClient.core();
        if (core != null && !state(core).equals(shownState)) rebuildWidgets();
    }

    @Override
    public void render(Gfx g, int mouseX, int mouseY, float partialTick) {
        background(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        g.centered(font, title, width / 2, 20, 0xFFFFFF);
        XPackCore core = XPackClient.core();
        if (core == null) return;
        String name = minecraft.getUser().getName();
        Component linked = core.isLinked(Compat.userUuid(minecraft))
                ? Texts.tr("xpack.settings.linked", name)
                : Texts.tr("xpack.settings.unlinked", name);
        g.centered(font, linked.copy().withStyle(ChatFormatting.GRAY), width / 2, 34, 0xAAAAAA);
        XPackCore.LinkState link = core.linkState();
        if (codeY >= 0 && link != null && link.userCode() != null) {
            Component code = Texts.tr("xpack.settings.code", link.userCode()).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
            g.centered(font, code, width / 2, codeY, 0xFFFFFF);
        }
        g.centered(font, Texts.tr("xpack.settings.privacy").withStyle(ChatFormatting.DARK_GRAY), width / 2, height - 44, 0x777777);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
