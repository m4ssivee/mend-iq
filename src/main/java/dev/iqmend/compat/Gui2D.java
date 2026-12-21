package dev.iqmend.compat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
//? if >=26.4 {
/*import net.minecraft.client.gui.GuiPipeline;
*///?} else if >=26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
*///?} else if >=1.21.6 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
//?} else if >=1.21.2 {
/*import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
*///?} else {
/*import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Matrix4f;
*///?}

/**
 * 2D GUI drawing that changed in 1.21.6: from then on {@code GuiGraphics.pose()} is a 2D {@code Matrix3x2fStack}, the GUI
 * is collected into strata and textures are drawn with a pipeline. Before (1.21.5) the pose is a {@code PoseStack},
 * drawing is immediate (a new stratum = flush what was drawn) and blit takes a render type factory.
 */
@Environment(EnvType.CLIENT)
public final class Gui2D {
    /** First argument of {@code GuiGraphics.blit} for plain translucent textured quads (from 1.21.2; a GuiPipeline from 26.4). */
    //? if >=26.4 {
    /*private static final GuiPipeline TEXTURED = GuiPipeline.TEXTURED;
    *///?} else if >=1.21.6 {
    private static final RenderPipeline TEXTURED = RenderPipelines.GUI_TEXTURED;
    //?} else if >=1.21.2 {
    /*private static final Function<Identifier, RenderType> TEXTURED = RenderType::guiTextured;
    *///?}

    private Gui2D() {
    }

    /** Draws the texture region (u, v, w, h) of a texW x texH texture at (x, y), tinted with {@code argb}. */
    public static void blit(GuiGraphics g, Identifier texture, int x, int y, float u, float v, int w, int h, int texW, int texH, int argb) {
        blit(g, texture, x, y, u, v, w, h, w, h, texW, texH, argb);
    }

    /**
     * Draws the texture region (u, v, regionW, regionH) stretched to w x h at (x, y), tinted with {@code argb}. Before
     * 1.21.2 blit has no colour and no render type: the tint is the shader colour, with blending switched on around it.
     */
    public static void blit(
        GuiGraphics g, Identifier texture, int x, int y, float u, float v, int w, int h, int regionW, int regionH, int texW, int texH, int argb
    ) {
        //? if >=1.21.2 {
        g.blit(TEXTURED, texture, x, y, u, v, w, h, regionW, regionH, texW, texH, argb);
        //?} else {
        /*g.setColor((argb >> 16 & 255) / 255.0F, (argb >> 8 & 255) / 255.0F, (argb & 255) / 255.0F, (argb >>> 24) / 255.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(texture, x, y, w, h, u, v, regionW, regionH, texW, texH);
        RenderSystem.disableBlend();
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        *///?}
    }

    /** Draws a GUI sprite (from the gui atlas) stretched to w x h at (x, y). */
    public static void sprite(GuiGraphics g, Identifier sprite, int x, int y, int w, int h) {
        //? if >=1.21.2 {
        g.blitSprite(TEXTURED, sprite, x, y, w, h);
        //?} else {
        /*RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blitSprite(sprite, x, y, w, h);
        RenderSystem.disableBlend();
        *///?}
    }

    /** Draws the region (u, v, w, h) of a spriteW x spriteH GUI sprite at (x, y). */
    public static void sprite(GuiGraphics g, Identifier sprite, int spriteW, int spriteH, int u, int v, int x, int y, int w, int h) {
        //? if >=1.21.2 {
        g.blitSprite(TEXTURED, sprite, spriteW, spriteH, u, v, x, y, w, h);
        //?} else {
        /*RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blitSprite(sprite, spriteW, spriteH, u, v, x, y, w, h);
        RenderSystem.disableBlend();
        *///?}
    }

    //? if >=1.21.9 {
    public static void atlasSprite(GuiGraphics g, net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, int x, int y, int w, int h) {
        g.blitSprite(TEXTURED, sprite, x, y, w, h);
    }
    //?}

    public static void push(GuiGraphics g) {
        //? if >=1.21.6 {
        g.pose().pushMatrix();
        //?} else {
        /*g.pose().pushPose();
        *///?}
    }

    public static void pop(GuiGraphics g) {
        //? if >=1.21.6 {
        g.pose().popMatrix();
        //?} else {
        /*g.pose().popPose();
        *///?}
    }

    public static void translate(GuiGraphics g, float x, float y) {
        //? if >=1.21.6 {
        g.pose().translate(x, y);
        //?} else {
        /*g.pose().translate(x, y, 0.0F);
        *///?}
    }

    public static void scale(GuiGraphics g, float x, float y) {
        //? if >=1.21.6 {
        g.pose().scale(x, y);
        //?} else {
        /*g.pose().scale(x, y, 1.0F);
        *///?}
    }

    /** Rotates by {@code radians} in the screen plane (same direction on every version). */
    public static void rotate(GuiGraphics g, float radians) {
        //? if >=1.21.6 {
        g.pose().rotate(radians);
        //?} else {
        /*g.pose().last().pose().rotateZ(radians);
        *///?}
    }

    /** The current 2D transform (a copy before 1.21.6, taken from the PoseStack's 4x4 matrix). */
    public static Matrix3x2f matrix(GuiGraphics g) {
        //? if >=1.21.6 {
        return g.pose();
        //?} else {
        /*Matrix4f m = g.pose().last().pose();
        return new Matrix3x2f(m.m00(), m.m01(), m.m10(), m.m11(), m.m30(), m.m31());
        *///?}
    }

    /** Draws what follows above everything drawn so far in this frame (1.21.6+ strata; a flush before). */
    public static void nextStratum(GuiGraphics g) {
        //? if >=1.21.6 {
        g.nextStratum();
        //?} else {
        /*g.flush();
        *///?}
    }

    /** Blurs what was drawn before (the world) behind what follows. */
    public static void blurBehind(GuiGraphics g) {
        //? if >=1.21.6 {
        g.blurBeforeThisStratum();
        //?} else if >=1.21.2 {
        /*g.flush();
        Minecraft.getInstance().gameRenderer.processBlurEffect();
        *///?} else {
        /*// As 1.21.1's Screen.renderBlurredBackground: the blur pass takes the partial tick and leaves its own target bound.
        g.flush();
        Minecraft mc = Minecraft.getInstance();
        mc.gameRenderer.processBlurEffect(mc.getTimer().getGameTimeDeltaPartialTick(true));
        mc.getMainRenderTarget().bindWrite(false);
        *///?}
    }

    /**
     * Whether text in this colour shows at all. Up to 1.21.5 the font draws colours with an alpha below 4 fully
     * opaque (it took them for RGB without alpha), so such nearly invisible text is skipped there.
     */
    public static boolean textVisible(int argb) {
        //? if >=1.21.6 {
        return argb >>> 24 != 0;
        //?} else {
        /*return argb >>> 24 >= 4;
        *///?}
    }

    /**
     * Clips what follows to the rectangle, given in the current (transformed) GUI coordinates. From 1.21.4 the game
     * applies the pose to the scissor rectangle itself; before, it is transformed here the same way.
     */
    public static void scissor(GuiGraphics g, int x1, int y1, int x2, int y2) {
        //? if >=1.21.4 {
        g.enableScissor(x1, y1, x2, y2);
        //?} else {
        /*Matrix4f m = g.pose().last().pose();
        org.joml.Vector3f a = m.transformPosition(x1, y1, 0.0F, new org.joml.Vector3f());
        org.joml.Vector3f b = m.transformPosition(x2, y2, 0.0F, new org.joml.Vector3f());
        g.enableScissor((int)Math.floor(Math.min(a.x, b.x)), (int)Math.floor(Math.min(a.y, b.y)),
            (int)Math.floor(Math.max(a.x, b.x)), (int)Math.floor(Math.max(a.y, b.y)));
        *///?}
    }

    /** The GUI scale factor (an int from 1.21.6, a double before). */
    public static int guiScale() {
        //? if >=1.21.6 {
        return Minecraft.getInstance().getWindow().getGuiScale();
        //?} else {
        /*return (int)Math.round(Minecraft.getInstance().getWindow().getGuiScale());
        *///?}
    }
}
