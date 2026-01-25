package net.alnv.javareforged.components.SoundLayers;

import net.alnv.javareforged.registry.ModSounds;
import net.alnv.reforgedapi.API.render.IWidgetSoundHandler;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class Button_Sounds {

    public static final IWidgetSoundHandler STANDARD = (handler, widget, event) -> {
        switch (event) {
            case HOVER -> play(handler, ModSounds.UI_HOVER.get());
            case PRESS -> play(handler, ModSounds.UI_CLICK.get());
            // case RELEASE -> ... (opcional)
        }
    };

    private static void play(SoundManager handler, SoundEvent sound) {
        handler.play(new SimpleSoundInstance(
                sound.getLocation(),
                SoundSource.MASTER,
                1.0F, // Volumen 100%
                1.0F, // Pitch Normal
                RandomSource.create(),
                false,
                0,
                SoundInstance.Attenuation.NONE,
                0.0, 0.0, 0.0,
                true
        ));
    }
}
