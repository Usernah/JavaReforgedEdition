package net.alnv.javareforged.API.components.widgets;

import net.alnv.javareforged.API.components.interfaces.IEffectControl;
import net.alnv.javareforged.API.components.interfaces.IWidgetSoundHandler;
import net.alnv.javareforged.ui.navigation.UiAction;
import net.alnv.javareforged.ui.navigation.UiActionHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public abstract class JavaBaseWidget extends AbstractWidget implements IEffectControl, UiActionHandler {

    protected boolean hasEffect = false;
    private boolean pressed = false;
    private boolean wasClicked = false;

    protected IWidgetSoundHandler soundHandler;
    private boolean wasHovered = false;

    private final int baseX;
    private final int baseY;
    private final int baseWidth;
    private final int baseHeight;
    private float animProgress = 0.0f;

    public JavaBaseWidget(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
        this.baseX = x;
        this.baseY = y;
        this.baseWidth = width;
        this.baseHeight = height;
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (this.active && this.visible) {
            boolean isHoveredNow = this.isHoveredOrFocused();
            if (isHoveredNow && !wasHovered) {
                if (soundHandler != null) {
                    soundHandler.handle(Minecraft.getInstance().getSoundManager(), this, IWidgetSoundHandler.Event.HOVER);
                }
            } else if (!isHoveredNow && wasHovered) {
                if (soundHandler != null) {
                    soundHandler.handle(Minecraft.getInstance().getSoundManager(), this, IWidgetSoundHandler.Event.UNHOVER);
                }
            }
            wasHovered = isHoveredNow;
        } else {
            wasHovered = false;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean insideBounds = mouseX >= this.getX()
                && mouseY >= this.getY()
                && mouseX < this.getX() + this.getWidth()
                && mouseY < this.getY() + this.getHeight();
        if (!this.visible || !this.isValidClickButton(button) || !insideBounds) {
            return false;
        }

        this.playDownSound(Minecraft.getInstance().getSoundManager());
        if (!this.active) {
            return true;
        }

        this.setPressed(true);
        this.onClick(mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.isPressed()) {
            this.setPressed(false);
            if (soundHandler != null) {
                soundHandler.handle(Minecraft.getInstance().getSoundManager(), this, IWidgetSoundHandler.Event.RELEASE);
            }

            if (this.clicked(mouseX, mouseY)) {
                this.wasClicked = true;
                return true;
            }
        }
        return false;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (focused && soundHandler != null) {
            soundHandler.handle(Minecraft.getInstance().getSoundManager(), this, IWidgetSoundHandler.Event.FOCUS);
        }
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
    }

    public boolean isClicked() {
        if (this.wasClicked) {
            this.wasClicked = false;
            return true;
        }
        return false;
    }

    @Override
    public boolean hasEffect() {
        return this.hasEffect;
    }

    @Override
    public void setEffect(boolean active) {
        this.hasEffect = active;
    }

    public void setSoundHandler(IWidgetSoundHandler handler) {
        this.soundHandler = handler;
    }

    public boolean isPressed() {
        return this.pressed;
    }

    public void setPressed(boolean pressed) {
        this.pressed = pressed;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput pNarrationElementOutput) {
    }

    @Override
    public void playDownSound(@NotNull SoundManager pHandler) {
        if (soundHandler != null) {
            soundHandler.handle(pHandler, this, IWidgetSoundHandler.Event.PRESS);
        }
    }

    public int getBaseX() {
        return this.baseX;
    }

    public int getBaseY() {
        return this.baseY;
    }

    public int getBaseWidth() {
        return this.baseWidth;
    }

    public int getBaseHeight() {
        return this.baseHeight;
    }

    public float getAnimProgress() {
        return this.animProgress;
    }

    public void setAnimProgress(float animProgress) {
        this.animProgress = animProgress;
    }

    @Override
    public boolean handleUiAction(UiAction action) {
        return false;
    }
}
