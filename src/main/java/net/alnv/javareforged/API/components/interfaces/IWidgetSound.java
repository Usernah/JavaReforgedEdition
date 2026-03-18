package net.alnv.javareforged.API.components.interfaces;

import net.alnv.javareforged.API.components.widgets.Button;
import net.minecraft.client.sounds.SoundManager;

@FunctionalInterface
public interface IWidgetSound {
    void play(SoundManager handler, Button button);
}
