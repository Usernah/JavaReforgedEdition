package net.alnv.javareforged.client.components;

import net.alnv.javareforged.API.components.widgets.Button;
import net.alnv.javareforged.API.components.widgets.ContainerWidget;
import net.alnv.javareforged.API.components.widgets.JavaBaseWidget;
import net.alnv.javareforged.API.components.widgets.ScrollablePanel;
import net.alnv.javareforged.API.components.widgets.Scrollbar;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.client.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.client.components.SoundLayers.Button_Sounds;
import net.alnv.javareforged.layouts.overlays.ThreadOverlay;
import net.alnv.javareforged.layouts.overlays.VideoSettingsOverlay;
import net.alnv.javareforged.screens.MainScreen;
import net.alnv.javareforged.ui.UILayout;
import net.alnv.javareforged.util.WorldDataManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelSummary;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class WorldList {

    @Nullable
    private final UILayout ownerLayout;
    private final ContainerWidget container;
    private final ScrollablePanel panel;

    public WorldList(int x, int y) {
        this(x, y, null);
    }

    public WorldList(int x, int y, @Nullable UILayout ownerLayout) {
        this.ownerLayout = ownerLayout;

        // Dynamic height based on the current GUI size.
        int screenHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        int bottomMargin = 70 / 2;
        int dynamicHeight = screenHeight - y - bottomMargin;

        this.container = new ContainerWidget.Builder(x, y, 525 / 2, dynamicHeight)
                .withRenderer((gui, widget, mx, my, pt) -> {
                    gui.fill(widget.getX(), widget.getY(), widget.getX() + widget.getWidth(), widget.getY() + widget.getHeight() + (8 / 2), 0x4C000000);
                    ((ContainerWidget) widget).defaultRender(gui, widget, mx, my, pt);
                })
                .build();

        int scrollbarRelX = 501 / 2;
        int scrollbarRelY = 4 / 2;
        int scrollbarWidth = 13 / 2;
        int scrollbarHeight = dynamicHeight - 4;

        int scrollbarAbsX = x + scrollbarRelX;
        int scrollbarAbsY = y + scrollbarRelY;

        Scrollbar scroller = new Scrollbar.Builder(Scrollbar.Orientation.VERTICAL)
                .withTrack(scrollbarAbsX, scrollbarAbsY, scrollbarHeight)
                .withRenderer((gui, s) -> Render.Fill(gui, s.getTrackX(), s.getHandleY(), scrollbarWidth, s.getHandleSize(), 0x7FFFFFFF))
                .build();

        int panelRelX = 10 / 2;
        int panelRelY = 0 + 2;
        int panelWidth = 477 / 2;
        int panelHeight = container.getHeight() - 2;
        int spacing = 10 / 2;

        this.panel = new ScrollablePanel.Builder(0, 0, panelWidth, panelHeight)
                .withOrientation(ScrollablePanel.Orientation.VERTICAL)
                .withGridSize(2)
                .withSpacing(spacing)
                .withScrollbar(scroller)
                .withScissorPadding(2)
                .build();

        this.container.addChild(this.panel, panelRelX, panelRelY);
    }

    public void populateDefault() {
        List<LevelSummary> worlds = WorldDataManager.getWorlds();
        panel.clearWidgets();

        if (worlds != null) {
            for (LevelSummary summary : worlds) {
                if (WorldDataManager.isTemporarySession(summary.getLevelId())) continue;

                Button btn = new Button.Builder(0, 0, 233 / 2, 132 / 2)
                        .withRenderer((gui, widget, mx, my, pt) ->
                                Button_Renders.RenderWorldButton(gui, (JavaBaseWidget) widget, null, summary))
                        .withSound(Button_Sounds.STANDARD)
                        .onPress(b -> this.startWorldLoad(summary.getLevelId()))
                        .build();

                panel.addChild(btn);
            }
        }
    }

    public void switchToVideoSettingsOverlay() {
        if (!(Minecraft.getInstance().screen instanceof MainScreen)) return;
        if (this.ownerLayout == null) return;
        this.ownerLayout.switchOverlay(new VideoSettingsOverlay(this.ownerLayout));
    }

    private void startWorldLoad(String levelId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof MainScreen && ownerLayout != null) {
            ThreadOverlay.setSharedMessage(Component.literal("Preparando carga..."));
            ownerLayout.switchOverlay(new ThreadOverlay().fade(300));
        }
        WorldDataManager.loadWorldByIdAsync(levelId);
    }

    public ContainerWidget getWidget() {
        return this.container;
    }
}
