package dev.iqmend.ui;

import dev.iqmend.compat.Gui2D;
import dev.iqmend.compat.Pose;
import org.joml.Matrix3x2f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/**
 * Smooth rounded shapes and TrueType text for GUI screens, after Lyrica's studio drawing.
 * Shapes are nine-sliced from blurred textures at 1/16 unit precision.
 */
public final class Draw {
    private static final Sheet PANEL = new Sheet(texture("panel"), 136, 136, 0, 0, 64, 136);
    private static final Sheet PILL = new Sheet(texture("pill"), 40, 40, 0, 0, 16, 40);
    private static final float[] RING_FRACTIONS = {0.03f, 0.045f, 0.06f, 0.08f, 0.1f, 0.125f, 0.16f, 0.2f, 0.25f, 0.33f, 0.5f};
    private static final Sheet[] RING_LARGE = ringRow(48, 0);
    private static final Sheet[] RING_SMALL = ringRow(16, 106);
    private static final Sheet[] RING_TINY = ringRow(6, 148);

    private record Sheet(Identifier texture, int texW, int texH, int u, int v, int radius, int cell) {}

    /** Global opacity for everything drawn through this class, used for fades. */
    public static float alpha = 1f;

    private Draw() {}

    private static int a(int argb) {
        return alpha >= 1f ? argb : Theme.fade(argb, alpha);
    }

    public static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath("iq_mend", "textures/gui/" + name + ".png");
    }

    private static Sheet[] ringRow(int radius, int v) {
        int cell = 2 * radius + 8;
        var row = new Sheet[RING_FRACTIONS.length];
        for (int i = 0; i < row.length; i++) {
            row[i] = new Sheet(texture("ring"), 1166, 170, i * (cell + 2), v, radius, cell);
        }
        return row;
    }

    public static void rounded(GuiGraphics g, Rect r, float radius, int argb) {
        argb = a(argb);
        if (r.w() <= 0 || r.h() <= 0 || argb >>> 24 == 0) return;
        float rad = clampRadius(r, radius);
        if (rad < 0.5f) {
            rawFill(g, r.x(), r.y(), r.w(), r.h(), argb);
        } else {
            nine(g, rad * screenScale(g) > 24f ? PANEL : PILL, r, rad, argb, 7, 7);
        }
    }

    public static void ring(GuiGraphics g, Rect r, float radius, float thickness, int argb) {
        argb = a(argb);
        if (r.w() <= 0 || r.h() <= 0 || thickness <= 0 || argb >>> 24 == 0) return;
        float rad = clampRadius(r, radius);
        if (rad < thickness) {
            float t = Math.min(thickness, Math.min(r.w(), r.h()) / 2);
            rawFill(g, r.x(), r.y(), r.w(), t, argb);
            rawFill(g, r.x(), r.bottom() - t, r.w(), t, argb);
            rawFill(g, r.x(), r.y() + t, t, r.h() - 2 * t, argb);
            rawFill(g, r.right() - t, r.y() + t, t, r.h() - 2 * t, argb);
            return;
        }
        float wanted = (float) Math.log(thickness / rad);
        int best = 0;
        for (int i = 1; i < RING_FRACTIONS.length; i++) {
            if (Math.abs(Math.log(RING_FRACTIONS[i]) - wanted) < Math.abs(Math.log(RING_FRACTIONS[best]) - wanted)) best = i;
        }
        float px = rad * screenScale(g);
        var row = px > 24f ? RING_LARGE : px > 9f ? RING_SMALL : RING_TINY;
        nine(g, row[best], r, rad, argb, 7, 7);
    }

    public static void text(GuiGraphics g, Fonts.Face face, String s, float x, float y, float size, int argb) {
        argb = a(argb);
        if (s.isEmpty() || !Gui2D.textVisible(argb)) return;
        var shaped = Fonts.shaped(face, face.tier(size * screenScale(g)), s);
        float k = size / 16f;
        float cap = face.capHeight * 16f * k;
        float top = y + size / 2f + cap / 2f - 7f * k;
        Matrix3x2f m = Gui2D.matrix(g);
        // Snap the baseline to whole screen pixels so glyphs stay crisp.
        if (m.m01 == 0 && m.m10 == 0) {
            int gui = guiScale();
            x = ((float) Math.round((m.m00 * x + m.m20) * gui) / gui - m.m20) / m.m00;
            top = ((float) Math.round((m.m11 * top + m.m21) * gui) / gui - m.m21) / m.m11;
        }
        var p = Pose.of(g);
        p.push();
        p.translate(x, top).scale(k, k);
        //? if >=26.1 {
        /*g.text(Fonts.font(), shaped.text(), 0, 0, argb, false);
        *///?} else {
        g.drawString(Fonts.font(), shaped.text(), 0, 0, argb, false);
        //?}
        p.pop();
    }

    public static float width(Fonts.Face face, String s, float size) {
        if (s.isEmpty()) return 0;
        return Fonts.shaped(face, face.tier(size * 2f), s).width() * size / 16f;
    }

    /** Draws a texture stretched into a rect, tinted. */
    public static void image(GuiGraphics g, Identifier id, Rect r, int texW, int texH, int argb) {
        argb = a(argb);
        var m = Pose.of(g);
        m.push();
        m.translate(r.x(), r.y()).scale(r.w() / texW, r.h() / texH);
        Gui2D.blit(g, id, 0, 0, 0, 0, texW, texH, texW, texH, texW, texH, argb);
        m.pop();
    }

    public static void fill(GuiGraphics g, float x, float y, float w, float h, int argb) {
        rawFill(g, x, y, w, h, a(argb));
    }

    private static void rawFill(GuiGraphics g, float x, float y, float w, float h, int argb) {
        if (w <= 0 || h <= 0 || argb >>> 24 == 0) return;
        var m = Pose.of(g);
        m.push();
        m.translate(x, y).scale(0.0625f, 0.0625f);
        g.fill(0, 0, Math.round(w * 16), Math.round(h * 16), argb);
        m.pop();
    }

    static int guiScale() {
        return Gui2D.guiScale();
    }

    private static float screenScale(GuiGraphics g) {
        Matrix3x2f m = Gui2D.matrix(g);
        return (float) Math.hypot(m.m00, m.m01) * guiScale();
    }

    private static float clampRadius(Rect r, float radius) {
        return Math.max(0, Math.min(radius, Math.min(r.w(), r.h()) / 2));
    }

    private static void nine(GuiGraphics g, Sheet s, Rect r, float rad, int argb, int cols, int rows) {
        int x1 = Math.round(rad * 16), x3 = Math.round(r.w() * 16), x2 = Math.max(x1, x3 - x1);
        int y1 = Math.round(rad * 16), y3 = Math.round(r.h() * 16), y2 = Math.max(y1, y3 - y1);
        int mid = s.cell() - 2 * s.radius();
        var m = Pose.of(g);
        m.push();
        m.translate(r.x(), r.y()).scale(0.0625f, 0.0625f);
        for (int row = 0; row < 3; row++) {
            int top = pick(row, 0, y1, y2), bottom = pick(row, y1, y2, y3);
            if ((rows & 1 << row) == 0 || bottom <= top) continue;
            for (int col = 0; col < 3; col++) {
                int left = pick(col, 0, x1, x2), right = pick(col, x1, x2, x3);
                if ((cols & 1 << col) == 0 || right <= left) continue;
                Gui2D.blit(g, s.texture(), left, top,
                        s.u() + pick(col, 0, s.radius(), s.radius() + mid),
                        s.v() + pick(row, 0, s.radius(), s.radius() + mid),
                        right - left, bottom - top,
                        col == 1 ? mid : s.radius(), row == 1 ? mid : s.radius(),
                        s.texW(), s.texH(), argb);
            }
        }
        m.pop();
    }

    private static int pick(int i, int a, int b, int c) {
        return i == 0 ? a : i == 1 ? b : c;
    }
}
