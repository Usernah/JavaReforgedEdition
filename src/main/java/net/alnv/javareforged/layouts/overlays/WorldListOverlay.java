package net.alnv.javareforged.layouts.overlays;

import net.alnv.javareforged.client.components.WorldList;
import net.alnv.javareforged.registry.ModSounds;
import net.alnv.javareforged.ui.TransitionType;
import net.alnv.javareforged.ui.UILayout;
import net.alnv.javareforged.ui.UIOverlay;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.API.utils.EffectManager;
import net.alnv.javareforged.API.utils.PostEffectBuilder.PostEffectBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public class WorldListOverlay extends UIOverlay {

    // 🎬 FIX: Declaramos el Blur Effect aquí también
    private static final EffectManager blurEffect = new EffectManager("worldlist_blur");

    public WorldListOverlay(@Nullable UILayout parentLayout) {
        super(parentLayout);
        this.transitionType = TransitionType.SLIDE_UP;
        this.animationDuration = 150;
    }

    @Override
    protected void initLayout() {
        // Inicializamos el Blur
        if (!blurEffect.isActive()) {
            blurEffect.loadEffects(PostEffectBuilder.create().addBlur(10.0F).build());
        }
        blurEffect.resize(width, height);

        int x = 59 / 2;
        int y = 72 / 2;

        WorldList worldList = new WorldList(x, y, this);
        worldList.populateDefault();

        this.addWidget(worldList.getWidget());
    }

    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // 🎬 FIX: Ahora sí difuminamos el fondo igual que en ThreeColumnOverlay
        if (this.transitionProgress > 0.01f) {
            blurEffect.resize(width, height);
            blurEffect.process(gui, partialTick);
            int alpha = (int)(this.transitionProgress * 180);
            Render.Fill(gui, 0, 0, this.width, this.height, (10) | 0x000000);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (isAnimating()) return false;

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.UI_BACK.get(), 1.0F));
            this.startExit(this::returnToParent);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
