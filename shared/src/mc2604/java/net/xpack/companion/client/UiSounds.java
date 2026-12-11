package net.xpack.companion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Sons d'interface, version 26.4 : {@code SimpleSoundInstance.forUI} ne prend plus qu'un {@code Holder<SoundEvent>}
 * et {@code UI_TOAST_CHALLENGE_COMPLETE} en est un. Voir le {@code UiSounds} de shared/src/main.
 */
final class UiSounds {
    private UiSounds() {}

    /** Son du toast « défi accompli ». */
    static SoundEvent challengeComplete() {
        return SoundEvents.UI_TOAST_CHALLENGE_COMPLETE.value();
    }

    static void play(Minecraft mc, SoundEvent sound, float pitch, float volume) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(sound), pitch, volume));
    }
}
