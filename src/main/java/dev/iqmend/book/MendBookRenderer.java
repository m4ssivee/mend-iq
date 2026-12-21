package dev.iqmend.book;

//? if >=1.21.6 {
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
//? if >=26.2 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
*///?} else {
import net.minecraft.client.renderer.MultiBufferSource;
//?}

/** Same pose as the enchanting table screen's book, but pivoting on the middle of the element. */
public final class MendBookRenderer extends PictureInPictureRenderer<MendBookState> {
    //? if >=26.2 {
    /*public MendBookRenderer() {
        super();
    }
    *///?} else {
    public MendBookRenderer(MultiBufferSource.BufferSource vertexConsumers) {
        super(vertexConsumers);
    }
    //?}

    @Override
    public Class<MendBookState> getRenderStateClass() {
        return MendBookState.class;
    }

    @Override
    //? if >=26.2 {
    /*protected void renderToTexture(MendBookState state, PoseStack matrices, SubmitNodeCollector collector) {
        Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
    *///?} else {
    protected void renderToTexture(MendBookState state, PoseStack matrices) {
        Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
    //?}
        BookDraw.rotate(matrices, Axis.YP.rotationDegrees(180));
        BookDraw.pose(matrices, state.open());
        //? if >=26.2 {
        /*BookDraw.submit(collector, state.bookModel(), state.texture(), matrices, state.open(), state.flip());
        *///?} else {
        BookDraw.setup(state.bookModel(), state.open(), state.flip());
        var buffer = bufferSource.getBuffer(state.bookModel().renderType(state.texture()));
        state.bookModel().renderToBuffer(matrices, buffer, 0xF000F0, OverlayTexture.NO_OVERLAY);
        //?}
    }

    @Override
    protected float getTranslateY(int height, int windowScale) {
        return height / 2f;
    }

    @Override
    protected String getTextureLabel() {
        return "mend_iq_book";
    }
}
//?} else {
/*/^* Not used before 1.21.6: the book is drawn straight into the GUI there. ^/
final class MendBookRenderer {
}
*///?}
