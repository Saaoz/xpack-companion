package net.xpack.companion.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.xpack.companion.core.XPackCore;

/**
 * Contacter le support depuis le jeu (contestation d'une détection). Le joueur voit exactement ce
 * qui part — détections, modpack, versions, nombre de mods — et ajoute un message. La réponse
 * arrive par e-mail, à l'adresse de son compte XPack.
 */
public final class SupportScreen extends XScreen {
    private static final int MAX_MESSAGE = 2000;
    private final Screen parent;
    private AbstractWidget message;
    private String draft = "";
    /** null : pas encore envoyé ; sinon clé du résultat affiché. */
    private String result;
    /** Minutes avant de pouvoir renvoyer une demande quand la limite horaire est atteinte (0 = inconnu). */
    private int retryMinutes;
    private boolean sending;

    public SupportScreen(Screen parent) {
        super(Texts.tr("xpack.support.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        XPackCore core = XPackClient.core();
        int x = width / 2 - 155;
        if (core == null || !core.canContactSupport()) {
            addRenderableWidget(Widgets.button(Texts.tr("xpack.settings.open"), b -> Screens.set(minecraft, new SettingsScreen(this)), x, height / 2 + 10, 150, 20));
            addRenderableWidget(Widgets.button(Game.translatableKey("gui.done"), b -> onClose(), x + 160, height / 2 + 10, 150, 20));
            return;
        }
        int boxY = 40 + summary(core).size() * 10 + 8;
        message = Widgets.multiLine(font, x, boxY, 310, 60, Texts.tr("xpack.support.placeholder"), MAX_MESSAGE, draft, v -> draft = v);
        addRenderableWidget(message);
        Button send = Widgets.button(Texts.tr(sending ? "xpack.support.sending" : "xpack.support.send"), b -> send(core), x, boxY + 68, 150, 20);
        send.active = canSend();
        addRenderableWidget(send);
        addRenderableWidget(Widgets.button(Game.translatableKey("gui.done"), b -> onClose(), x + 160, boxY + 68, 150, 20));
    }

    private boolean canSend() {
        return !sending && !"xpack.support.sent".equals(result) && !"xpack.support.receivedNoMail".equals(result);
    }

    private void send(XPackCore core) {
        sending = true;
        rebuildWidgets();
        core.sendSupportDetailed(draft, outcome -> {
            sending = false;
            retryMinutes = core.supportRetryMinutes();
            result = outcome == XPackCore.SupportOutcome.SENT ? "xpack.support.sent" : outcome == XPackCore.SupportOutcome.RECEIVED_NO_MAIL ? "xpack.support.receivedNoMail"
                    : outcome == XPackCore.SupportOutcome.RATE_LIMITED ? (retryMinutes > 0 ? "xpack.support.limited" : "xpack.support.limitedNoTime") : "xpack.support.failed";
            rebuildWidgets();
        });
    }

    /** Test en jeu (SmokeTest, #54) : comme un clic sur « Envoyer », si le bouton est actif. Faux sinon. */
    boolean sendForTest(String text) {
        XPackCore core = XPackClient.core();
        if (core == null || !core.canContactSupport() || !canSend()) return false;
        draft = text;
        send(core);
        return true;
    }

    /** Test en jeu : clé du résultat affiché (null tant que la réponse n'est pas arrivée) et minutes avant de réessayer. */
    String resultForTest() {
        return result;
    }

    int retryMinutesForTest() {
        return retryMinutes;
    }

    /** Ce qui sera envoyé, en clair. */
    private List<Component> summary(XPackCore core) {
        JsonObject r = core.supportReport();
        List<Component> lines = new ArrayList<>();
        lines.add(Texts.tr("xpack.support.sentTitle").withStyle(ChatFormatting.GRAY));
        for (JsonElement d : r.getAsJsonArray("detections")) {
            JsonObject o = d.getAsJsonObject();
            String detail = o.has("detail") ? " (" + o.get("detail").getAsString() + ")" : "";
            lines.add(Game.literal("• " + o.get("reason").getAsString() + detail).withStyle(ChatFormatting.WHITE));
        }
        JsonObject m = r.has("modpack") ? r.getAsJsonObject("modpack") : new JsonObject();
        String pack = m.has("name") ? m.get("name").getAsString() : m.has("source") ? m.get("source").getAsString() : "?";
        lines.add(Texts.tr("xpack.support.context", pack, r.getAsJsonArray("mods").size()).withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    @Override
    public void render(Gfx g, int mouseX, int mouseY, float partialTick) {
        background(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        g.centered(font, title, width / 2, 15, 0xFFFFFF);
        XPackCore core = XPackClient.core();
        if (core == null || !core.canContactSupport()) {
            g.centered(font, Texts.tr("xpack.support.needLink"), width / 2, height / 2 - 10, 0xFFD24A);
            return;
        }
        int y = 40;
        for (Component line : summary(core)) {
            g.text(font, line, width / 2 - 155, y, 0xFFFFFF);
            y += 10;
        }
        if (result != null) {
            int color = result.equals("xpack.support.sent") ? 0x55FF55 : result.equals("xpack.support.receivedNoMail") ? 0xFFFF55 : 0xFF5555;
            g.centered(font, Texts.tr(result, retryMinutes), width / 2, Widgets.y(message) + 94, color);
        }
    }

    @Override
    public void onClose() {
        Screens.set(minecraft, parent);
    }
}
