package net.alnv.javareforged.ui.navigation;

import net.minecraft.client.gui.components.AbstractWidget;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class UiNavigation {
    private UiNavigation() {
    }

    public static boolean isFocusable(@Nullable AbstractWidget widget) {
        if (widget == null || !widget.visible) {
            return false;
        }
        if (widget instanceof UiFocusContainer focusContainer) {
            return focusContainer.hasFocusableDescendants();
        }
        return widget.active;
    }

    public static boolean focusInto(AbstractWidget widget, UiAction action, @Nullable AbstractWidget origin) {
        if (widget instanceof UiFocusContainer focusContainer) {
            return focusContainer.focusEntry(action, origin);
        }
        return true;
    }

    public static boolean hasFocusableWidgets(List<? extends AbstractWidget> widgets) {
        for (AbstractWidget widget : widgets) {
            if (isFocusable(widget)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    public static AbstractWidget findEntryCandidate(List<? extends AbstractWidget> widgets, UiAction action) {
        AbstractWidget best = null;
        for (AbstractWidget candidate : widgets) {
            if (!isFocusable(candidate)) {
                continue;
            }
            if (best == null || compareEntry(candidate, best, action) < 0) {
                best = candidate;
            }
        }
        return best;
    }

    @Nullable
    public static AbstractWidget findNextCandidate(List<? extends AbstractWidget> widgets, @Nullable AbstractWidget current, UiAction action) {
        if (!action.isDirectional()) {
            return null;
        }
        if (current == null || !isFocusable(current)) {
            return findEntryCandidate(widgets, action);
        }

        boolean preferBeam = hasBeamCandidate(widgets, current, action);
        AbstractWidget best = null;
        for (AbstractWidget candidate : widgets) {
            if (candidate == current || !isFocusable(candidate) || !isCandidateInDirection(current, candidate, action)) {
                continue;
            }
            if (preferBeam && !isInBeam(current, candidate, action)) {
                continue;
            }
            if (best == null || compareDirectional(current, candidate, best, action) < 0) {
                best = candidate;
            }
        }
        return best;
    }

    private static boolean isCandidateInDirection(AbstractWidget current, AbstractWidget candidate, UiAction action) {
        UiNavigationRect currentRect = navigationOrigin(current);
        double dx = centerX(candidate) - currentRect.centerX();
        double dy = centerY(candidate) - currentRect.centerY();
        return switch (action) {
            case MOVE_UP -> dy < 0.0;
            case MOVE_DOWN -> dy > 0.0;
            case MOVE_LEFT -> dx < 0.0;
            case MOVE_RIGHT -> dx > 0.0;
            default -> false;
        };
    }

    private static boolean hasBeamCandidate(List<? extends AbstractWidget> widgets, AbstractWidget current, UiAction action) {
        for (AbstractWidget candidate : widgets) {
            if (candidate == current || !isFocusable(candidate) || !isCandidateInDirection(current, candidate, action)) {
                continue;
            }
            if (isInBeam(current, candidate, action)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isInBeam(AbstractWidget current, AbstractWidget candidate, UiAction action) {
        if (action.isHorizontal()) {
            return overlaps(current.getY(), current.getY() + current.getHeight(), candidate.getY(), candidate.getY() + candidate.getHeight());
        }
        if (action.isVertical()) {
            return overlaps(current.getX(), current.getX() + current.getWidth(), candidate.getX(), candidate.getX() + candidate.getWidth());
        }
        return false;
    }

    private static boolean overlaps(double minA, double maxA, double minB, double maxB) {
        return Math.max(minA, minB) < Math.min(maxA, maxB);
    }

    private static int compareDirectional(AbstractWidget current, AbstractWidget candidate, AbstractWidget best, UiAction action) {
        double candidatePrimary = primaryDistance(current, candidate, action);
        double bestPrimary = primaryDistance(current, best, action);
        int primaryCompare = Double.compare(candidatePrimary, bestPrimary);
        if (primaryCompare != 0) {
            return primaryCompare;
        }

        double candidateSecondary = secondaryDistance(current, candidate, action);
        double bestSecondary = secondaryDistance(current, best, action);
        int secondaryCompare = Double.compare(candidateSecondary, bestSecondary);
        if (secondaryCompare != 0) {
            return secondaryCompare;
        }

        return compareEntry(candidate, best, action);
    }

    private static int compareEntry(AbstractWidget candidate, AbstractWidget best, UiAction action) {
        return switch (action) {
            case MOVE_UP -> compareDescending(centerY(candidate), centerY(best), centerX(candidate), centerX(best));
            case MOVE_LEFT -> compareDescending(centerX(candidate), centerX(best), centerY(candidate), centerY(best));
            case MOVE_RIGHT -> compareAscending(centerX(candidate), centerX(best), centerY(candidate), centerY(best));
            case MOVE_DOWN, ACCEPT, CANCEL, BACK, PAUSE -> compareAscending(centerY(candidate), centerY(best), centerX(candidate), centerX(best));
        };
    }

    private static int compareAscending(double candidatePrimary, double bestPrimary, double candidateSecondary, double bestSecondary) {
        int primaryCompare = Double.compare(candidatePrimary, bestPrimary);
        if (primaryCompare != 0) {
            return primaryCompare;
        }
        return Double.compare(candidateSecondary, bestSecondary);
    }

    private static int compareDescending(double candidatePrimary, double bestPrimary, double candidateSecondary, double bestSecondary) {
        int primaryCompare = Double.compare(bestPrimary, candidatePrimary);
        if (primaryCompare != 0) {
            return primaryCompare;
        }
        return Double.compare(candidateSecondary, bestSecondary);
    }

    private static double primaryDistance(AbstractWidget current, AbstractWidget candidate, UiAction action) {
        UiNavigationRect currentRect = navigationOrigin(current);
        return switch (action) {
            case MOVE_UP -> currentRect.centerY() - centerY(candidate);
            case MOVE_DOWN -> centerY(candidate) - currentRect.centerY();
            case MOVE_LEFT -> currentRect.centerX() - centerX(candidate);
            case MOVE_RIGHT -> centerX(candidate) - currentRect.centerX();
            default -> Double.MAX_VALUE;
        };
    }

    private static double secondaryDistance(AbstractWidget current, AbstractWidget candidate, UiAction action) {
        UiNavigationRect currentRect = navigationOrigin(current);
        return action.isVertical()
                ? Math.abs(centerX(candidate) - currentRect.centerX())
                : Math.abs(centerY(candidate) - currentRect.centerY());
    }

    public static UiNavigationRect navigationOrigin(AbstractWidget widget) {
        if (widget instanceof UiNavigationAnchorProvider provider) {
            return provider.uiNavigationAnchor();
        }
        return new UiNavigationRect(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight());
    }

    private static double centerX(AbstractWidget widget) {
        return widget.getX() + (widget.getWidth() / 2.0);
    }

    private static double centerY(AbstractWidget widget) {
        return widget.getY() + (widget.getHeight() / 2.0);
    }
}
