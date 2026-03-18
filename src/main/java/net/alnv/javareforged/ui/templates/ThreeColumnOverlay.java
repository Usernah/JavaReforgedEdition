package net.alnv.javareforged.ui.templates;

import net.alnv.javareforged.client.components.UIComponents;
import net.alnv.javareforged.registry.ModSounds;
import net.alnv.javareforged.ui.TransitionType;
import net.alnv.javareforged.ui.UILayout;
import net.alnv.javareforged.ui.UIOverlay;
import net.alnv.javareforged.API.components.widgets.ContainerWidget;
import net.alnv.javareforged.API.render.Draw;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.API.utils.EffectManager;
import net.alnv.javareforged.API.utils.PostEffectBuilder.PostEffectBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import static net.alnv.javareforged.client.components.SamplesLayers.Button_Layer.MI_FUENTE_TEN;

public abstract class ThreeColumnOverlay extends UIOverlay {

    private static final EffectManager blurEffect = new EffectManager("overlay_blur");

    protected static final int COL_HEIGHT = 534 / 2;
    protected static final int COL_PADDING = 35 / 2;
    protected static final int Y_PADDING = 95 / 2;
    protected static final int BTN_SPACING = 15 / 2;
    protected static final int BTN_SPACING_2 = 24 / 2;

    public ThreeColumnOverlay(@Nullable UILayout parentLayout) {
        super(parentLayout);
        this.transitionType = TransitionType.SLIDE_UP;
        this.animationDuration = 150;
    }

    @Override
    protected void initLayout() {
        if (!blurEffect.isActive()) {
            blurEffect.loadEffects(PostEffectBuilder.create().addBlur(10.0F).build());
        }
        blurEffect.resize(width, height);

        int totalWidth = (UIComponents.COL_WIDTH * 3) + (COL_PADDING * 2);
        int startX = (this.width - totalWidth) / 2;
        int startY = (this.height - COL_HEIGHT) / 2;

        ContainerWidget leftCol = new ContainerWidget.Builder(startX, startY, UIComponents.COL_WIDTH, COL_HEIGHT).build();
        populateLeftColumn(leftCol);
        this.addWidget(leftCol);

        int centerX = startX + UIComponents.COL_WIDTH + COL_PADDING;
        ContainerWidget centerCol = new ContainerWidget.Builder(centerX, startY, UIComponents.COL_WIDTH, COL_HEIGHT).build();
        populateCenterColumn(centerCol);
        this.addWidget(centerCol);

        int rightX = centerX + UIComponents.COL_WIDTH + COL_PADDING;
        ContainerWidget rightCol = new ContainerWidget.Builder(rightX, startY, UIComponents.COL_WIDTH, COL_HEIGHT).build();
        populateRightColumn(rightCol);
        this.addWidget(rightCol);
    }

    protected abstract void populateLeftColumn(ContainerWidget container);
    protected abstract void populateCenterColumn(ContainerWidget container);
    protected abstract void populateRightColumn(ContainerWidget container);
    protected abstract Component getTitle();

    @Override
    protected void renderForeground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // El título se mueve con la animación
        Draw.text(getTitle(), (74 / 2), (24 / 2)).scale(2.0F).shadow(false).font(MI_FUENTE_TEN).align(Render.TextAlign.LEFT).draw(gui);
    }

    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Usamos la propiedad centralizada de UILayout
        float bgAlpha = this.keepBackground ? 1.0f : this.transitionProgress;

        if (bgAlpha > 0.01f) {
            blurEffect.resize(width, height);
            blurEffect.process(gui, partialTick);
            int alpha = (int)(bgAlpha * 180);
            gui.fill(0, 0, width, height, (alpha << 24) | 0x000000);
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

    @Override
    public void returnToParent() {
        super.returnToParent();
    }
}
