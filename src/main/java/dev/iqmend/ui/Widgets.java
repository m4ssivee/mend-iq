package dev.iqmend.ui;

import net.minecraft.client.gui.DrawContext;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

/** Lyrica-style controls. All coordinates are in the screen's 1280x720 design space. */
public final class Widgets {
    private Widgets() {}

    public abstract static class Widget {
        public Rect bounds;
        public BooleanSupplier active = () -> true;
        private final Anim hover = new Anim(0);

        protected Widget(Rect bounds) {
            this.bounds = bounds;
        }

        public abstract void render(DrawContext g, double mx, double my, long now);

        protected float hover(double mx, double my, long now) {
            hover.target(active.getAsBoolean() && bounds.contains(mx, my) ? 1 : 0);
            return hover.get(now);
        }

        public boolean mouseClicked(double mx, double my, int button) {
            return false;
        }

        public boolean mouseDragged(double mx, double my) {
            return false;
        }

        public void mouseReleased(double mx, double my) {}
    }

    /** A settings row: bold label and a dim description on the left, the control on the right. */
    public abstract static class Row extends Widget {
        static final float HEIGHT = 58;
        private final String label;
        private final String description;

        Row(Rect bounds, String label, String description) {
            super(bounds);
            this.label = label;
            this.description = description;
        }

        protected abstract float controlWidth();

        protected void drawLabel(DrawContext g, float hover) {
            int faded = active.getAsBoolean() ? Theme.TEXT : Theme.fade(Theme.TEXT, 0.45f);
            float textRoom = bounds.w() - controlWidth() - 40;
            if (hover > 0) Draw.rounded(g, bounds, 8, Theme.white(0.03f * hover));
            if (description.isEmpty()) {
                Draw.text(g, Fonts.Face.UI_BOLD, label, bounds.x() + 16, bounds.centerY() - 7, 14, faded);
            } else {
                Draw.text(g, Fonts.Face.UI_BOLD, label, bounds.x() + 16, bounds.y() + 12, 14, faded);
                Draw.text(g, Fonts.Face.UI, ellipsize(description, 12, textRoom), bounds.x() + 16, bounds.y() + 32, 12,
                        active.getAsBoolean() ? Theme.TEXT_DIM : Theme.fade(Theme.TEXT_DIM, 0.45f));
            }
        }

        static String ellipsize(String s, float size, float room) {
            if (Draw.width(Fonts.Face.UI, s, size) <= room) return s;
            String out = s;
            while (out.length() > 1 && Draw.width(Fonts.Face.UI, out + "...", size) > room) {
                out = out.substring(0, out.length() - 1);
            }
            return out.trim() + "...";
        }
    }

    public static final class ToggleRow extends Row {
        private final BooleanSupplier get;
        private final Consumer<Boolean> set;
        private final Anim on;

        public ToggleRow(Rect bounds, String label, String description, BooleanSupplier get, Consumer<Boolean> set) {
            super(bounds, label, description);
            this.get = get;
            this.set = set;
            this.on = new Anim(get.getAsBoolean() ? 1 : 0);
        }

        @Override
        protected float controlWidth() {
            return 40;
        }

        @Override
        public void render(DrawContext g, double mx, double my, long now) {
            float h = hover(mx, my, now);
            drawLabel(g, h);
            on.target(get.getAsBoolean() ? 1 : 0);
            float t = on.get(now);
            var track = new Rect(bounds.right() - 56, bounds.centerY() - 12, 40, 24);
            int off = Theme.white(0.14f + 0.06f * h);
            int onColor = Theme.mix(Theme.ACCENT, Theme.ACCENT_HOVER, h * 0.5f);
            int color = Theme.mix(off, onColor, t);
            if (!active.getAsBoolean()) color = Theme.fade(color, 0.4f);
            Draw.rounded(g, track, 12, color);
            float kx = track.x() + 3 + 16 * t;
            Draw.rounded(g, new Rect(kx, track.y() + 4, 18, 18), 9, 0x33000000);
            Draw.rounded(g, new Rect(kx, track.y() + 3, 18, 18), 9, active.getAsBoolean() ? 0xFFFFFFFF : 0x99FFFFFF);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 0 || !active.getAsBoolean() || !bounds.contains(mx, my)) return false;
            set.accept(!get.getAsBoolean());
            Sounds.click();
            return true;
        }
    }

    public static final class SliderRow extends Row {
        private static final float TRACK = 220;
        private final int min, max;
        private final IntSupplier get;
        private final IntConsumer set;
        private final IntFunction<String> format;
        private final Runnable released;
        private final Anim grab = new Anim(0);
        private boolean dragging;

        public SliderRow(Rect bounds, String label, String description, int min, int max, IntSupplier get,
                         IntConsumer set, IntFunction<String> format, Runnable released) {
            super(bounds, label, description);
            this.min = min;
            this.max = max;
            this.get = get;
            this.set = set;
            this.format = format;
            this.released = released;
        }

        @Override
        protected float controlWidth() {
            return TRACK + 70;
        }

        private Rect track() {
            return new Rect(bounds.right() - 16 - TRACK, bounds.centerY() - 2, TRACK, 4);
        }

        @Override
        public void render(DrawContext g, double mx, double my, long now) {
            float h = hover(mx, my, now);
            drawLabel(g, h);
            var t = track();
            float frac = (get.getAsInt() - min) / (float) (max - min);
            float kx = t.x() + t.w() * frac;
            String value = format.apply(get.getAsInt());
            float vw = Draw.width(Fonts.Face.UI_BOLD, value, 13);
            Draw.text(g, Fonts.Face.UI_BOLD, value, t.x() - 14 - vw, bounds.centerY() - 6.5f, 13, Theme.ACCENT_SOFT);
            Draw.rounded(g, t, 2, Theme.white(0.12f + 0.04f * h));
            Draw.rounded(g, new Rect(t.x(), t.y(), kx - t.x(), 4), 2, Theme.ACCENT);
            grab.target(dragging ? 1 : h);
            float gr = grab.get(now);
            float halo = 14 + 10 * gr;
            Draw.rounded(g, new Rect(kx - halo / 2, t.centerY() - halo / 2, halo, halo), halo / 2, Theme.alpha(Theme.ACCENT, 0.22f * gr));
            Draw.rounded(g, new Rect(kx - 7, t.centerY() - 6, 14, 14), 7, 0x33000000);
            Draw.rounded(g, new Rect(kx - 7, t.centerY() - 7, 14, 14), 7, 0xFFFFFFFF);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            var t = track();
            if (button != 0 || !active.getAsBoolean()) return false;
            if (mx >= t.x() - 10 && mx <= t.right() + 10 && my >= bounds.y() && my < bounds.bottom()) {
                dragging = true;
                update(mx);
                return true;
            }
            return false;
        }

        @Override
        public boolean mouseDragged(double mx, double my) {
            if (!dragging) return false;
            update(mx);
            return true;
        }

        @Override
        public void mouseReleased(double mx, double my) {
            if (dragging) {
                dragging = false;
                if (released != null) released.run();
            }
        }

        private void update(double mx) {
            var t = track();
            float frac = (float) Math.clamp((mx - t.x()) / t.w(), 0, 1);
            set.accept(Math.round(min + frac * (max - min)));
        }
    }

    /** Segmented choice: one pill per option. */
    public static final class ChoiceRow extends Row {
        private final String[] options;
        private final IntSupplier get;
        private final IntConsumer set;
        private final Anim slide;

        public ChoiceRow(Rect bounds, String label, String description, String[] options, IntSupplier get, IntConsumer set) {
            super(bounds, label, description);
            this.options = options;
            this.get = get;
            this.set = set;
            this.slide = new Anim(get.getAsInt());
        }

        private float cellWidth(int i) {
            return Draw.width(Fonts.Face.UI_BOLD, options[i], 12.5f) + 24;
        }

        @Override
        protected float controlWidth() {
            float w = 8;
            for (int i = 0; i < options.length; i++) w += cellWidth(i);
            return w;
        }

        private Rect[] cells() {
            var cells = new Rect[options.length];
            float x = bounds.right() - 16 - controlWidth() + 4;
            for (int i = 0; i < options.length; i++) {
                float w = cellWidth(i);
                cells[i] = new Rect(x, bounds.centerY() - 13, w, 26);
                x += w;
            }
            return cells;
        }

        @Override
        public void render(DrawContext g, double mx, double my, long now) {
            float h = hover(mx, my, now);
            drawLabel(g, h);
            var cells = cells();
            var outer = new Rect(cells[0].x() - 4, cells[0].y() - 4, controlWidth(), 34);
            Draw.rounded(g, outer, 8, Theme.white(0.05f));
            slide.target(get.getAsInt());
            float s = slide.get(now);
            int lo = (int) Math.floor(s), hi = Math.min(options.length - 1, lo + 1);
            float f = s - lo;
            var a = cells[Math.clamp(lo, 0, options.length - 1)];
            var b = cells[hi];
            var pill = new Rect(a.x() + (b.x() - a.x()) * f, a.y(), a.w() + (b.w() - a.w()) * f, a.h());
            Draw.rounded(g, pill, 6, Theme.ACCENT);
            for (int i = 0; i < options.length; i++) {
                var c = cells[i];
                boolean selected = i == get.getAsInt();
                boolean over = c.contains(mx, my);
                int color = selected ? Theme.ON_ACCENT : over ? Theme.TEXT_SOFT : Theme.TEXT_DIM;
                float tw = Draw.width(Fonts.Face.UI_BOLD, options[i], 12.5f);
                Draw.text(g, Fonts.Face.UI_BOLD, options[i], c.centerX() - tw / 2, c.centerY() - 6.25f, 12.5f, color);
            }
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 0 || !active.getAsBoolean()) return false;
            var cells = cells();
            for (int i = 0; i < cells.length; i++) {
                if (cells[i].contains(mx, my)) {
                    if (get.getAsInt() != i) Sounds.click();
                    set.accept(i);
                    return true;
                }
            }
            return false;
        }
    }

    /** A row whose control is a button that opens something. */
    public static final class ButtonRow extends Row {
        private final Button button;

        public ButtonRow(Rect bounds, String label, String description, String text, Runnable action) {
            super(bounds, label, description);
            float w = Draw.width(Fonts.Face.UI_BOLD, text, 13) + 36;
            this.button = new Button(new Rect(bounds.right() - 16 - w, bounds.centerY() - 15, w, 30), text,
                    Button.Style.SECONDARY, action);
        }

        @Override
        protected float controlWidth() {
            return button.bounds.w();
        }

        @Override
        public void render(DrawContext g, double mx, double my, long now) {
            drawLabel(g, hover(mx, my, now));
            button.active = active;
            button.render(g, mx, my, now);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int b) {
            return button.mouseClicked(mx, my, b);
        }
    }

    public static class Button extends Widget {
        public enum Style { PRIMARY, SECONDARY, GHOST }

        public String label;
        private final Style style;
        private final Runnable action;

        public Button(Rect bounds, String label, Style style, Runnable action) {
            super(bounds);
            this.label = label;
            this.style = style;
            this.action = action;
        }

        @Override
        public void render(DrawContext g, double mx, double my, long now) {
            float h = hover(mx, my, now);
            int text = Theme.TEXT;
            switch (style) {
                case PRIMARY -> {
                    Draw.rounded(g, bounds, 8, Theme.mix(Theme.ACCENT, Theme.ACCENT_HOVER, h * 0.6f));
                    text = Theme.ON_ACCENT;
                }
                case SECONDARY -> {
                    Draw.rounded(g, bounds, 8, Theme.white(0.04f + 0.05f * h));
                    Draw.ring(g, bounds, 8, 1, Theme.white(0.12f + 0.1f * h));
                }
                case GHOST -> Draw.rounded(g, bounds, 8, Theme.white(0.06f * h));
            }
            if (!active.getAsBoolean()) text = Theme.fade(text, 0.4f);
            float tw = Draw.width(Fonts.Face.UI_BOLD, label, 13);
            Draw.text(g, Fonts.Face.UI_BOLD, label, bounds.centerX() - tw / 2, bounds.centerY() - 6.5f, 13, text);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 0 || !active.getAsBoolean() || !bounds.contains(mx, my)) return false;
            Sounds.click();
            action.run();
            return true;
        }
    }
}
