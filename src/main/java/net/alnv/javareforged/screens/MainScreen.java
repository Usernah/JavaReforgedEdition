package net.alnv.javareforged.screens;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.javareforged.client.loading.LoadingOverlayReady;
import net.alnv.javareforged.client.components.ScreenDebug;
import net.alnv.javareforged.mixin.MinecraftAccessor;
import net.alnv.javareforged.ui.TransitionType;
import net.alnv.javareforged.ui.UILayout;
import net.alnv.javareforged.ui.UIOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class MainScreen extends Screen implements LoadingOverlayReady {

    private UILayout currentLayout;
    private UIOverlay activeOverlay; // Nueva ranura para ventanas flotantes
    private UILayout nextLayout;
    private TransitionType transitionType = TransitionType.NONE;
    private long transitionStart;
    private int transitionDuration;
    private boolean initialized = false;

    public MainScreen(UILayout layout) {
        super(Component.empty());
        this.currentLayout = layout; // El layout ahora lo decide quien crea la Screen
    }

    @Override
    protected void init() {
        super.init();
        // Asegúrate de que el layout reciba el ancho y alto REALES de la ventana
        if (this.currentLayout != null) {
            this.currentLayout.init(this, this.width, this.height);
            // Si es la primera vez que se inicia esta instancia de pantalla, llamamos a onOpen
            if (!initialized) {
                this.currentLayout.onOpen();
                initialized = true;
            }
        }
        if (this.activeOverlay != null) {
            this.activeOverlay.init(this, this.width, this.height);
        }
        ScreenDebug.logResolution();
    }


    @Override
    public void tick() {
        super.tick();
        if (currentLayout != null) {
            currentLayout.tick();
        }
        if (activeOverlay != null) {
            activeOverlay.tick();
        }
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        if (nextLayout != null) {
            renderTransition(gui, mouseX, mouseY, partialTick);
        } else if (currentLayout != null) {
            // Si hay un overlay activo, pasamos coordenadas de mouse inválidas (-1, -1)
            // al layout de fondo para que los botones no detecten Hover ni reproduzcan sonidos.
            if (activeOverlay != null) {
                currentLayout.render(gui, -1, -1, partialTick);
            } else {
                currentLayout.render(gui, mouseX, mouseY, partialTick);
            }
        }

        // Renderizar Overlay encima de todo
        if (activeOverlay != null) {
            // Dimmer (Fondo negro semitransparente al 60%)
            gui.fill(0, 0, this.width, this.height, 0x99000000);
            activeOverlay.render(gui, mouseX, mouseY, partialTick);
        }
        
        // Llamamos a super.render para tooltips, PERO hemos anulado renderBackground abajo
        // para evitar que Minecraft dibuje su fondo con blur encima del nuestro.
        super.render(gui, mouseX, mouseY, partialTick);
    }

    /**
     * Sobrescribimos esto para evitar que Minecraft aplique su fondo por defecto (Dirt o Blur).
     * Nosotros ya manejamos el fondo en nuestros Layouts.
     */
    @Override
    public void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // No hacer nada. Dejar que el Layout dibuje el fondo.
    }

    private void renderTransition(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        // FIX: Evitar división por cero si la duración es 0
        float progress = (transitionDuration > 0) ? Mth.clamp((float)(now - transitionStart) / transitionDuration, 0.0f, 1.0f) : 1.0f;

        if (progress >= 1.0f) {
            if (currentLayout != null) currentLayout.onClose(); // Cerrar el layout viejo
            currentLayout = nextLayout;
            nextLayout = null;
            currentLayout.render(gui, mouseX, mouseY, partialTick);
            return;
        }

        // Ejemplo FADE:
        if (transitionType == TransitionType.FADE) {
            // 1. Dibujar layout viejo
            currentLayout.render(gui, mouseX, mouseY, partialTick);
            
            // 2. Dibujar layout nuevo encima con opacidad
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, progress);
            // Nota: Para que esto funcione perfecto, el layout nuevo debería renderizarse en un buffer
            // pero por ahora lo dibujamos directo.
            nextLayout.render(gui, mouseX, mouseY, partialTick);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.disableBlend();
        } else {
            // Fallback
            currentLayout.render(gui, mouseX, mouseY, partialTick);
        }
    }

    public void switchLayout(UILayout newLayout, TransitionType type, int durationMs) {
        this.nextLayout = newLayout;
        this.transitionType = type;
        this.transitionDuration = durationMs;
        this.transitionStart = Util.getMillis();
        
        newLayout.init(this, width, height);
        newLayout.onOpen(); // Notificar entrada
    }

    public OverlayBuilder showOverlay(UIOverlay overlay) {
        return new OverlayBuilder(overlay);
    }

    public void closeOverlay() {
        if (this.activeOverlay != null) {
            this.activeOverlay.onClose();
        }
        this.activeOverlay = null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (activeOverlay != null) return activeOverlay.mouseClicked(mouseX, mouseY, button);
        
        if (nextLayout == null && currentLayout != null) {
            return currentLayout.mouseClicked(mouseX, mouseY, button);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (activeOverlay != null) return activeOverlay.mouseReleased(mouseX, mouseY, button);

        if (nextLayout == null && currentLayout != null) {
            return currentLayout.mouseReleased(mouseX, mouseY, button);
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (activeOverlay != null) return activeOverlay.mouseDragged(mouseX, mouseY, button, dragX, dragY);

        if (nextLayout == null && currentLayout != null) {
            return currentLayout.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (activeOverlay != null) return activeOverlay.mouseScrolled(mouseX, mouseY, scrollX, scrollY);

        if (nextLayout == null && currentLayout != null) {
            return currentLayout.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (isClientTeardownInProgress()) return true;
        if (activeOverlay != null) return activeOverlay.keyPressed(keyCode, scanCode, modifiers);

        if (nextLayout == null && currentLayout != null) {
            if (currentLayout.keyPressed(keyCode, scanCode, modifiers)) return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (activeOverlay != null) return activeOverlay.charTyped(codePoint, modifiers);

        if (nextLayout == null && currentLayout != null) {
            if (currentLayout.charTyped(codePoint, modifiers)) return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void onClose() {
        // Durante disconnect(), Minecraft prohíbe volver a GUI in-game (setScreen(null)).
        // Si dejamos pasar super.onClose() aquí, puede lanzar IllegalStateException.
        if (isClientTeardownInProgress()) return;
        if (activeOverlay != null) activeOverlay.onClose();
        if (currentLayout != null) currentLayout.onClose();
        super.onClose();
    }

    @Override
    public void removed() {
        // Cuando cambiamos de pantalla, reseteamos la bandera.
        // Así, al volver, init() detectará que es un "nuevo inicio" y llamará a onOpen() (Fade In).
        this.initialized = false;
        super.removed();
    }

    // --- Builder para Transiciones ---
    public LayoutBuilder transitionTo(UILayout target) {
        return new LayoutBuilder(target);
    }

    public class LayoutBuilder {
        private final UILayout target;
        private UIOverlay overlay;
        private TransitionType type = TransitionType.NONE;
        private int duration = 0;
        private int delay = 0;
        private Runnable asyncTask;

        public LayoutBuilder(UILayout target) {
            this.target = target;
        }

        public LayoutBuilder overlay(UIOverlay overlay) {
            this.overlay = overlay;
            return this;
        }

        public LayoutBuilder fade(int duration) {
            this.type = TransitionType.FADE;
            this.duration = duration;
            return this;
        }

        public LayoutBuilder sleep(int delay) {
            this.delay = delay;
            return this;
        }

        public LayoutBuilder waitFor(Runnable task) {
            this.asyncTask = task;
            return this;
        }

        public void start() {
            if (overlay != null) showOverlay(overlay).start();

            Runnable switchAction = () -> {
                if (overlay != null) {
                    // Animamos la salida del overlay antes de cambiar
                    overlay.startExit(() -> {
                        closeOverlay();
                        switchLayout(target, type, duration);
                    });
                } else {
                    switchLayout(target, type, duration);
                }
            };

            if (delay > 0 || asyncTask != null) {
                new Thread(() -> {
                    if (delay > 0) {
                        try { Thread.sleep(delay); } catch (InterruptedException e) {}
                    }
                    if (asyncTask != null) asyncTask.run(); // Ejecutar la tarea pesada
                    Minecraft.getInstance().execute(switchAction);
                }).start();
            } else {
                switchAction.run();
            }
        }
    }

    // --- Builder para Overlays ---
    public class OverlayBuilder {
        private final UIOverlay overlay;

        public OverlayBuilder(UIOverlay overlay) {
            this.overlay = overlay;
        }

        public OverlayBuilder fade(int durationMs) {
            if (overlay != null) overlay.setAnimationDuration(durationMs);
            return this;
        }

        public void start() {
            MainScreen.this.activeOverlay = overlay;
            if (overlay != null) {
                overlay.init(MainScreen.this, width, height);
                overlay.onOpen();
            }
        }
    }

    private boolean isClientTeardownInProgress() {
        return this.minecraft instanceof MinecraftAccessor accessor
                && accessor.javareforged$isClientLevelTeardownInProgress();
    }

    @Override
    public boolean isReadyForLoadingOverlayFade() {
        return !(this.currentLayout instanceof LoadingOverlayReady ready) || ready.isReadyForLoadingOverlayFade();
    }
}
