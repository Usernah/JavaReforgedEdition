package net.alnv.javareforged.API.components.interfaces;

import net.alnv.javareforged.API.components.widgets.Slider;
import net.alnv.javareforged.API.render.SliderSoundEvent;
import net.minecraft.client.sounds.SoundManager;

@FunctionalInterface
public interface ISliderSoundHandler {
    void playSound(SoundManager handler, Slider<?> slider, SliderSoundEvent event);
}