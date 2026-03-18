package net.alnv.javareforged.API.components.widgets;

import net.alnv.javareforged.API.components.interfaces.IWidgetRenderer;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.ui.navigation.UiAction;
import net.alnv.javareforged.ui.navigation.UiFocusContainer;
import net.alnv.javareforged.ui.navigation.UiNavigationAnchorProvider;
import net.alnv.javareforged.ui.navigation.UiNavigation;
import net.alnv.javareforged.ui.navigation.UiNavigationRect;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ScrollablePanel extends JavaBaseWidget implements GuiEventListener, UiFocusContainer, UiNavigationAnchorProvider {

    public enum Orientation {
        VERTICAL,
        HORIZONTAL
    }

    private final List<AbstractWidget> children = new ArrayList<>();
    @Nullable
    private GuiEventListener focused;
    private boolean isDragging;

    private Orientation orientation = Orientation.VERTICAL;
    private int spacing = 0;
    private int padding = 0;
    private int gridColumns = 1;
    private int scissorPadding = 0; // Nuevo campo para el padding del scissor
    
    private Scrollbar scrollbar;
    
    private double scrollY = 0.0;
    private double targetScrollY = 0.0;
    private double scrollX = 0.0;
    private double targetScrollX = 0.0;
    
    private double totalContentHeight = 0;
    private double totalContentWidth = 0;
    private boolean isDraggingScrollbar = false;
    private IWidgetRenderer renderer;

    // Variables para guardar la posición absoluta del ratón
    private double lastMouseX;
    private double lastMouseY;

    private ScrollablePanel(int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty());
        this.renderer = this::defaultRender;
    }

    public void addChild(AbstractWidget widget) {
        this.children.add(widget);
        recalculateLayout();
    }
    
    public void removeWidget(AbstractWidget widget) {
        if (this.children.remove(widget)) {
            recalculateLayout();
        }
    }
    
    public void removeLastWidget() {
        if (!this.children.isEmpty()) {
            this.children.remove(this.children.size() - 1);
            recalculateLayout();
        }
    }

    public void clearWidgets() {
        this.children.clear();
        this.totalContentHeight = 0;
        this.totalContentWidth = 0;
        this.scrollY = 0;
        this.targetScrollY = 0;
        this.scrollX = 0;
        this.targetScrollX = 0;
    }

    private void recalculateLayout() {
        double currentX = padding;
        double currentY = padding;
        double maxWidth = 0;
        double maxHeight = 0;

        int colCounter = 0;
        double rowMaxHeight = 0;

        for (AbstractWidget child : children) {
            child.setX((int)currentX);
            child.setY((int)currentY);

            if (orientation == Orientation.VERTICAL) {
                rowMaxHeight = Math.max(rowMaxHeight, child.getHeight());
                
                currentX += child.getWidth() + spacing;
                maxWidth = Math.max(maxWidth, currentX); 
                
                colCounter++;
                if (colCounter >= gridColumns) {
                    colCounter = 0;
                    currentX = padding;
                    currentY += rowMaxHeight + spacing;
                    rowMaxHeight = 0;
                }
            } else {
                currentX += child.getWidth() + spacing;
                maxHeight = Math.max(maxHeight, child.getHeight());
            }
        }

        if (orientation == Orientation.VERTICAL) {
            if (colCounter > 0) {
                currentY += rowMaxHeight + spacing;
            }
            this.totalContentHeight = currentY - spacing + padding;
            this.totalContentWidth = maxWidth - (children.isEmpty() ? 0 : spacing) + padding;
        } else {
            this.totalContentWidth = currentX - (children.isEmpty() ? 0 : spacing) + padding;
            this.totalContentHeight = maxHeight + (padding * 2);
        }
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Guardamos las coordenadas absolutas del ratón para usarlas en los eventos de la scrollbar
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;

        // El LERP se mantiene para el suavizado del scroll con la rueda del ratón
        this.scrollY = Mth.lerp(0.2, this.scrollY, this.targetScrollY);
        this.scrollX = Mth.lerp(0.2, this.scrollX, this.targetScrollX);
        
        if (Math.abs(this.scrollY - this.targetScrollY) < 0.1) this.scrollY = this.targetScrollY;
        if (Math.abs(this.scrollX - this.targetScrollX) < 0.1) this.scrollX = this.targetScrollX;

        super.renderWidget(gui, mouseX, mouseY, partialTick);
        if (this.renderer != null) {
            this.renderer.render(gui, this, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
    }


    public void defaultRender(GuiGraphics gui, AbstractWidget widget, int mouseX, int mouseY, float partialTick) {
        if (!this.visible) return;

        Render.Scissor(gui, getX() - scissorPadding, getY() - scissorPadding, getWidth() + scissorPadding * 2, getHeight() + scissorPadding * 2);

        // 1. ELIMINAMOS el pushPose y el translate(getX, getY).
        // No los necesitamos porque vamos a usar coordenadas absolutas.

        for (AbstractWidget child : children) {
            int originalX = child.getX();
            int originalY = child.getY();

            // 2. Movemos el widget a su posición ABSOLUTA en pantalla (Padre + Local - Scroll)
            child.setX(getX() + originalX - (int)this.scrollX);
            child.setY(getY() + originalY - (int)this.scrollY);

            // 3. El Culling ahora debe ser contra las coordenadas absolutas del Panel
            boolean isVisible = (child.getY() + child.getHeight() > getY()) && (child.getY() < getY() + getHeight()) &&
                    (child.getX() + child.getWidth() > getX()) && (child.getX() < getX() + getWidth());

            if (isVisible) {
                // 4. Pasamos el mouseX y mouseY ORIGINALES.
                // Como el widget ahora está físicamente en su lugar de la pantalla,
                // Minecraft detectará el hover perfecto.
                child.render(gui, mouseX, mouseY, partialTick);
            }

            child.setX(originalX);
            child.setY(originalY);
        }

        Render.ScissorClose(gui);
        if (scrollbar != null) {
            updateScrollbar();
            scrollbar.render(gui);
        }
    }

    private void updateScrollbar() {
        if (scrollbar == null) return;

        if (scrollbar.getOrientation() == Scrollbar.Orientation.VERTICAL) {
            if (totalContentHeight > this.height) {
                scrollbar.handleLength = Mth.clamp((double)this.height / totalContentHeight, 0.1, 1.0);
                scrollbar.handlePosition = Mth.clamp(this.scrollY / (totalContentHeight - this.height), 0.0, 1.0);
            } else {
                scrollbar.handleLength = 1.0;
                scrollbar.handlePosition = 0.0;
            }
        } else {
            if (totalContentWidth > this.width) {
                scrollbar.handleLength = Mth.clamp((double)this.width / totalContentWidth, 0.1, 1.0);
                scrollbar.handlePosition = Mth.clamp(this.scrollX / (totalContentWidth - this.width), 0.0, 1.0);
            } else {
                scrollbar.handleLength = 1.0;
                scrollbar.handlePosition = 0.0;
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isHovered) {
            this.targetScrollY = Mth.clamp(this.targetScrollY - scrollY * 20, 0, getMaxScrollY());
            this.targetScrollX = Mth.clamp(this.targetScrollX - scrollX * 20, 0, getMaxScrollX());
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Usamos las coordenadas ABSOLUTAS guardadas para comprobar la scrollbar
        if (scrollbar != null && isMouseOverScrollbar(this.lastMouseX, this.lastMouseY)) {
            isDraggingScrollbar = true;
            return true;
        }

        if (isHovered) {
            // La lógica de click sigue necesitando la compensación porque ocurre
            // fuera del bucle de render donde movemos los widgets.
            double localMouseX = mouseX - getX() + this.scrollX;
            double localMouseY = mouseY - getY() + this.scrollY;
            
            for (GuiEventListener child : children) {
                if (child.mouseClicked(localMouseX, localMouseY, button)) {
                    if (!(child instanceof AbstractWidget)) {
                        this.setFocused(child);
                    } else {
                        AbstractWidget abstractWidget = (AbstractWidget) child;
                        if (abstractWidget.active) {
                            this.setFocused(child);
                            this.ensureChildVisible(abstractWidget);
                        }
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isDraggingScrollbar) {
            // Usamos las coordenadas ABSOLUTAS guardadas para el arrastre de la scrollbar
            double absMouseX = this.lastMouseX;
            double absMouseY = this.lastMouseY;

            if (scrollbar.getOrientation() == Scrollbar.Orientation.VERTICAL) {
                // Calcular el tamaño del handle
                int handleH = (int) (scrollbar.getTrackLength() * scrollbar.handleLength);
                if (handleH < 10) handleH = 10;

                // Posición relativa del mouse respecto al track (usando coordenadas absolutas)
                double relativeY = absMouseY - scrollbar.getTrackY();

                // El handle debe estar CENTRADO en la posición del mouse
                double handleCenter = relativeY;
                double handleTop = handleCenter - (handleH / 2.0);

                // Ajustar al rango válido del track
                double maxHandleY = scrollbar.getTrackLength() - handleH;
                double clampedHandleY = Mth.clamp(handleTop, 0, maxHandleY);

                // Calcular el progreso basado en la posición del handle
                double progress = maxHandleY > 0 ? clampedHandleY / maxHandleY : 0;

                double newScroll = progress * getMaxScrollY();
                this.targetScrollY = newScroll;
                this.scrollY = newScroll;
            } else {
                // Calcular el tamaño del handle
                int handleW = (int) (scrollbar.getTrackLength() * scrollbar.handleLength);
                if (handleW < 10) handleW = 10;

                // Posición relativa del mouse respecto al track (usando coordenadas absolutas)
                double relativeX = absMouseX - scrollbar.getTrackX();

                // El handle debe estar CENTRADO en la posición del mouse
                double handleCenter = relativeX;
                double handleLeft = handleCenter - (handleW / 2.0);

                // Ajustar al rango válido del track
                double maxHandleX = scrollbar.getTrackLength() - handleW;
                double clampedHandleX = Mth.clamp(handleLeft, 0, maxHandleX);

                // Calcular el progreso basado en la posición del handle
                double progress = maxHandleX > 0 ? clampedHandleX / maxHandleX : 0;

                double newScroll = progress * getMaxScrollX();
                this.targetScrollX = newScroll;
                this.scrollX = newScroll;
            }
            return true;
        }

        if (this.getFocused() != null) {
            return this.getFocused().mouseDragged(mouseX - getX() + this.scrollX, mouseY - getY() + this.scrollY, button, dragX, dragY);
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (isDraggingScrollbar) {
            isDraggingScrollbar = false;
            return true;
        }
        
        if (this.getFocused() != null) {
            return this.getFocused().mouseReleased(mouseX - getX() + this.scrollX, mouseY - getY() + this.scrollY, button);
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.getFocused() != null) {
            return this.getFocused().keyPressed(keyCode, scanCode, modifiers);
        }
        return false;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.getFocused() != null) {
            return this.getFocused().charTyped(codePoint, modifiers);
        }
        return false;
    }

    private boolean isMouseOverScrollbar(double mouseX, double mouseY) {
        if (scrollbar == null) return false;
        return mouseX >= scrollbar.getTrackX() && mouseX <= scrollbar.getTrackX() + 10 &&
               mouseY >= scrollbar.getTrackY() && mouseY <= scrollbar.getTrackY() + scrollbar.getTrackLength();
    }

    private double getMaxScrollY() { return Math.max(0, totalContentHeight - this.height); }
    private double getMaxScrollX() { return Math.max(0, totalContentWidth - this.width); }

    public List<? extends GuiEventListener> children() { return children; }
     public boolean isDragging() { return this.isDragging; }
     public void setDragging(boolean dragging) { this.isDragging = dragging; }
     @Nullable public GuiEventListener getFocused() { return this.focused; }
    public void setFocused(@Nullable GuiEventListener focused) {
        if (this.focused != null && this.focused != focused) this.focused.setFocused(false);
        this.focused = focused;
        if (this.focused != null) this.focused.setFocused(true);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) {
            if (this.focused != null) {
                this.focused.setFocused(false);
            }
        } else if (this.focused != null) {
            this.focused.setFocused(true);
        }
    }

    public int getPadding() { return padding; }
    public double getScrollX() { return scrollX; }
    public double getScrollY() { return scrollY; }
    public Scrollbar getScrollbar() { return scrollbar; }
    public double getTotalContentHeight() { return totalContentHeight; }
    public double getTotalContentWidth() { return totalContentWidth; }

    public void setRenderer(IWidgetRenderer renderer) { this.renderer = renderer; }

    public void setScrollPercentage(double progress) {
        this.targetScrollY = progress * getMaxScrollY();
    }

    @Override
    public boolean handleUiAction(UiAction action) {
        if (this.focused instanceof net.alnv.javareforged.ui.navigation.UiActionHandler handler && handler.handleUiAction(action)) {
            return true;
        }
        if (!action.isDirectional()) {
            return this.focused == null && this.focusEntry(action, null);
        }

        AbstractWidget currentWidget = this.focused instanceof AbstractWidget abstractWidget ? abstractWidget : null;
        AbstractWidget next = UiNavigation.findNextCandidate(this.children, currentWidget, action);
        if (next == null) {
            return currentWidget == null && this.focusEntry(action, null);
        }

        this.setFocused(next);
        this.ensureChildVisible(next);
        UiNavigation.focusInto(next, action, currentWidget);
        return true;
    }

    @Override
    public boolean hasFocusableDescendants() {
        return UiNavigation.hasFocusableWidgets(this.children);
    }

    @Override
    public boolean focusEntry(UiAction action, @Nullable AbstractWidget origin) {
        if (!action.isDirectional() && this.focused instanceof AbstractWidget abstractWidget && UiNavigation.isFocusable(abstractWidget)) {
            this.focused.setFocused(true);
            this.ensureChildVisible(abstractWidget);
            UiNavigation.focusInto(abstractWidget, action, null);
            return true;
        }

        AbstractWidget entry = action.isDirectional() && origin != null
                ? this.findEntryFromOrigin(origin, action)
                : UiNavigation.findEntryCandidate(this.children, action);
        if (entry == null) {
            return false;
        }

        this.setFocused(entry);
        this.ensureChildVisible(entry);
        UiNavigation.focusInto(entry, action, origin);
        return true;
    }

    @Nullable
    private AbstractWidget findEntryFromOrigin(AbstractWidget origin, UiAction action) {
        AbstractWidget best = null;
        boolean preferBeam = false;

        for (AbstractWidget candidate : this.children) {
            if (!UiNavigation.isFocusable(candidate) || !isCandidateInDirection(origin, candidate, action)) {
                continue;
            }
            if (isInBeam(origin, candidate, action)) {
                preferBeam = true;
                break;
            }
        }

        for (AbstractWidget candidate : this.children) {
            if (!UiNavigation.isFocusable(candidate) || !isCandidateInDirection(origin, candidate, action)) {
                continue;
            }
            if (preferBeam && !isInBeam(origin, candidate, action)) {
                continue;
            }
            if (best == null || compareFromOrigin(origin, candidate, best, action) < 0) {
                best = candidate;
            }
        }

        return best != null ? best : UiNavigation.findEntryCandidate(this.children, action);
    }

    private boolean isCandidateInDirection(AbstractWidget origin, AbstractWidget candidate, UiAction action) {
        UiNavigationRect originRect = UiNavigation.navigationOrigin(origin);
        double dx = candidateCenterX(candidate) - originRect.centerX();
        double dy = candidateCenterY(candidate) - originRect.centerY();
        return switch (action) {
            case MOVE_UP -> dy < 0.0;
            case MOVE_DOWN -> dy > 0.0;
            case MOVE_LEFT -> dx < 0.0;
            case MOVE_RIGHT -> dx > 0.0;
            default -> false;
        };
    }

    private boolean isInBeam(AbstractWidget origin, AbstractWidget candidate, UiAction action) {
        if (action.isHorizontal()) {
            return overlaps(origin.getY(), origin.getY() + origin.getHeight(), candidateMinY(candidate), candidateMaxY(candidate));
        }
        if (action.isVertical()) {
            return overlaps(origin.getX(), origin.getX() + origin.getWidth(), candidateMinX(candidate), candidateMaxX(candidate));
        }
        return false;
    }

    private int compareFromOrigin(AbstractWidget origin, AbstractWidget candidate, AbstractWidget best, UiAction action) {
        double candidatePrimary = primaryDistance(origin, candidate, action);
        double bestPrimary = primaryDistance(origin, best, action);
        int primaryCompare = Double.compare(candidatePrimary, bestPrimary);
        if (primaryCompare != 0) {
            return primaryCompare;
        }

        double candidateSecondary = secondaryDistance(origin, candidate, action);
        double bestSecondary = secondaryDistance(origin, best, action);
        if (candidateSecondary != bestSecondary) {
            return Double.compare(candidateSecondary, bestSecondary);
        }

        return 0;
    }

    private double primaryDistance(AbstractWidget origin, AbstractWidget candidate, UiAction action) {
        UiNavigationRect originRect = UiNavigation.navigationOrigin(origin);
        return switch (action) {
            case MOVE_UP -> originRect.centerY() - candidateCenterY(candidate);
            case MOVE_DOWN -> candidateCenterY(candidate) - originRect.centerY();
            case MOVE_LEFT -> originRect.centerX() - candidateCenterX(candidate);
            case MOVE_RIGHT -> candidateCenterX(candidate) - originRect.centerX();
            default -> Double.MAX_VALUE;
        };
    }

    private double secondaryDistance(AbstractWidget origin, AbstractWidget candidate, UiAction action) {
        UiNavigationRect originRect = UiNavigation.navigationOrigin(origin);
        return action.isVertical()
                ? Math.abs(candidateCenterX(candidate) - originRect.centerX())
                : Math.abs(candidateCenterY(candidate) - originRect.centerY());
    }

    private double candidateCenterX(AbstractWidget candidate) {
        return candidateMinX(candidate) + (candidate.getWidth() / 2.0);
    }

    private double candidateCenterY(AbstractWidget candidate) {
        return candidateMinY(candidate) + (candidate.getHeight() / 2.0);
    }

    private double candidateMinX(AbstractWidget candidate) {
        return this.getX() + candidate.getX() - this.scrollX;
    }

    private double candidateMaxX(AbstractWidget candidate) {
        return candidateMinX(candidate) + candidate.getWidth();
    }

    private double candidateMinY(AbstractWidget candidate) {
        return this.getY() + candidate.getY() - this.scrollY;
    }

    private double candidateMaxY(AbstractWidget candidate) {
        return candidateMinY(candidate) + candidate.getHeight();
    }

    private boolean overlaps(double minA, double maxA, double minB, double maxB) {
        return Math.max(minA, minB) < Math.min(maxA, maxB);
    }

    @Override
    public UiNavigationRect uiNavigationAnchor() {
        if (this.focused instanceof AbstractWidget child && UiNavigation.isFocusable(child)) {
            return new UiNavigationRect(
                    this.getX() + child.getX() - this.scrollX,
                    this.getY() + child.getY() - this.scrollY,
                    child.getWidth(),
                    child.getHeight()
            );
        }
        return new UiNavigationRect(this.getX(), this.getY(), this.getWidth(), this.getHeight());
    }

    private void ensureChildVisible(AbstractWidget child) {
        double newTargetX = this.targetScrollX;
        double newTargetY = this.targetScrollY;

        if (child.getX() < newTargetX) {
            newTargetX = child.getX();
        } else if (child.getX() + child.getWidth() > newTargetX + this.width) {
            newTargetX = child.getX() + child.getWidth() - this.width;
        }

        if (child.getY() < newTargetY) {
            newTargetY = child.getY();
        } else if (child.getY() + child.getHeight() > newTargetY + this.height) {
            newTargetY = child.getY() + child.getHeight() - this.height;
        }

        this.targetScrollX = Mth.clamp(newTargetX, 0.0, getMaxScrollX());
        this.targetScrollY = Mth.clamp(newTargetY, 0.0, getMaxScrollY());
    }

    public static class Builder {
        private final ScrollablePanel instance;
        public Builder(int x, int y, int width, int height) { this.instance = new ScrollablePanel(x, y, width, height); }
        public Builder withOrientation(Orientation orientation) { instance.orientation = orientation; return this; }
        public Builder withSpacing(int spacing) { instance.spacing = spacing; return this; }
        public Builder withPadding(int padding) { instance.padding = padding; return this; }
        public Builder withGridSize(int columns) { instance.gridColumns = columns; return this; }
        public Builder withScrollbar(Scrollbar scrollbar) { instance.scrollbar = scrollbar; return this; }
        public Builder withEffect(boolean effect) {
            instance.setEffect(effect);
            return this;
        }
        public Builder withRenderer(IWidgetRenderer renderer) {
            instance.setRenderer(renderer);
            return this;
        }
        public Builder withScissorPadding(int padding) { // Nuevo método en el builder
            instance.scissorPadding = padding;
            return this;
        }
        public ScrollablePanel build() { return instance; }
    }
}
