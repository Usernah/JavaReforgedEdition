package net.alnv.javareforged.API.components.widgets;

import net.minecraft.client.gui.components.AbstractWidget;
import java.util.HashMap;
import java.util.Map;

/**
 * Gestiona un sistema de pestañas, conectando un ButtonGroup
 * con diferentes "páginas" de contenido.
 */
public class TabSystem {

    private final ButtonGroup tabButtons = new ButtonGroup();
    private final Map<Button, AbstractWidget> tabContents = new HashMap<>();

    public TabSystem() {
        // Cuando la selección de botones cambia, actualizamos la visibilidad del contenido
        this.tabButtons.onSelectionChange(this::showContentFor);
    }

    /**
     * Añade una nueva pestaña al sistema.
     * @param tabButton El botón que actuará como pestaña.
     * @param content El widget (normalmente un ContainerWidget) que se mostrará al seleccionar esta pestaña.
     */
    public void addTab(Button tabButton, AbstractWidget content) {
        this.tabButtons.add(tabButton);
        this.tabContents.put(tabButton, content);
        
        // Por defecto, todo el contenido empieza invisible
        content.visible = false;
    }

    /**
     * Selecciona una pestaña para que sea la inicial.
     * @param tabButton El botón de la pestaña a mostrar al principio.
     */
    public void selectTab(Button tabButton) {
        this.tabButtons.select(tabButton);
        showContentFor(tabButton);
    }

    private void showContentFor(Button selectedButton) {
        // Ocultamos todo el contenido
        for (AbstractWidget content : tabContents.values()) {
            content.visible = false;
        }

        // Mostramos solo el contenido asociado al botón seleccionado
        AbstractWidget contentToShow = tabContents.get(selectedButton);
        if (contentToShow != null) {
            contentToShow.visible = true;
        }
    }
}
