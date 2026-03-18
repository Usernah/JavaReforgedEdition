package net.alnv.javareforged.client.components.SoundLayers;

import net.alnv.javareforged.API.components.interfaces.ISliderSoundHandler;
import net.alnv.javareforged.API.components.interfaces.IWidgetSoundHandler;
import net.alnv.javareforged.registry.ModSounds;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class Button_Sounds {

    public static final IWidgetSoundHandler STANDARD = (handler, widget, event) -> {
        switch (event) {
            case HOVER -> {
                if (widget.active) {
                    play(handler, ModSounds.UI_HOVER.get());
                }
            }
            case PRESS -> {
                SoundEvent sonido = widget.active ? ModSounds.UI_CLICK.get() : ModSounds.UI_BLOCK.get();
                play(handler, sonido);
            }
        }
    };

    public static final ISliderSoundHandler SLIDER_STANDARD = (handler, slider, event) -> {
        switch (event) {
            case HOVER -> {
                if (slider.active) {
                    play(handler, ModSounds.UI_HOVER.get());
                }
            }
            case PRESS -> {
                SoundEvent sonido = slider.active ? ModSounds.UI_CLICK.get() : ModSounds.UI_BLOCK.get();
                play(handler, sonido);
            }
            case SLIDE -> {
                if (slider.active) {
                    play(handler, ModSounds.UI_CHAR.get(), 0.7f, 1.2f);
                }
            }
        }
    };

    private static void play(SoundManager handler, SoundEvent sound) {
        play(handler, sound, 1.0f, 1.0f);
    }

    private static void play(SoundManager handler, SoundEvent sound, float volume, float pitch) {
        handler.play(new SimpleSoundInstance(
                sound.getLocation(),
                SoundSource.MASTER,
                volume,
                pitch,
                RandomSource.create(),
                false,
                0,
                SoundInstance.Attenuation.NONE,
                0.0, 0.0, 0.0,
                true
        ));
    }
}
