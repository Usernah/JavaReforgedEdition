package net.alnv.javareforged.ui.navigation;

import net.minecraft.client.gui.components.AbstractWidget;
import org.jetbrains.annotations.Nullable;

public interface UiFocusContainer {
    boolean hasFocusableDescendants();

    boolean focusEntry(UiAction action, @Nullable AbstractWidget origin);
}
