package net.alnv.javareforged.API.components.widgets;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gestiona un grupo de botones para que se comporten como "radio buttons".
 * También proporciona métodos para manipular todos los botones del grupo a la vez.
 */
public class ButtonGroup {

    private final List<Button> buttons = new ArrayList<>();
    private Button selectedButton;
    private Consumer<Button> onSelectionChange = b -> {};

    public void add(Button button) {
        if (this.buttons.contains(button)) return;
        
        this.buttons.add(button);
        
        final Button.OnPress originalPress = button.onPress;

        button.onPress = (b) -> {
            if (originalPress != null) {
                originalPress.onPress(b);
            }
            select(b);
        };
    }

    public void select(Button buttonToSelect) {
        if (!this.buttons.contains(buttonToSelect)) return;
        if (this.selectedButton == buttonToSelect) return;

        this.selectedButton = buttonToSelect;

        for (Button button : this.buttons) {
            button.setPressed(button == buttonToSelect);
        }
        
        onSelectionChange.accept(buttonToSelect);
    }
    
    public void onSelectionChange(Consumer<Button> onSelectionChange) {
        this.onSelectionChange = onSelectionChange;
    }

    public Button getSelected() {
        return this.selectedButton;
    }

    /**
     * Aplica un estado de "activo" a todos los botones del grupo.
     * Un botón inactivo no puede ser presionado ni enfocado.
     * @param active true para activar, false para desactivar.
     */
    public void setActive(boolean active) {
        for (Button button : this.buttons) {
            button.setActive(active);
        }
    }

    /**
     * Ejecuta una acción en cada botón del grupo.
     * @param action La acción a ejecutar.
     */
    public void forEach(Consumer<Button> action) {
        for (Button button : this.buttons) {
            action.accept(button);
        }
    }
}
