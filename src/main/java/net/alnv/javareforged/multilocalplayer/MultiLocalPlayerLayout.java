package net.alnv.javareforged.multilocalplayer;

public final class MultiLocalPlayerLayout {
    private MultiLocalPlayerLayout() {
    }

    public static ViewportRect rectForSlot(int totalInstances, int slot, int hostWidth, int hostHeight) {
        int halfWidth = Math.max(1, hostWidth / 2);
        int halfHeight = Math.max(1, hostHeight / 2);
        return switch (totalInstances) {
            case 2 -> switch (slot) {
                case 0 -> new ViewportRect(0, 0, halfWidth, hostHeight);
                case 1 -> new ViewportRect(halfWidth, 0, Math.max(1, hostWidth - halfWidth), hostHeight);
                default -> new ViewportRect(0, 0, hostWidth, hostHeight);
            };
            case 3 -> switch (slot) {
                case 0 -> new ViewportRect(0, 0, halfWidth, hostHeight);
                case 1 -> new ViewportRect(halfWidth, 0, Math.max(1, hostWidth - halfWidth), halfHeight);
                case 2 -> new ViewportRect(halfWidth, halfHeight, Math.max(1, hostWidth - halfWidth), Math.max(1, hostHeight - halfHeight));
                default -> new ViewportRect(0, 0, hostWidth, hostHeight);
            };
            case 4 -> switch (slot) {
                case 0 -> new ViewportRect(0, 0, halfWidth, halfHeight);
                case 1 -> new ViewportRect(halfWidth, 0, Math.max(1, hostWidth - halfWidth), halfHeight);
                case 2 -> new ViewportRect(0, halfHeight, halfWidth, Math.max(1, hostHeight - halfHeight));
                case 3 -> new ViewportRect(halfWidth, halfHeight, Math.max(1, hostWidth - halfWidth), Math.max(1, hostHeight - halfHeight));
                default -> new ViewportRect(0, 0, hostWidth, hostHeight);
            };
            default -> new ViewportRect(0, 0, hostWidth, hostHeight);
        };
    }

    public static ViewportRect rectForChild(int totalInstances, int childSlot, int hostWidth, int hostHeight) {
        return rectForSlot(totalInstances, childSlot, hostWidth, hostHeight);
    }

    public record ViewportRect(int x, int y, int width, int height) {
    }
}
