package net.alnv.javareforged.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Clase base que combina la funcionalidad de un inventario de Minecraft (AbstractContainerScreen)
 * con la lógica de tu sistema de UILayout.
 *
 * @param <T> El tipo de menú/contenedor que esta pantalla maneja.
 */
public abstract class UILayoutContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {

    // El "Delegate": una instancia de tu UILayout que manejará los widgets y el renderizado personalizado.
    protected UILayout layoutDelegate;

    public UILayoutContainerScreen(T menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    /**
     * Las clases hijas DEBEN implementar este método para crear la instancia específica
     * del UILayout que quieren usar (ej. un layout para un cofre, para un horno, etc.).
     */
    protected abstract UILayout createLayout();

    @Override
    protected void init() {
        super.init(); // Llama al init() de AbstractContainerScreen para configurar el inventario

        // Creamos e inicializamos nuestro layout personalizado
        this.layoutDelegate = createLayout();
        // Lo inicializamos pasándole una referencia a "this", aunque no sea un MainScreen.
        // Esto podría requerir un pequeño ajuste en UILayout si depende de métodos específicos de MainScreen.
        // Por ahora, asumimos que puede manejar un Screen genérico.
        // this.layoutDelegate.init(this, this.width, this.height); // Necesitaríamos adaptar UILayout.init
        
        // Como UILayout espera un MainScreen, y no queremos cambiarlo, hacemos un apaño temporal.
        // En el futuro, UILayout podría ser genérico para cualquier Screen.
        // Por ahora, lo inicializamos manualmente.
        this.layoutDelegate.width = this.width;
        this.layoutDelegate.height = this.height;
        this.layoutDelegate.initLayout(); // Llamamos al método que realmente crea los widgets.
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // 1. Renderizado de fondo por defecto (oscurece el mundo)
        super.render(gui, mouseX, mouseY, partialTick);

        // 2. Renderizar nuestro layout personalizado (widgets, etc.)
        if (this.layoutDelegate != null) {
            this.layoutDelegate.render(gui, mouseX, mouseY, partialTick);
        }

        // 3. Renderizar tooltips del inventario (debe ir al final)
        this.renderTooltip(gui, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics gui, float partialTick, int mouseX, int mouseY) {
        // Aquí las clases hijas dibujarán el fondo de su inventario (la textura del cofre, etc.)
    }

    // --- Delegación de Eventos de Input al UILayout ---
    // Esto hace que los botones y widgets de tu layout funcionen dentro de la pantalla de inventario.

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.layoutDelegate != null && this.layoutDelegate.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.layoutDelegate != null && this.layoutDelegate.mouseReleased(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.layoutDelegate != null && this.layoutDelegate.mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.layoutDelegate != null && this.layoutDelegate.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
