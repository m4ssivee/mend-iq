package dev.iqmend.compat;

import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2f;

/** The GUI pose with one shape on every version (2D matrix stack from 1.21.6, PoseStack before). */
public final class Pose {
    private final GuiGraphics g;

    private Pose(GuiGraphics g) {
        this.g = g;
    }

    public static Pose of(GuiGraphics g) {
        return new Pose(g);
    }

    public Pose push() {
        Gui2D.push(g);
        return this;
    }

    public Pose pop() {
        Gui2D.pop(g);
        return this;
    }

    public Pose translate(float x, float y) {
        Gui2D.translate(g, x, y);
        return this;
    }

    public Pose scale(float x, float y) {
        Gui2D.scale(g, x, y);
        return this;
    }

    public Pose scale(float s) {
        return scale(s, s);
    }

    /** Moves the current transform's origin to (x, y) in GUI units, keeping its scale. */
    public Pose setTranslation(float x, float y) {
        //? if >=1.21.6 {
        g.pose().setTranslation(x, y);
        //?} else {
        /*org.joml.Matrix4f m = g.pose().last().pose();
        m.setTranslation(x, y, m.m32());
        *///?}
        return this;
    }

    /** The current transform (a copy before 1.21.6). */
    public Matrix3x2f matrix() {
        return Gui2D.matrix(g);
    }
}
