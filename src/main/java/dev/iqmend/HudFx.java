package dev.iqmend;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/** Small HUD animations: bottle counts that bounce, a sparkle when a piece is mended, cracks when it's about to break. */
final class HudFx {
    private static final int SLOTS = MendingLoadout.SLOTS.length;
    private static final long BOUNCE_MS = 380, COMPLETE_MS = 1100;
    private static final int[] lastCount = new int[SLOTS];
    private static final int[] lastNeeded = new int[SLOTS];
    private static final long[] bounceAt = new long[SLOTS];
    private static final long[] completeAt = new long[SLOTS];
    private static boolean primed;

    private HudFx() {}

    static void update(int[] counts, int[] needed) {
        long now = System.currentTimeMillis();
        if (counts == null || needed == null) {
            primed = false;
            return;
        }
        for (int i = 0; i < SLOTS; i++) {
            if (primed && counts[i] < lastCount[i]) bounceAt[i] = now;
            if (primed && needed[i] == 0 && lastNeeded[i] > 0) completeAt[i] = now;
            lastCount[i] = counts[i];
            lastNeeded[i] = needed[i];
        }
        primed = true;
    }

    static void reset() {
        primed = false;
    }

    /** Count color for the last three bottles: yellow, orange, red. */
    static int countColor(int count) {
        return switch (count) {
            case 3 -> 0xFFFFE15A;
            case 2 -> 0xFFFFA23C;
            case 1 -> 0xFFFF5A4A;
            default -> 0xFFFFFFFF;
        };
    }

    /** Pushes a bounce and size boost around the bottle estimate; pop the matrix afterwards. */
    static void pushBottle(DrawContext context, int slot, int count, float centerX, float bottom) {
        long now = System.currentTimeMillis();
        float p = Math.min(1f, (now - bounceAt[slot]) / (float) BOUNCE_MS);
        float arc = p < 1f ? (float) Math.sin(p * Math.PI) : 0f;
        float scale = 1f + 0.22f * arc;
        if (count > 0 && count <= 3) scale += 0.18f + 0.05f * (float) Math.sin(now / 140.0);
        var m = context.getMatrices();
        m.pushMatrix();
        m.translate(centerX, bottom - 5 * arc);
        m.scale(scale, scale);
        m.translate(-centerX, -bottom);
    }

    /** Scale for the tick's pop when a piece has just finished. */
    static float tickScale(int slot) {
        float p = (System.currentTimeMillis() - completeAt[slot]) / 280f;
        if (p >= 1f) return 1f;
        if (p <= 0f) return 0f;
        float c = 2.2f, u = p - 1;
        return 1 + (c + 1) * u * u * u + c * u * u;
    }

    /** Green XP sparkles rising out of a slot that was just mended. */
    static void drawComplete(DrawContext context, int slot, int slotLeft, int top, int height) {
        float p = (System.currentTimeMillis() - completeAt[slot]) / (float) COMPLETE_MS;
        if (p <= 0f || p >= 1f) return;
        float fade = 1 - p;
        if (p < 0.3f) {
            int a = (int) (110 * (1 - p / 0.3f));
            context.fill(slotLeft, top, slotLeft + 18, top + height, a << 24 | 0x7FD64B);
        }
        for (int k = 0; k < 9; k++) {
            float speed = 0.6f + ((k * 37) % 10) / 25f;
            float x = slotLeft + 9 + (k - 4) * 1.8f + (float) Math.sin(k * 1.7 + p * 7) * 3;
            float y = top + height - 3 - p * 34 * speed;
            int color = k % 3 == 0 ? 0xE8F86B : k % 3 == 1 ? 0xB4FF5A : 0x7FD64B;
            int a = (int) (255 * fade * Math.min(1f, p * 6));
            int size = k % 4 == 0 ? 2 : 1;
            context.fill((int) x, (int) y, (int) x + size, (int) y + size, a << 24 | color);
        }
    }

    /** Horizontal shake for a piece that's about to break, stronger as it gets closer. */
    static float shake(ItemStack stack) {
        if (!SmartMend.lowDurability(stack)) return 0f;
        float danger = 1f - lowFraction(stack);
        return (float) Math.sin(System.currentTimeMillis() / 22.0) * (0.5f + 0.9f * danger);
    }

    private static float lowFraction(ItemStack stack) {
        float percent = 100f * MendingPlan.remaining(stack) / stack.getMaxDamage();
        return Math.clamp(percent / MendingInfoClient.config.breakWarningPercent, 0f, 1f);
    }

    /** Block-breaking cracks over the item, deeper as durability drops. */
    static void drawCracks(DrawContext context, ItemStack stack, int x, int y) {
        int stage = Math.clamp(3 + Math.round((1f - lowFraction(stack)) * 6), 0, 9);
        var texture = Identifier.ofVanilla("textures/block/destroy_stage_" + stage + ".png");
        context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, 16, 16, 16, 16, 16, 16, 0xD0FFFFFF);
    }
}
