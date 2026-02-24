package net.alnv.javareforged.ui.templates;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.javareforged.components.UIComponents;
import net.alnv.javareforged.registry.ModSounds;
import net.alnv.javareforged.ui.TransitionType;
import net.alnv.javareforged.ui.UIOverlay;
import net.alnv.reforgedapi.API.components.widgets.ContainerWidget;
import net.alnv.reforgedapi.API.render.Draw;
import net.alnv.reforgedapi.API.render.Render;
import net.alnv.reforgedapi.API.utils.EffectManager;
import net.alnv.reforgedapi.API.utils.PostEffectBuilder.PostEffectBuilder;
import net.alnv.reforgedapi.API.utils.WidgetAnimator;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import static net.alnv.javareforged.components.SamplesLayers.Button_Layer.MI_FUENTE_TEN;

public abstract class ThreeColumnOverlay extends UIOverlay {

    private static final EffectManager blurEffect = new EffectManager("overlay_blur");
    private float targetProgress = 1.0f;
    private long animationStartTime = 0;
    
    protected boolean disableBackgroundFade = false;

    protected static final int COL_HEIGHT = 480 / 2;
    protected static final int COL_PADDING = 31;
    protected static final int Y_PADDING = 86 / 2;
    protected static final int BTN_SPACING = 36 / 4;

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

    private boolean isAnimating() {
        return (Util.getMillis() - animationStartTime) < animationDuration;
    }

    @Override
    public void onOpen() {
        WidgetAnimator.animate(this, 0.0f, 0);
        this.targetProgress = 1.0f;
        this.animationStartTime = Util.getMillis();
    }

    @Override
    public void startExit(Runnable onFinished) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.UI_BACK.get(), 1.0F));

        this.targetProgress = 2.0f;
        this.animationStartTime = Util.getMillis();
        
        new Thread(() -> {
            try { Thread.sleep(animationDuration); } catch (InterruptedException ignored) {}
            Minecraft.getInstance().execute(onFinished);
        }).start();
    }
    
    public ThreeColumnOverlay setDisableBackgroundFade(boolean disable) {
        this.disableBackgroundFade = disable;
        return this;
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        float progress = WidgetAnimator.animate(this, this.targetProgress, animationDuration);
        
        float contentAlpha = (progress <= 1.0f) ? progress : (2.0f - progress);
        contentAlpha = Mth.clamp(contentAlpha, 0.0f, 1.0f);
        
        float bgAlpha = disableBackgroundFade ? 1.0f : contentAlpha;

        if (bgAlpha > 0.01f) {
            blurEffect.resize(width, height);
            blurEffect.process(partialTick);
            int alpha = (int)(bgAlpha * 180);
            gui.fill(0, 0, width, height, (alpha << 24) | 0x000000);
        }

        // FIX: Reducir el desplazamiento al 15% de la altura para una animación más sutil
        float yOffset = (1.0f - progress) * (height * 0.15f);
        
        gui.pose().pushPose();
        gui.pose().translate(0, yOffset, 0);
        
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, contentAlpha);

        for (var widget : widgets) {
            int renderMouseX = isAnimating() ? -1 : mouseX;
            int renderMouseY = isAnimating() ? -1 : (int)(mouseY - yOffset);
            widget.render(gui, renderMouseX, renderMouseY, partialTick);
        }

        Draw.text(getTitle(), (74 / 2), (24 / 2)).scale(2.0F).shadow(false).font(MI_FUENTE_TEN).align(Render.TextAlign.LEFT).draw(gui);
        
        gui.flush();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        gui.pose().popPose();
    }
    
    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isAnimating()) return false;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (isAnimating()) return false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isAnimating()) return false;
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (isAnimating()) return false;

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.startExit(() -> {
                onCloseOverlay();
            });
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    protected abstract void onCloseOverlay();
}