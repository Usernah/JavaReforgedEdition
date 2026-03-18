package net.alnv.javareforged.API.components.widgets;

import net.alnv.javareforged.API.components.interfaces.IWidgetRenderer;
import net.alnv.javareforged.ui.navigation.UiAction;
import net.alnv.javareforged.ui.navigation.UiFocusContainer;
import net.alnv.javareforged.ui.navigation.UiNavigationAnchorProvider;
import net.alnv.javareforged.ui.navigation.UiNavigation;
import net.alnv.javareforged.ui.navigation.UiNavigationRect;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ContainerWidget extends JavaBaseWidget implements GuiEventListener, UiFocusContainer, UiNavigationAnchorProvider {

    private final List<AbstractWidget> children = new ArrayList<>();
    @Nullable
    private GuiEventListener focused;
    private boolean isDragging;
    private IWidgetRenderer renderer;

    public ContainerWidget(int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty());
        this.renderer = this::defaultRender;
    }

    /**
     * Añade un widget hijo.
     * @param relativeX Posición X relativa al contenedor.
     * @param relativeY Posición Y relativa al contenedor.
     */
    public void addChild(AbstractWidget widget, int relativeX, int relativeY) {
        widget.setX(relativeX);
        widget.setY(relativeY);
        this.children.add(widget);
    }
    
    public void addChild(AbstractWidget widget) {
        this.children.add(widget);
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(gui, mouseX, mouseY, partialTick);
        if (this.renderer != null) {
            this.renderer.render(gui, this, mouseX, mouseY, partialTick);
        }
    }

    public void defaultRender(GuiGraphics gui, AbstractWidget widget, int mouseX, int mouseY, float partialTick) {
        if (!this.visible) return;

        // Renderizado: Movemos temporalmente los hijos a coordenadas absolutas
        // para dibujarlos en la posición correcta sin usar translate.
        for (AbstractWidget child : children) {
            int relativeX = child.getX();
            int relativeY = child.getY();
            
            child.setX(this.getX() + relativeX);
            child.setY(this.getY() + relativeY);
            
            child.render(gui, mouseX, mouseY, partialTick);
            
            child.setX(relativeX);
            child.setY(relativeY);
        }
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
    }

    public boolean isMouseOver(double mouseX, double mouseY) {
        return this.visible && mouseX >= (double)this.getX() && mouseY >= (double)this.getY() && mouseX < (double)(this.getX() + this.getWidth()) && mouseY < (double)(this.getY() + this.getHeight());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isMouseOver(mouseX, mouseY)) return false;
        
        // Eventos: Pasamos coordenadas relativas.
        // Como los hijos tienen coordenadas relativas (child.getX()),
        // la comparación (mouseX - this.getX()) vs child.getX() es correcta.
        double relativeMouseX = mouseX - this.getX();
        double relativeMouseY = mouseY - this.getY();

        for (GuiEventListener child : children) {
            if (child.mouseClicked(relativeMouseX, relativeMouseY, button)) {
                if (!(child instanceof AbstractWidget abstractWidget) || abstractWidget.active) {
                    this.setFocused(child);
                }
                return true;
            }
        }
        return false;
    }
    
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.getFocused() != null) {
            double relativeMouseX = mouseX - this.getX();
            double relativeMouseY = mouseY - this.getY();
            return this.getFocused().mouseReleased(relativeMouseX, relativeMouseY, button);
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.getFocused() != null) {
            double relativeMouseX = mouseX - this.getX();
            double relativeMouseY = mouseY - this.getY();
            return this.getFocused().mouseDragged(relativeMouseX, relativeMouseY, button, dragX, dragY);
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY)) return false;

        double relativeMouseX = mouseX - this.getX();
        double relativeMouseY = mouseY - this.getY();

        for (GuiEventListener child : children) {
            if (child.mouseScrolled(relativeMouseX, relativeMouseY, scrollX, scrollY)) {
                return true;
            }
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

     public List<? extends GuiEventListener> children() { return children; }
     public boolean isDragging() { return this.isDragging; }
     public void setDragging(boolean dragging) { this.isDragging = dragging; }
     @Nullable public GuiEventListener getFocused() { return this.focused; }
     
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

    public void setRenderer(IWidgetRenderer renderer) { this.renderer = renderer; }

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
        return this.getX() + candidate.getX();
    }

    private double candidateMaxX(AbstractWidget candidate) {
        return candidateMinX(candidate) + candidate.getWidth();
    }

    private double candidateMinY(AbstractWidget candidate) {
        return this.getY() + candidate.getY();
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
            return new UiNavigationRect(this.getX() + child.getX(), this.getY() + child.getY(), child.getWidth(), child.getHeight());
        }
        return new UiNavigationRect(this.getX(), this.getY(), this.getWidth(), this.getHeight());
    }

    public static class Builder {
        private final ContainerWidget instance;
        public Builder(int x, int y, int width, int height) { this.instance = new ContainerWidget(x, y, width, height); }
        
        public Builder withEffect(boolean effect) {
            instance.setEffect(effect);
            return this;
        }

        public Builder withRenderer(IWidgetRenderer renderer) {
            instance.setRenderer(renderer);
            return this;
        }
        
        public ContainerWidget build() { return instance; }
    }
}
