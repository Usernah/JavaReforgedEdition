package net.alnv.javareforged.ui.navigation;

public record UiNavigationRect(double x, double y, double width, double height) {
    public double minX() {
        return this.x;
    }

    public double minY() {
        return this.y;
    }

    public double maxX() {
        return this.x + this.width;
    }

    public double maxY() {
        return this.y + this.height;
    }

    public double centerX() {
        return this.x + (this.width / 2.0);
    }

    public double centerY() {
        return this.y + (this.height / 2.0);
    }
}
