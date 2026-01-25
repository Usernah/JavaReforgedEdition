package net.alnv.javareforged.ui;

import net.alnv.javareforged.screens.MainScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// Implementamos ContainerEventHandler para que Minecraft maneje los clics y el foco de los hijos automáticamente
public abstract class UILayout implements Renderable, ContainerEventHandler, NarratableEntry {

    protected final Minecraft minecraft;
    protected MainScreen screen;
    protected int width;
    protected int height;

    protected final List<AbstractWidget> widgets = new ArrayList<>();

    // Variables necesarias para ContainerEventHandler
    private GuiEventListener focused;
    private boolean isDragging;
    private boolean isFocused;
    protected int animationDuration = 350; // Duración por defecto (ms)

    public UILayout() {
        this.minecraft = Minecraft.getInstance();
    }

    public void init(MainScreen screen, int width, int height) {
        this.screen = screen;
        this.width = width;
        this.height = height;
        this.widgets.clear();
        this.initLayout();
    }

    protected abstract void initLayout();

    public void resize(int width, int height) {
        this.width = width;
        this.height = height;
        this.widgets.clear();
        this.initLayout();
    }

    public void tick() {}
    public void onClose() {}


    public void startExit(Runnable onFinished) {
        onFinished.run();
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        renderBackground(gui, mouseX, mouseY, partialTick);
    }

    protected abstract void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick);

    protected <T extends AbstractWidget> T addWidget(T widget) {
        this.widgets.add(widget);
        return widget;
    }

    // --- Métodos de ContainerEventHandler ---
    // Esto conecta tus widgets con el sistema de eventos de Minecraft

    @Override
    public List<? extends GuiEventListener> children() {
        return this.widgets;
    }

    @Override
    public void setFocused(@Nullable GuiEventListener focused) {
        this.focused = focused;
    }

    @Override
    @Nullable
    public GuiEventListener getFocused() {
        return this.focused;
    }

    @Override
    public boolean isDragging() {
        return this.isDragging;
    }

    @Override
    public void setDragging(boolean dragging) {
        this.isDragging = dragging;
    }

    // --- Métodos de GuiEventListener (El foco del propio Layout) ---

    @Override
    public void setFocused(boolean focused) {
        this.isFocused = focused;
    }

    @Override
    public boolean isFocused() {
        return this.isFocused;
    }

    // --- Métodos de NarratableEntry ---

    @Override
    public NarrationPriority narrationPriority() {
        return NarrationPriority.NONE;
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
        // Opcional: implementar si usas narrador
    }

    public void onOpen() {
    }

    public void setAnimationDuration(int duration) {
        this.animationDuration = duration;
    }
}