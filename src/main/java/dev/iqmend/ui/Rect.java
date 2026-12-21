package dev.iqmend.ui;

public record Rect(float x, float y, float w, float h) {
    public float right() { return x + w; }
    public float bottom() { return y + h; }
    public float centerX() { return x + w / 2; }
    public float centerY() { return y + h / 2; }

    public boolean contains(double px, double py) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    public Rect inset(float d) {
        return new Rect(x + d, y + d, w - 2 * d, h - 2 * d);
    }
}
