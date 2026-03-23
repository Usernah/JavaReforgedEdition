package net.alnv.javareforged.LocalPLayerAPI.split;

public enum ViewportLayout {
    SINGLE(1, "single"),
    TWO_VERTICAL(2, "two_vertical"),
    TWO_HORIZONTAL(2, "two_horizontal"),
    THREE_GRID(3, "three_grid"),
    FOUR_GRID(4, "four_grid");

    private final int slots;
    private final String id;

    ViewportLayout(int slots, String id) {
        this.slots = slots;
        this.id = id;
    }

    public int slots() {
        return this.slots;
    }

    public String id() {
        return this.id;
    }

    public static ViewportLayout forContextCount(int contextCount) {
        return switch (Math.max(1, contextCount)) {
            case 1 -> SINGLE;
            case 2 -> TWO_VERTICAL;
            case 3 -> THREE_GRID;
            default -> FOUR_GRID;
        };
    }

    public Viewport viewportFor(int index, int width, int height) {
        int splitWidth = width - (width & 1);
        int splitHeight = height - (height & 1);
        return switch (this) {
            case SINGLE -> index == 0 ? Viewport.full(width, height) : new Viewport(0, 0, 0, 0);
            case TWO_VERTICAL -> switch (index) {
                case 0 -> new Viewport(0, 0, splitWidth / 2, height);
                case 1 -> new Viewport(splitWidth / 2, 0, splitWidth / 2, height);
                default -> new Viewport(0, 0, 0, 0);
            };
            case TWO_HORIZONTAL -> switch (index) {
                case 0 -> new Viewport(0, 0, width, splitHeight / 2);
                case 1 -> new Viewport(0, splitHeight / 2, width, splitHeight / 2);
                default -> new Viewport(0, 0, 0, 0);
            };
            case THREE_GRID -> {
                int halfWidth = splitWidth / 2;
                int halfHeight = splitHeight / 2;
                yield switch (index) {
                    case 0 -> new Viewport(0, 0, halfWidth, halfHeight);
                    case 1 -> new Viewport(halfWidth, 0, halfWidth, halfHeight);
                    case 2 -> new Viewport(0, halfHeight, halfWidth, halfHeight);
                    default -> new Viewport(0, 0, 0, 0);
                };
            }
            case FOUR_GRID -> {
                int halfWidth = splitWidth / 2;
                int halfHeight = splitHeight / 2;
                yield switch (index) {
                    case 0 -> new Viewport(0, 0, halfWidth, halfHeight);
                    case 1 -> new Viewport(halfWidth, 0, halfWidth, halfHeight);
                    case 2 -> new Viewport(0, halfHeight, halfWidth, halfHeight);
                    case 3 -> new Viewport(halfWidth, halfHeight, halfWidth, halfHeight);
                    default -> new Viewport(0, 0, 0, 0);
                };
            }
        };
    }
}
