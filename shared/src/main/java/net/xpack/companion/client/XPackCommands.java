package net.xpack.companion.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Commandes /xpack : déclarées dans l'arbre du client pour les suggestions du chat, exécutées par
 * {@link XPackClient#handleLocalCommand} (jamais envoyées au serveur).
 */
public final class XPackCommands {
    /** Sous-commandes, dans l'ordre de l'aide. Leur description est la clé {@code xpack.command.<nom>}. */
    static final List<String> SUBCOMMANDS = net.xpack.companion.core.J8.listOf("settings", "toast", "team", "check", "diagnostic", "support", "speedrun", "help");

    private XPackCommands() {}

    /**
     * Ajoute /xpack à l'arbre de commandes du client. Générique : le type des sources de suggestion a changé
     * ({@code SharedSuggestionProvider}, absent de la 26.4), et seules ces commandes vides y sont déclarées.
     */
    public static <S> void register(CommandDispatcher<S> dispatcher) {
        // executes(…) ne sert qu'à l'analyse du chat (sinon « commande incomplète » en rouge).
        LiteralArgumentBuilder<S> root = LiteralArgumentBuilder.<S>literal("xpack").executes(c -> 0);
        for (String sub : SUBCOMMANDS) root.then(LiteralArgumentBuilder.<S>literal(sub).executes(c -> 0));
        dispatcher.register(root);
    }

    /** Une ligne par commande, cliquable (la commande s'écrit dans le chat) avec sa description. */
    static void help() {
        MinecraftUi.say(Texts.tr("xpack.command.help.title"));
        for (String sub : SUBCOMMANDS) {
            String command = "/xpack " + sub;
            Component line = Game.literal("  " + command).withStyle(s -> Versioned.hoverText(Versioned.clickSuggestCommand(s.withColor(ChatFormatting.AQUA), command),
                            Texts.tr("xpack.command.click")))
                    .append(Game.literal(" — ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Texts.tr("xpack.command." + sub).withStyle(ChatFormatting.GRAY));
            MinecraftUi.line(line);
        }
    }
}
