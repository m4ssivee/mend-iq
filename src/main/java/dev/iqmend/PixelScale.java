package dev.iqmend;

import net.minecraft.client.Minecraft;
import dev.iqmend.compat.Pose;
import org.joml.Matrix3x2f;

final class PixelScale {
    static final int AUTO = 0;

    static int maximum(Minecraft client) {
        return client.getWindow().calculateScale(AUTO, client.options.forceUnicodeFont().get());
    }

    static int resolve(int setting, int automatic, int maximum) {
        return setting == AUTO ? Math.clamp(automatic, 1, maximum) : Math.clamp(setting, 1, maximum);
    }

    static int legacyHud(int guiPixels, int percent, int maximum) {
        if (percent == 100) return AUTO;
        return resolve(Math.max(1, density(guiPixels, percent)), guiPixels, maximum);
    }

    static int legacyBottle(int parentPixels, int percent) {
        return Math.clamp(density(parentPixels, percent), 1, parentPixels);
    }

    static float pixelsPerUnit(Pose p, int guiPixels) {
        Matrix3x2f pose = p.matrix();
        return (float) Math.hypot(pose.m00(), pose.m01()) * guiPixels;
    }

    static int bottleDensity(float screenPixels, int bottlePixels, int parentPixels) {
        int maximum = Math.max(1, (int) Math.floor(screenPixels + 0.0001f));
        return Math.clamp(Math.round(screenPixels * bottlePixels / parentPixels), 1, maximum);
    }

    static void alignToScreen(Pose p, int guiPixels, int density) {
        Matrix3x2f pose = p.matrix();
        float width = (float) Math.hypot(pose.m00(), pose.m01());
        float height = (float) Math.hypot(pose.m10(), pose.m11());
        if (width <= 0 || height <= 0) return;
        float units = density / (float) guiPixels;
        p.scale(units / width, units / height);
        p.setTranslation(Math.round(pose.m20() * guiPixels) / (float) guiPixels,
                Math.round(pose.m21() * guiPixels) / (float) guiPixels);
    }

    private static int density(int basePixels, int percent) {
        return Math.round(basePixels * percent / 100.0f);
    }
}
