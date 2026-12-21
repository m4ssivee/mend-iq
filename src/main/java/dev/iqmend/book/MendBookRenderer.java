package dev.iqmend.book;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.render.SpecialGuiElementRenderer;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.BookModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Same pose as the enchanting table screen's book, but pivoting on the middle of the element. */
public final class MendBookRenderer extends SpecialGuiElementRenderer<MendBookState> {
    public MendBookRenderer(VertexConsumerProvider.Immediate vertexConsumers) {
        super(vertexConsumers);
    }

    @Override
    public Class<MendBookState> getElementClass() {
        return MendBookState.class;
    }

    @Override
    protected void render(MendBookState state, MatrixStack matrices) {
        MinecraftClient.getInstance().gameRenderer.getDiffuseLighting().setShaderLights(DiffuseLighting.Type.ENTITY_IN_UI);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(25));
        float open = state.open();
        matrices.translate((1 - open) * 0.2f, (1 - open) * 0.1f, (1 - open) * 0.25f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-(1 - open) * 90 - 90));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
        float flip = state.flip();
        float left = MathHelper.clamp(MathHelper.fractionalPart(flip + 0.25f) * 1.6f - 0.3f, 0, 1);
        float right = MathHelper.clamp(MathHelper.fractionalPart(flip + 0.75f) * 1.6f - 0.3f, 0, 1);
        BookModel model = state.bookModel();
        model.setAngles(new BookModel.BookModelState(0, left, right, open));
        var buffer = vertexConsumers.getBuffer(model.getLayer(state.texture()));
        model.render(matrices, buffer, 0xF000F0, OverlayTexture.DEFAULT_UV);
    }

    @Override
    protected float getYOffset(int height, int windowScale) {
        return height / 2f;
    }

    @Override
    protected String getName() {
        return "mend_iq_book";
    }
}
