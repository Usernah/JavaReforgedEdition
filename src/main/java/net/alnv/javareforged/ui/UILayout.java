package net.alnv.javareforged.ui;

import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;
import net.alnv.javareforged.LocalPLayerAPI.context.ContextOwnedScreen;
import net.alnv.javareforged.screens.MainScreen;
import net.alnv.javareforged.API.render.RenderAnimator;
import net.alnv.javareforged.ui.navigation.UiAction;
import net.alnv.javareforged.ui.navigation.UiActionHandler;
import net.alnv.javareforged.ui.navigation.UiInputBindings;
import net.alnv.javareforged.ui.navigation.UiNavigation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public abstract class UILayout implements Renderable, ContainerEventHandler, NarratableEntry {

    public enum State { ENTERING, ACTIVE, EXITING, CLOSED }

    protected volatile State transitionState = State.CLOSED;
    protected volatile float transitionProgress = 0.0f;

    protected TransitionType transitionType = TransitionType.SLIDE_LEFT;
    protected int animationDuration = 350;
    
    // 🎬 Distancia de deslizamiento configurable (por defecto 50px)
    protected int slideDistance = 50;
    
    // 🎬 Nueva bandera para transiciones fluidas entre overlays
    protected boolean keepBackground = false;

    protected final Minecraft minecraft;
    protected MainScreen screen;
    protected int width;
    protected int height;

    protected final List<AbstractWidget> widgets = new ArrayList<>();

    private GuiEventListener focused;
    private boolean isDragging;
    private boolean isFocused;

    protected UILayout parentLayout;

    public UILayout() {
        this(null);
    }

    public UILayout(@Nullable UILayout parentLayout) {
        this.minecraft = Minecraft.getInstance();
        this.parentLayout = parentLayout;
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
    public void onOpen() {}

    protected final int getClientContextId() {
        if (this.screen instanceof ContextOwnedScreen ownedScreen) {
            int clientContextId = ownedScreen.tsw$getClientContextId();
            if (clientContextId != ContextOwnedScreen.HOST_CONTEXT_ID) {
                return clientContextId;
            }
        }
        return ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
    }

    protected final boolean isPrimaryContext() {
        return this.getClientContextId() == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
    }

    public void setAnimationDuration(int duration) {
        this.animationDuration = duration;
    }

    // Métodos fluidos para configuración de transiciones
    public UILayout fade(int duration) {
        this.transitionType = TransitionType.FADE;
        this.animationDuration = duration;
        return this;
    }

    public UILayout slideUp(int duration) {
        this.transitionType = TransitionType.SLIDE_UP;
        this.animationDuration = duration;
        return this;
    }

    public UILayout slideDown(int duration) {
        this.transitionType = TransitionType.SLIDE_DOWN;
        this.animationDuration = duration;
        return this;
    }

    public UILayout slideLeft(int duration) {
        this.transitionType = TransitionType.SLIDE_LEFT;
        this.animationDuration = duration;
        return this;
    }

    public UILayout slideRight(int duration) {
        this.transitionType = TransitionType.SLIDE_RIGHT;
        this.animationDuration = duration;
        return this;
    }
    
    // 🎬 Configurar distancia de deslizamiento
    public UILayout slideDistance(int distance) {
        this.slideDistance = distance;
        return this;
    }
    
    // 🎬 Builder para mantener el fondo (Fluent API)
    public UILayout keepBackground(boolean keep) {
        this.keepBackground = keep;
        return this;
    }
    
    public boolean shouldKeepBackground() {
        return this.keepBackground;
    }

    // 🎬 MÉTODO MÁGICO: Cambia de overlay manteniendo el fondo intacto
    public void switchOverlay(UILayout nextOverlay) {
        // 1. Congelamos el fondo del actual
        this.keepBackground(true);
        
        // 2. Preparamos el siguiente para que ya tenga fondo
        nextOverlay.keepBackground(true);
        
        // 3. Ejecutamos la transición
        this.startExit(() -> {
            this.screen.showOverlay((UIOverlay) nextOverlay).start();
        });
    }

    public void start() {
        this.startEnter();
    }

    protected <T extends AbstractWidget> T addWidget(T widget) {
        this.widgets.add(widget);
        return widget;
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        if (this.transitionState == State.CLOSED && this.transitionProgress <= 0.0f) {
            this.startEnter();
        }

        // 1. Renderizar fondo (Blur/Dim) ANTES de cualquier transformación
        this.renderBackground(gui, mouseX, mouseY, partialTick);

        gui.pose().pushPose();

        // 2. Aplicar animación al CONTENIDO usando RenderAnimator
        TransitionType currentAnim = this.transitionType;
        if (this.transitionState == State.EXITING && this.transitionType == TransitionType.SLIDE_UP) {
            currentAnim = TransitionType.SLIDE_DOWN;
        }

        // RenderAnimator usa ahora la distancia configurada
        RenderAnimator.applyGlobalTransition(gui, currentAnim, this.transitionProgress, this.width, this.height, this.slideDistance);

        // 3. Renderizar Widgets (Contenido)
        for (AbstractWidget widget : this.widgets) {
            widget.render(gui, mouseX, mouseY, partialTick);
        }

        // 4. Renderizar Primer Plano (Títulos, etc.)
        this.renderForeground(gui, mouseX, mouseY, partialTick);

        RenderAnimator.clearTransition(currentAnim);
        gui.pose().popPose();
    }

    protected abstract void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick);
    
    protected void renderForeground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {}

    public synchronized void startEnter() {
        if (this.transitionState == State.ENTERING || this.transitionState == State.ACTIVE) return;

        this.transitionState = State.ENTERING;
        this.transitionProgress = 0.0f;

        new Thread(() -> {
            int steps = 60;
            int sleepTime = Math.max(1, animationDuration / steps);
            for (int i = 1; i <= steps; i++) {
                this.transitionProgress = (float) i / steps;
                try { Thread.sleep(sleepTime); } catch (InterruptedException ignored) {}
            }
            this.transitionProgress = 1.0f;
            this.transitionState = State.ACTIVE;
        }).start();
    }

    public synchronized void startExit(Runnable onFinished) {
        if (this.transitionState == State.EXITING || this.transitionState == State.CLOSED) {
            if (this.transitionState == State.CLOSED) Minecraft.getInstance().execute(onFinished);
            return;
        }

        this.transitionState = State.EXITING;
        this.transitionProgress = 1.0f;

        new Thread(() -> {
            int steps = 60;
            int sleepTime = Math.max(1, animationDuration / steps);
            for (int i = steps - 1; i >= 0; i--) {
                this.transitionProgress = (float) i / steps;
                try { Thread.sleep(sleepTime); } catch (InterruptedException ignored) {}
            }
            this.transitionProgress = 0.0f;
            this.transitionState = State.CLOSED;

            Minecraft.getInstance().execute(onFinished);
        }).start();
    }

    public boolean isAnimating() {
        return transitionState == State.ENTERING || transitionState == State.EXITING;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isAnimating()) return false;

        for (GuiEventListener listener : this.children()) {
            if (listener.mouseClicked(mouseX, mouseY, button)) {
                this.setFocused(listener);
                if (button == 0) this.setDragging(true);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (isAnimating()) return false;

        if (this.getFocused() != null && this.getFocused().keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }

        UiAction action = UiInputBindings.fromKeyboardKey(keyCode);
        if (action != null) {
            return this.dispatchUiAction(action);
        }
        return false;
    }

    public boolean dispatchUiAction(UiAction action) {
        if (this.getFocused() instanceof UiActionHandler handler && handler.handleUiAction(action)) {
            return true;
        }
        if (!action.isDirectional()) {
            return false;
        }

        AbstractWidget currentWidget = this.getFocused() instanceof AbstractWidget abstractWidget ? abstractWidget : null;
        AbstractWidget next = UiNavigation.findNextCandidate(this.widgets, currentWidget, action);
        if (next == null) {
            return false;
        }

        this.setFocused(next);
        UiNavigation.focusInto(next, action, currentWidget);
        return true;
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return this.widgets;
    }

    @Override
    public void setFocused(@Nullable GuiEventListener focused) {
        if (this.focused != null && this.focused != focused) {
            this.focused.setFocused(false);
        }
        this.focused = focused;
        if (this.focused != null) {
            this.focused.setFocused(true);
        }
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

    @Override
    public void setFocused(boolean focused) {
        this.isFocused = focused;
    }

    @Override
    public boolean isFocused() {
        return this.isFocused;
    }

    @Override
    public NarrationPriority narrationPriority() {
        return NarrationPriority.NONE;
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
    }

    public void returnToParent() {
        if (this.parentLayout != null) {

            if (this.parentLayout instanceof UIOverlay) {
                // Usamos la lógica de switchOverlay pero manual porque ya tenemos la instancia
                this.keepBackground(true);
                this.parentLayout.keepBackground(true);

                this.parentLayout.transitionState = State.CLOSED;
                this.parentLayout.transitionProgress = 0.0f;
                this.screen.showOverlay((UIOverlay) this.parentLayout).start();
            }
            else {
                this.screen.closeOverlay();
                this.screen.switchLayout(this.parentLayout, TransitionType.FADE, this.animationDuration);
            }

        } else {
            if (this instanceof UIOverlay) {
                this.screen.closeOverlay();
            }
            this.minecraft.setScreen(null);
        }
    }
}
