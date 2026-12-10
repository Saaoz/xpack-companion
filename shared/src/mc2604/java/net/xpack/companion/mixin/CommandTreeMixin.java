package net.xpack.companion.mixin;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.xpack.companion.client.XPackCommands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Suggestions du chat, version 26.4 : l'arbre de commandes reçu du serveur n'est plus rangé dans
 * {@code ClientPacketListener} mais converti en {@code SuggestionBox} par {@code SuggestionBox.fromPacket}
 * (appelé par {@code ClientCommonPacketListenerImpl.handleCommands}, sur le thread client ; jamais par le
 * serveur). On ajoute /xpack à l'arbre de la boîte ainsi créée, sans rien envoyer au serveur. Le mixin hérite
 * de {@code CommandBox} pour lire son champ protégé {@code dispatcher}. Voir le même fichier de shared/src/main.
 */
@Mixin(SuggestionBox.class)
public abstract class CommandTreeMixin extends CommandBox<SuggestionContext> {
    protected CommandTreeMixin(CommandDispatcher<SuggestionContext> dispatcher) {
        super(dispatcher);
    }

    @Inject(method = "fromPacket", at = @At("RETURN"))
    private static void xpack$addCommands(ClientboundCommandsPacket packet, CallbackInfoReturnable<SuggestionBox> cir) {
        SuggestionBox box = cir.getReturnValue();
        if (box != null) XPackCommands.register(((CommandTreeMixin) (Object) box).dispatcher);
    }
}
