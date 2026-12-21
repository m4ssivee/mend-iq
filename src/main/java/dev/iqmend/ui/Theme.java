package dev.iqmend.ui;

/** Mend IQ colors: XP green on a dark enchanting-table backdrop. */
public final class Theme {
    public static final int WINDOW = 0xEB0C130F;
    public static final int ACCENT = 0xFF7FD64B;
    public static final int ACCENT_HOVER = 0xFF98E866;
    public static final int ACCENT_SOFT = 0xFFC2F09E;
    public static final int ACTIVE_TEXT = 0xFFDDF8C8;
    public static final int TEXT = 0xFFF3F4F8;
    public static final int TEXT_SOFT = 0xFFC8D3CB;
    public static final int TEXT_DIM = 0xFF9EAAA2;
    public static final int RAIL_TEXT = 0xFFB2BDB5;
    public static final int CAPTION = 0xFF7F9A86;
    public static final int CARD = 0xFF131B16;
    public static final int CARD_HOVER = 0xFF1A251E;
    public static final int LINE = 0x12FFFFFF;
    public static final int ON_ACCENT = 0xFF0C1A06;
    public static final int GREEN = 0xFFE8D36A;

    private Theme() {}

    public static int alpha(int argb, float alpha) {
        int a = Math.round(Math.clamp(alpha, 0f, 1f) * 255f);
        return a << 24 | argb & 0xFFFFFF;
    }

    public static int fade(int argb, float factor) {
        int a = Math.round((argb >>> 24) * Math.clamp(factor, 0f, 1f));
        return a << 24 | argb & 0xFFFFFF;
    }

    public static int white(float alpha) {
        return alpha(0xFFFFFF, alpha);
    }

    public static int mix(int a, int b, float t) {
        float u = Math.clamp(t, 0f, 1f);
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int ca = a >>> shift & 0xFF;
            int cb = b >>> shift & 0xFF;
            out |= Math.round(ca + (cb - ca) * u) << shift;
        }
        return out;
    }
}
