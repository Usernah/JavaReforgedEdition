package net.alnv.javareforged.LocalPLayerAPI.context;

import javax.annotation.Nullable;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;

public interface MinecraftHostBridge {
    ClientHostRuntime tsw$getClientHostRuntime();

    void tsw$setVanillaRenderState(
        @Nullable Gui gui,
        @Nullable GameRenderer gameRenderer,
        @Nullable LevelRenderer levelRenderer,
        @Nullable ParticleEngine particleEngine
    );
}
