package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Sons d'interface joués par {@link XPackSounds}. Jusqu'à la 26.3, un {@code SoundEvent} se joue tel quel ;
 * en 26.4 le jeu ne prend plus qu'un {@code Holder<SoundEvent>} (version dans shared/src/mc2604). Charnière
 * facultative : une couche qui n'en a pas besoin ne la remplace pas.
 */
final class UiSounds {
    private UiSounds() {}

    /** Son du toast « défi accompli ». */
    static SoundEvent challengeComplete() {
        return SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
    }

    static void play(Minecraft mc, SoundEvent sound, float pitch, float volume) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }
}
