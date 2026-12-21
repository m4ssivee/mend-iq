package dev.iqmend.book;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
//? if >=26.2 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
*///?}
//? if >=1.21.6 {
import dev.iqmend.mixin.DrawContextAccessor;
//?} else {
/*import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.client.renderer.texture.OverlayTexture;
*///?}

/** The enchanting table's book, drawn into the GUI on every version. */
public final class BookDraw {
    private BookDraw() {}

    /** The enchanting screen's book pose for an opening amount (after the view rotation). */
    static void pose(PoseStack matrices, float open) {
        rotate(matrices, Axis.XP.rotationDegrees(25));
        matrices.translate((1 - open) * 0.2f, (1 - open) * 0.1f, (1 - open) * 0.25f);
        rotate(matrices, Axis.YP.rotationDegrees(-(1 - open) * 90 - 90));
        rotate(matrices, Axis.XP.rotationDegrees(180));
    }

    private static float frac(float x) {
        return x - (float) Math.floor(x);
    }

    /** 26.3 replaced PoseStack.mulPose(Quaternionf) with rotate. */
    static void rotate(PoseStack matrices, org.joml.Quaternionf q) {
        //? if >=26.3 {
        /*matrices.rotate(q);
        *///?} else {
        matrices.mulPose(q);
        //?}
    }

    static float left(float flip) {
        return Math.clamp(frac(flip + 0.25f) * 1.6f - 0.3f, 0f, 1f);
    }

    static float right(float flip) {
        return Math.clamp(frac(flip + 0.75f) * 1.6f - 0.3f, 0f, 1f);
    }

    //? if <26.2 {
    static void setup(BookModel model, float open, float flip) {
        //? if >=26.1 {
        /*model.setupAnim(BookModel.State.forAnimation(0, left(flip), right(flip), open));
        *///?} else if >=1.21.9 {
        model.setupAnim(new BookModel.State(0, left(flip), right(flip), open));
        //?} else {
        /*model.setupAnim(0, left(flip), right(flip), open);
        *///?}
    }
    //?} else {
    /*static void submit(SubmitNodeCollector collector, BookModel model, Identifier texture, PoseStack matrices, float open, float flip) {
        var state = BookModel.State.forAnimation(0, left(flip), right(flip), open);
        //? if >=26.3 {
        /^collector.submitModel(model, state, matrices, texture, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
        ^///?} else {
        collector.submitModel(model, state, matrices, texture, 0xF000F0, OverlayTexture.NO_OVERLAY, 0, null);
        //?}
    }
    *///?}

    /**
     * Draws the book centered in (x0, y0)-(x1, y1); {@code scale} is GUI units per model unit.
     * From 1.21.6 it is a picture-in-picture element, before it is drawn straight into the GUI.
     */
    public static void draw(GuiGraphics g, BookModel model, Identifier texture, float open, float flip,
                            int x0, int y0, int x1, int y1, float scale) {
        //? if >=26.1 {
        /*((DrawContextAccessor) g).mendIq$state().addPicturesInPictureState(
                new MendBookState(model, texture, open, flip, x0, y0, x1, y1, scale, null));
        *///?} else if >=1.21.6 {
        ((DrawContextAccessor) g).mendIq$state().submitPicturesInPictureState(
                new MendBookState(model, texture, open, flip, x0, y0, x1, y1, scale, null));
        //?} else {
        /*float cx = (x0 + x1) / 2f, cy = (y0 + y1) / 2f;
        g.flush();
        Lighting.setupForEntityInInventory();
        PoseStack matrices = g.pose();
        matrices.pushPose();
        matrices.translate(cx, cy, 100);
        matrices.scale(-scale, scale, scale);
        pose(matrices, open);
        setup(model, open, flip);
        //? if >=1.21.2 {
        g.drawSpecial(buffers -> model.renderToBuffer(matrices, buffers.getBuffer(model.renderType(texture)), 0xF000F0, OverlayTexture.NO_OVERLAY));
        //?} else {
        /^model.renderToBuffer(matrices, g.bufferSource().getBuffer(model.renderType(texture)), 0xF000F0, OverlayTexture.NO_OVERLAY);
        ^///?}
        g.flush();
        matrices.popPose();
        Lighting.setupFor3DItems();
        *///?}
    }
}
