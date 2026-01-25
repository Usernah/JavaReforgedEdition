package net.alnv.javareforged.components;

import net.alnv.javareforged.data.WorldDataManager;
import net.alnv.reforgedapi.API.components.widgets.ScrollablePanel;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.level.storage.LevelSummary;

import java.util.List;
import java.util.function.Function;

public class WorldList {

    private final ScrollablePanel panel;

    public WorldList(ScrollablePanel panel) {
        this.panel = panel;
    }

    public void build(Function<LevelSummary, AbstractWidget> buttonFactory) {
        // 1. Limpiamos la lista actual
        panel.clearWidgets();

        // 2. Obtenemos los mundos
        List<LevelSummary> worlds = WorldDataManager.getWorlds();

        // 3. Creamos un botón por cada mundo usando la fábrica proporcionada
        for (LevelSummary summary : worlds) {
            AbstractWidget widget = buttonFactory.apply(summary);
            if (widget != null) {
                panel.addChild(widget);
            }
        }
    }
}