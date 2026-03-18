package net.alnv.javareforged.API.components.widgets;

import net.alnv.javareforged.ui.navigation.UiAction;
import net.alnv.javareforged.API.components.interfaces.ISliderSoundHandler;
import net.alnv.javareforged.API.components.interfaces.IWidgetRenderer;
import net.alnv.javareforged.API.render.SliderSoundEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class Slider<T> extends JavaBaseWidget {
    public enum Orientation {
        HORIZONTAL,
        VERTICAL
    }

    public enum Movement {
        SMOOTH,
        SNAPPED
    }

    private final List<T> options;
    private int currentIndex = 0;
    private Movement movement;
    
    private float padding = 0.0f;
    private float thumbWidth = 0.0f;

    private IWidgetRenderer renderer;
    private ISliderSoundHandler soundHandler;

    private Consumer<T> onChange;
    
    private boolean wasHovered = false;
    private Orientation orientation = Orientation.HORIZONTAL;
    private boolean editing = false;

    public Slider(int x, int y, int width, int height, List<T> options) {
        super(x, y, width, height, Component.empty());
        this.options = new ArrayList<>(options);
        this.movement = Movement.SNAPPED;
        this.renderer = this::defaultRender;
    }

    public Slider(int x, int y, int width, int height, int min, int max, int step) {
        super(x, y, width, height, Component.empty());
        this.options = (List<T>) createIntegerOptions(min, max, step);
        this.movement = Movement.SNAPPED;
        this.renderer = this::defaultRender;
    }
    
    private static List<Integer> createIntegerOptions(int min, int max, int step) {
        List<Integer> intOptions = new ArrayList<>();
        for (int i = min; i <= max; i += step) {
            intOptions.add(i);
        }
        return intOptions;
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        boolean isHovered = this.isHoveredOrFocused();
        if (isHovered && !wasHovered) {
            if (soundHandler != null) soundHandler.playSound(Minecraft.getInstance().getSoundManager(), this, SliderSoundEvent.HOVER);
        }
        wasHovered = isHovered;

        super.renderWidget(guiGraphics, mouseX, mouseY, partialTick);
        if (this.renderer != null) {
            this.renderer.render(guiGraphics, this, mouseX, mouseY, partialTick);
        }
    }

    public void defaultRender(GuiGraphics guiGraphics, AbstractWidget widget, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        if (soundHandler != null) soundHandler.playSound(Minecraft.getInstance().getSoundManager(), this, SliderSoundEvent.PRESS);
        updateValueFromMouse(mouseX);
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
        updateValueFromMouse(mouseX);
    }

    private void updateValueFromMouse(double mouseX) {
        float trackWidth = this.width - (padding * 2) - thumbWidth;
        if (trackWidth <= 0) trackWidth = 1;

        double relativeX = mouseX - (this.getX() + padding);
        double progress = Mth.clamp(relativeX / trackWidth, 0.0, 1.0);
        
        int newIndex = (int) Math.round(progress * (options.size() - 1));

        if (newIndex != this.currentIndex) {
            this.currentIndex = newIndex;
            if (soundHandler != null) soundHandler.playSound(Minecraft.getInstance().getSoundManager(), this, SliderSoundEvent.SLIDE);
            if (onChange != null) {
                onChange.accept(getValue());
            }
        }
    }

    public T getValue() {
        return options.get(currentIndex);
    }

    public void setValue(T value) {
        int newIndex = options.indexOf(value);
        if (newIndex != -1 && newIndex != currentIndex) {
            this.currentIndex = newIndex;
            if (onChange != null) {
                onChange.accept(getValue());
            }
        }
    }

    public double getProgress() {
        if (options.size() <= 1) return 0.0;
        return (double) currentIndex / (options.size() - 1);
    }

    public void setOnChange(Consumer<T> onChange) { this.onChange = onChange; }
    public void setRenderer(IWidgetRenderer renderer) { this.renderer = renderer; }
    public void setSoundHandler(ISliderSoundHandler soundHandler) { this.soundHandler = soundHandler; }
    public void setOrientation(Orientation orientation) { this.orientation = orientation; }
    public Orientation getOrientation() { return this.orientation; }
    public boolean isEditing() { return this.editing; }

    public void setEffect(boolean effect) {
        super.setEffect(effect);
    }
    
    public void setPadding(float padding) { this.padding = padding; }
    public void setThumbWidth(float thumbWidth) { this.thumbWidth = thumbWidth; }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) {
            this.editing = false;
        }
    }

    @Override
    public boolean handleUiAction(UiAction action) {
        if (!this.active) {
            return false;
        }

        if (!this.editing) {
            if (action == UiAction.ACCEPT) {
                this.editing = true;
                if (this.soundHandler != null) {
                    this.soundHandler.playSound(Minecraft.getInstance().getSoundManager(), this, SliderSoundEvent.PRESS);
                }
                return true;
            }
            return false;
        }

        if (action == UiAction.ACCEPT || action == UiAction.CANCEL || action == UiAction.BACK) {
            this.editing = false;
            return true;
        }

        if (this.orientation == Orientation.HORIZONTAL) {
            if (action == UiAction.MOVE_LEFT) {
                return this.adjustIndex(-1);
            }
            if (action == UiAction.MOVE_RIGHT) {
                return this.adjustIndex(1);
            }
        } else {
            if (action == UiAction.MOVE_UP) {
                return this.adjustIndex(-1);
            }
            if (action == UiAction.MOVE_DOWN) {
                return this.adjustIndex(1);
            }
        }

        if (action.isDirectional()) {
            this.editing = false;
        }
        return false;
    }

    private boolean adjustIndex(int delta) {
        int newIndex = Mth.clamp(this.currentIndex + delta, 0, this.options.size() - 1);
        if (newIndex == this.currentIndex) {
            return true;
        }

        this.currentIndex = newIndex;
        if (this.soundHandler != null) {
            this.soundHandler.playSound(Minecraft.getInstance().getSoundManager(), this, SliderSoundEvent.SLIDE);
        }
        if (this.onChange != null) {
            this.onChange.accept(this.getValue());
        }
        return true;
    }
}
