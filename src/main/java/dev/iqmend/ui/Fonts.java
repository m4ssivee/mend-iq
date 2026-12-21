package dev.iqmend.ui;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** Bundled TrueType faces, each in several rasterization tiers so text stays sharp at any GUI scale. */
public final class Fonts {
    private static final int[] UI_TIERS = {8, 10, 12, 14, 17, 20, 24, 28};
    private static final int[] HEADING_TIERS = {12, 14, 17, 20, 24, 28, 34, 40, 48, 56, 68};

    public enum Face {
        UI("ui", UI_TIERS, 0.7275f),
        UI_BOLD("ui_bold", UI_TIERS, 0.7275f),
        BOLD("bold", HEADING_TIERS, 0.73f);

        final float capHeight;
        private final int[] tiers;
        private final Style[] styles;
        private final Map<String, Shaped>[] caches;

        @SuppressWarnings("unchecked")
        Face(String file, int[] tiers, float capHeight) {
            this.tiers = tiers;
            this.capHeight = capHeight;
            this.styles = new Style[tiers.length];
            this.caches = new Map[tiers.length];
            for (int i = 0; i < tiers.length; i++) {
                var id = Identifier.fromNamespaceAndPath("iq_mend", tiers[i] == 20 ? file : file + "_" + tiers[i]);
                styles[i] = fontStyle(id);
                caches[i] = new LinkedHashMap<>(64, 0.75f, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<String, Shaped> eldest) {
                        return size() > 256;
                    }
                };
            }
        }

        int tier(float pixelsPerEm) {
            int best = 0;
            for (int i = 1; i < tiers.length; i++) {
                if (tiers[i] <= pixelsPerEm * 1.04f) best = i;
            }
            return best;
        }
    }

    record Shaped(FormattedCharSequence text, float width) {}

    private Fonts() {}

    public static Style fontStyle(Identifier id) {
        //? if >=1.21.9 {
        return Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(id));
        //?} else {
        /*return Style.EMPTY.withFont(id);
        *///?}
    }

    static Font font() {
        return Minecraft.getInstance().font;
    }

    static Shaped shaped(Face face, int tier, String s) {
        var cache = face.caches[tier];
        var hit = cache.get(s);
        if (hit == null) {
            var text = FormattedCharSequence.forward(s, face.styles[tier]);
            hit = new Shaped(text, font().getSplitter().stringWidth(text));
            cache.put(s, hit);
        }
        return hit;
    }
}
