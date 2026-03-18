package net.alnv.javareforged.LocalPLayerAPI.split;

public record Viewport(int x, int y, int width, int height) {
    public static Viewport full(int width, int height) {
        return new Viewport(0, 0, Math.max(0, width), Math.max(0, height));
    }

    public boolean isEmpty() {
        return this.width <= 0 || this.height <= 0;
    }
}
