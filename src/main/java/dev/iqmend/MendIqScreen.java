package dev.iqmend;

import dev.iqmend.compat.Pose;

import com.mojang.blaze3d.platform.InputConstants;
import dev.iqmend.ui.Draw;
import dev.iqmend.ui.Fonts;
import dev.iqmend.ui.Rect;
import dev.iqmend.ui.Sounds;
import dev.iqmend.ui.Theme;
import dev.iqmend.ui.Widgets;
import dev.iqmend.ui.Widgets.Button;
import dev.iqmend.ui.Widgets.ButtonRow;
import dev.iqmend.ui.Widgets.ChoiceRow;
import dev.iqmend.ui.Widgets.SliderRow;
import dev.iqmend.ui.Widgets.ToggleRow;
import dev.iqmend.ui.Widgets.Widget;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.LongSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Mend IQ settings, laid out like Lyrica's studio: a rail of pages, a top bar and cards. */
final class MendIqScreen extends dev.iqmend.compat.InputScreen {
    private static final float W = 1280, H = 720;
    private static final Rect WINDOW = new Rect(52, 36, 1176, 648);
    private static final Rect RAIL = new Rect(53, 37, 204, 646);
    private static final Rect TOP_BAR = new Rect(281, 57, 922, 44);
    private static final Rect CARD = new Rect(281, 117, 560, 544);
    private static final Rect SIDE = new Rect(857, 117, 346, 544);
    private static final float ROW = 58;

    enum Page {
        HUD("Armor HUD", "The armor slots beside your hotbar", new ItemStack(Items.DIAMOND_CHESTPLATE)),
        BOTTLES("XP bottles", "Bottle estimates on the HUD and in your inventory", new ItemStack(Items.EXPERIENCE_BOTTLE)),
        COLORS("Colors", "Number colors and slot tints", new ItemStack(Items.ORANGE_DYE)),
        SMART("Smart mend", "Auto stop, countdown sounds and warnings", new ItemStack(Items.BELL));

        final String title, subtitle;
        final ItemStack icon;

        Page(String title, String subtitle, ItemStack icon) {
            this.title = title;
            this.subtitle = subtitle;
            this.icon = icon;
        }
    }

    private static Page lastPage = Page.HUD;
    private final Screen parent;
    private final MendingConfig config = MendingInfoClient.config;
    private final List<Widget> widgets = new ArrayList<>();
    private final List<Float> separators = new ArrayList<>();
    private Page page = lastPage;
    private Button keyButton;
    private boolean binding;
    private MendingPreview preview;
    private float scale, offsetX, offsetY, previewScale = 1f;
    private int countdownStep = -1;

    // Opening animation: an enchanting book grows towards you, the menu fades in, and the book settles in the rail.
    //? if >=26.1 {
    /*private static final Identifier BOOK_TEXTURE = Identifier.withDefaultNamespace("textures/entity/enchantment/enchanting_table_book.png");
    *///?} else {
    private static final Identifier BOOK_TEXTURE = Identifier.withDefaultNamespace("textures/entity/enchanting_table_book.png");
    //?}
    private static final long GROW = 800, MOVE = 500, FADE_START = 750, FADE = 450;
    static LongSupplier clock = System::currentTimeMillis;
    private BookModel book;
    private long openedAt = -1;
    private boolean settledSound;
    private final dev.iqmend.ui.Anim bookHover = new dev.iqmend.ui.Anim(0);
    private int countdownTicks;

    // Page change: the new page fades in while the rail book flips a page.
    private static final long TURN = 260, CLOSE = 600;
    private long pageChangedAt = -1;
    private int pageWidgetsFrom;
    private float pageFlips;
    // Closing: the menu fades, the book flies back to the middle, shuts and shrinks away.
    private long closingAt = -1;

    MendIqScreen(Screen parent) {
        super(Component.literal("Mend IQ"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        scale = Math.min(width / W, height / H);
        offsetX = (width - W * scale) / 2;
        offsetY = (height - H * scale) / 2;
        int guiPixels = dev.iqmend.compat.Gui2D.guiScale();
        config.migrateScales(guiPixels, PixelScale.maximum(minecraft));
        // The preview is drawn in real GUI pixels; shrink it to fit the side card when the GUI scale is large.
        float availableWidth = (SIDE.w() - 24) * scale;
        float availableHeight = (SIDE.h() - 60) * scale;
        var full = new MendingPreview(minecraft, Math.max(80, (int) availableWidth));
        previewScale = Math.min(1f, availableHeight / full.height());
        preview = previewScale < 1f ? new MendingPreview(minecraft, (int) (availableWidth / previewScale)) : full;
        book = new BookModel(minecraft.getEntityModels().bakeLayer(ModelLayers.BOOK));
        if (openedAt < 0) replayIntro();
        build();
    }

    private void build() {
        widgets.clear();
        separators.clear();
        binding = false;

        // Rail pages.
        float y = RAIL.y() + 108;
        for (var p : Page.values()) {
            var item = new Rect(RAIL.x() + 14, y, RAIL.w() - 29, 44);
            widgets.add(new RailItem(item, p));
            y += 46;
        }

        // Master switch and toggle key at the bottom of the rail.
        var master = new Rect(RAIL.x() + 14, RAIL.bottom() - 124, RAIL.w() - 29, 58);
        var toggle = new ToggleRow(master, "Mend IQ", config.enabled ? "On" : "Off",
                () -> config.enabled, on -> {
                    MendingInfoClient.setEnabled(on);
                    build();
                });
        widgets.add(toggle);
        keyButton = new Button(new Rect(RAIL.x() + 14, RAIL.bottom() - 58, RAIL.w() - 29, 36), keyLabel(),
                Button.Style.SECONDARY, () -> {
                    binding = true;
                    keyButton.label = "Press a key...";
                });
        widgets.add(keyButton);

        // Top bar close button.
        widgets.add(new Button(new Rect(TOP_BAR.right() - 110, TOP_BAR.y() + 4, 110, 36), "Done",
                Button.Style.PRIMARY, this::onClose));

        pageWidgetsFrom = widgets.size();
        rows();
    }

    private void turnPage(Page target) {
        page = target;
        lastPage = target;
        pageChangedAt = clock.getAsLong();
        pageFlips += 1;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1f, 0.8f));
        build();
    }

    private float turnProgress() {
        if (pageChangedAt < 0) return 1f;
        return Math.clamp((clock.getAsLong() - pageChangedAt) / (float) TURN, 0f, 1f);
    }

    private float closeProgress() {
        if (closingAt < 0) return 0f;
        return Math.clamp((clock.getAsLong() - closingAt) / (float) CLOSE, 0f, 1f);
    }

    void replayIntro() {
        openedAt = clock.getAsLong();
        settledSound = false;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.9f, 1f));
    }

    private long elapsed() {
        return clock.getAsLong() - openedAt;
    }

    private float uiAlpha() {
        return Math.clamp((elapsed() - FADE_START) / (float) FADE, 0f, 1f);
    }

    void skipIntro() {
        openedAt = clock.getAsLong() - GROW - MOVE;
    }

    void show(Page target) {
        page = target;
        build();
    }

    void showTurning(Page target) {
        turnPage(target);
    }

    boolean closing() {
        return closingAt >= 0;
    }

    private Rect row(int index) {
        float y = CARD.y() + 12 + index * ROW;
        if (index > 0) separators.add(y);
        return new Rect(CARD.x() + 8, y, CARD.w() - 16, ROW);
    }

    private void rows() {
        int guiPixels = dev.iqmend.compat.Gui2D.guiScale();
        int maximum = PixelScale.maximum(minecraft);
        int hudPixels = PixelScale.resolve(config.hudGuiScale, guiPixels, maximum);
        int i = 0;
        switch (page) {
            case HUD -> {
                add(new ToggleRow(row(i++), "Armor HUD", "Show armor slots and durability beside the hotbar",
                        () -> config.visible, on -> config.visible = on));
                add(new ChoiceRow(row(i++), "Durability", "How each piece's durability is shown",
                        new String[] {"Bar", "Points", "Percent"}, () -> config.display.ordinal(),
                        v -> config.display = MendingConfig.DurabilityDisplay.values()[v]));
                add(scaleRow(row(i++), "HUD scale", "Auto follows your GUI scale", maximum,
                        () -> config.hudGuiScale, v -> config.hudGuiScale = v));
                add(new ButtonRow(row(i++), "Position", "Drag the HUD anywhere on screen", "Move HUD",
                        () -> minecraft.setScreen(new HudPositionScreen(this))))
                        .active = () -> config.enabled && (config.visible || config.hudBottlesVisible);
                add(new ButtonRow(row(i++), "Armor order", "Swap slots or reverse the row", "Edit",
                        () -> minecraft.setScreen(new ArmorOrderScreen(this))));
            }
            case BOTTLES -> {
                add(new ToggleRow(row(i++), "HUD bottles", "Bottle estimates above the armor HUD",
                        () -> config.hudBottlesVisible, on -> config.hudBottlesVisible = on));
                add(scaleRow(row(i++), "HUD bottle size", "Auto matches the armor HUD", hudPixels,
                        () -> config.hudBottleGuiScale, v -> config.hudBottleGuiScale = v));
                add(new ToggleRow(row(i++), "Inventory", "Estimates beside your armor in the inventory",
                        () -> config.inventoryVisible, on -> config.inventoryVisible = on));
                add(scaleRow(row(i++), "Inventory bottle size", "Auto matches the inventory", guiPixels,
                        () -> config.inventoryBottleGuiScale, v -> config.inventoryBottleGuiScale = v));
                add(new ToggleRow(row(i++), "Stack counts", "Put the number on the bottle, like an item stack",
                        () -> config.stackedBottles, on -> config.stackedBottles = on));
                add(new ToggleRow(row(i++), "Bottle glint", "Enchantment shimmer on the bottles",
                        () -> config.bottleGlint, on -> config.bottleGlint = on));
            }
            case COLORS -> {
                add(new ChoiceRow(row(i++), "Color by", "What the numbers and tints show",
                        new String[] {"Durability", "XP priority"}, () -> config.useXpPriority ? 1 : 0,
                        v -> config.useXpPriority = v == 1));
                add(new ToggleRow(row(i++), "HUD tint", "Tint the armor slots on the HUD",
                        () -> config.hudHighlights, on -> config.hudHighlights = on));
                add(new ToggleRow(row(i++), "Inventory tint", "Tint armor in your inventory, even when taken off",
                        () -> config.armorHighlights, on -> config.armorHighlights = on));
                add(new ToggleRow(row(i++), "Zero XP tint", "Tint pieces that need no bottles",
                        () -> config.greenHighlights, on -> config.greenHighlights = on));
                add(new SliderRow(row(i++), "Tint opacity", "", 0, 100, () -> config.highlightOpacity,
                        v -> config.highlightOpacity = v, v -> v + "%", null));
                add(new ButtonRow(row(i++), "XP priority colors", "Five colors from most to zero bottles", "Edit",
                        () -> minecraft.setScreen(new PriorityColorScreen(this, config))));
                add(new ButtonRow(row(i++), "Durability colors", "Vanilla gradient or your own bands", "Edit",
                        () -> minecraft.setScreen(new DurabilityColorScreen(this, config))));
            }
            case SMART -> {
                add(new ToggleRow(row(i++), "Auto stop", "Hold right click; stops once your worn armor is mended",
                        () -> config.autoStop, on -> config.autoStop = on));
                add(new ToggleRow(row(i++), "Countdown sounds", "A click per bottle, deeper near the end, with a countdown",
                        () -> config.sounds, on -> config.sounds = on));
                add(new SliderRow(row(i++), "Volume", "", 0, 100, () -> config.soundVolume,
                        v -> config.soundVolume = v, v -> v + "%", () -> SmartMend.preview(minecraft, 1)))
                        .active = () -> config.enabled && (config.sounds || config.breakWarning);
                add(new ToggleRow(row(i++), "Ticks", "Green tick on armor that needs no more bottles",
                        () -> config.checkmarks, on -> config.checkmarks = on));
                add(new ToggleRow(row(i++), "Need more", "Shows how many bottles you're missing",
                        () -> config.missingLine, on -> config.missingLine = on));
                add(new ToggleRow(row(i++), "Target outline", "Gold outline on the piece you're mending",
                        () -> config.targetHighlight, on -> config.targetHighlight = on));
                add(new ToggleRow(row(i++), "Break warning", "Flashes red with a sound when durability gets low",
                        () -> config.breakWarning, on -> config.breakWarning = on));
                add(new SliderRow(row(i++), "Warn below", "", 1, 50, () -> config.breakWarningPercent,
                        v -> config.breakWarningPercent = v, v -> v + "%", null))
                        .active = () -> config.enabled && config.breakWarning;
                widgets.add(new Button(new Rect(SIDE.x() + 24, SIDE.y() + 200, SIDE.w() - 48, 36),
                        "Play countdown", Button.Style.SECONDARY, () -> {
                            countdownStep = 6;
                            countdownTicks = 0;
                        }));
            }
        }
    }

    private Widget add(Widget widget) {
        if (widget != null) {
            var enabled = widget.active;
            widget.active = () -> config.enabled && enabled.getAsBoolean();
        }
        widgets.add(widget);
        return widget;
    }

    private ChoiceRow scaleRow(Rect bounds, String label, String description, int max,
                               java.util.function.IntSupplier get, java.util.function.IntConsumer set) {
        int count = Math.clamp(max, 1, 6) + 1;
        var options = new String[count];
        options[0] = "Auto";
        for (int v = 1; v < count; v++) options[v] = Integer.toString(v);
        return new ChoiceRow(bounds, label, description, options, () -> Math.clamp(get.getAsInt(), 0, count - 1), set);
    }

    @Override
    public void tick() {
        if (closingAt >= 0 && closeProgress() >= 1f) {
            finishClose();
            return;
        }
        if (countdownStep < 0) return;
        if (countdownTicks-- > 0) return;
        // Six bottles: three normal clicks, then TIK, TUK, TUUUK.
        SmartMend.preview(minecraft, countdownStep);
        countdownTicks = countdownStep <= 3 ? 8 : 5;
        countdownStep--;
        if (countdownStep == 0) countdownStep = -1;
    }

    private String keyLabel() {
        if (config.toggleKey != null) {
            try {
                return "Key: " + InputConstants.getKey(config.toggleKey).getDisplayName().getString();
            } catch (RuntimeException invalid) {
                config.toggleKey = null;
            }
        }
        return "Toggle key: none";
    }

    private double dx(double mouseX) {
        return (mouseX - offsetX) / scale;
    }

    private double dy(double mouseY) {
        return (mouseY - offsetY) / scale;
    }

    @Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        //? if >=26.4 {
        /*if (minecraft.level == null) extractPanorama(context);
        *///?} else {
        if (minecraft.level == null) renderPanorama(context, delta);
        //?}
        //? if >=1.21.6 {
        renderBlurredBackground(context);
        //?} else {
        /*dev.iqmend.compat.Gui2D.blurBehind(context);
        *///?}
        context.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        long now = System.currentTimeMillis();
        double mx = dx(mouseX), my = dy(mouseY);
        float fade = uiAlpha();
        float closing = closeProgress();
        if (fade < 1f || closingAt >= 0) {
            mx = my = -1;
        }
        float out = 1 - easeOut(Math.min(1f, closing * 1.8f));
        Draw.alpha = easeOut(fade) * out;
        // The world dims while the book appears, then the menu takes over.
        float dim = Math.max(1 - Math.clamp((elapsed() - GROW) / (float) MOVE, 0f, 1f),
                closingAt >= 0 ? (float) Math.sin(Math.PI * Math.min(1f, closing * 1.4f)) * 0.8f : 0f);
        if (dim > 0) context.fill(0, 0, width, height, Theme.alpha(0xFF020604, 0.55f * dim));
        var m = Pose.of(context);
        m.push();
        float lift = closingAt >= 0 ? -(1 - out) * 10 : (1 - Draw.alpha) * 14;
        m.translate(offsetX, offsetY + lift * scale).scale(scale, scale);

        Draw.rounded(context, WINDOW, 16, Theme.WINDOW);
        Draw.ring(context, WINDOW, 16, 1, Theme.alpha(Theme.ACCENT, 0.18f));
        drawXpBar(context);
        drawRail(context);
        if (fade > 0) {
            for (int i = 0; i < pageWidgetsFrom; i++) widgets.get(i).render(context, mx, my, now);
        }

        // Everything that belongs to the page turns like a book page, hinged on the card's left edge.
        float turn = turnProgress();
        float base = Draw.alpha;
        boolean turning = turn < 1f;
        Draw.rounded(context, CARD, 10, Theme.CARD);
        Draw.ring(context, CARD, 10, 1, Theme.white(0.05f));
        Draw.rounded(context, SIDE, 10, Theme.CARD);
        Draw.ring(context, SIDE, 10, 1, Theme.white(0.05f));
        if (turning) {
            // Soft fade with a small rise: the new page settles into place.
            m.push();
            m.translate(0, (1 - easeOut(turn)) * 10);
            Draw.alpha = base * easeOut(turn);
        }
        Draw.text(context, Fonts.Face.BOLD, page.title, TOP_BAR.x() + 4, TOP_BAR.y(), 24, Theme.TEXT);
        Draw.text(context, Fonts.Face.UI, page.subtitle, TOP_BAR.x() + 4, TOP_BAR.y() + 34, 13, Theme.TEXT_DIM);

        for (float y : separators) Draw.fill(context, CARD.x() + 24, y, CARD.w() - 48, 1, Theme.LINE);
        if (page == Page.SMART) drawSoundCard(context);

        if (fade > 0) {
            for (int i = pageWidgetsFrom; i < widgets.size(); i++) widgets.get(i).render(context, mx, my, now);
        }
        if (turning) {
            m.pop();
            Draw.alpha = base;
        }
        m.pop();
        Draw.alpha = 1f;

        if (page != Page.SMART && fade >= 1f && !turning && closingAt < 0) drawPreview(context);
        drawBook(context, mouseX, mouseY);
    }

    private static float easeOut(float t) {
        float u = 1 - t;
        return 1 - u * u * u;
    }

    private static float easeOutBack(float t) {
        float c = 1.4f, u = t - 1;
        return 1 + (c + 1) * u * u * u + c * u * u;
    }

    private Rect restingBook() {
        // Bottom of the rail, in the empty space above the general settings.
        float w = 116, h = w * 31 / 38f;
        float cy = (RAIL.y() + 108 + Page.values().length * 46 + RAIL.bottom() - 166) / 2;
        return new Rect(RAIL.centerX() - w / 2, cy - h / 2, w, h);
    }

    private void drawBook(GuiGraphics context, int mouseX, int mouseY) {
        long t = elapsed();
        float grow = Math.clamp(t / (float) GROW, 0f, 1f);
        float move = Math.clamp((t - GROW) / (float) MOVE, 0f, 1f);
        float moveEase = move * move * (3 - 2 * move);

        // Big book in the middle of the screen.
        float bigW = Math.min(width * 0.5f, height * 0.62f * 38 / 31f);
        float bigScale = 0.12f + 0.88f * easeOutBack(grow);
        float bw = bigW * bigScale;
        float bcx = width / 2f, bcy = height / 2f;

        var rest = restingBook();
        float rw = rest.w() * scale;
        float rcx = offsetX + rest.centerX() * scale;
        float rcy = offsetY + rest.centerY() * scale;
        boolean settled = move >= 1f;
        if (settled) {
            boolean over = Math.abs(mouseX - rcx) < rw / 2 && Math.abs(mouseY - rcy) < rw * 0.45f;
            bookHover.target(over ? 1 : 0);
            rcy += (float) Math.sin(t / 650.0) * 3 * scale;
            if (!settledSound) {
                settledSound = true;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(dev.iqmend.ui.Sounds.holder(SoundEvents.ENCHANTMENT_TABLE_USE), 1.2f, 0.35f));
            }
        }
        float hover = bookHover.get(System.currentTimeMillis());

        float w = bw + (rw - bw) * moveEase;
        float cx = bcx + (rcx - bcx) * moveEase;
        float cy = bcy + (rcy - bcy) * moveEase;
        float h = w * 31 / 38f;

        float open = settled ? 0.85f + 0.15f * hover : easeOut(grow);
        // Pages flip quickly while it opens, then turn lazily (faster under the mouse).
        float flip = settled ? (t - GROW - MOVE) / 1000f * (0.18f + 0.9f * hover) + 2.2f : t / 1000f * 2.75f;
        flip += pageFlips - (1 - easeOut(turnProgress()));
        float glyphs = 1f;

        if (closingAt >= 0) {
            // Fly back to the middle, shut, then shrink into nothing.
            float c = closeProgress();
            float fly = Math.min(1f, c / 0.5f);
            fly = fly * fly * (3 - 2 * fly);
            float target = bigW * 0.55f;
            cx += (bcx - cx) * fly;
            cy += (bcy - cy) * fly;
            float shrink = Math.clamp((c - 0.4f) / 0.6f, 0f, 1f);
            float back = shrink * shrink * (2.4f * shrink - 1.4f);
            w = (w + (target - w) * fly) * (1 - back);
            h = w * 31 / 38f;
            float shut = Math.min(1f, c / 0.7f);
            open *= 1 - shut * shut * (3 - 2 * shut);
            flip += c * 1.5f;
            glyphs = 1 - shrink;
            drawImplosion(context, c, bcx, bcy, target);
        }

        int x1 = Math.round(cx - w / 2), y1 = Math.round(cy - h / 2);
        int x2 = Math.round(cx + w / 2), y2 = Math.round(cy + h / 2);
        if (x2 - x1 < 2 || y2 - y1 < 2) return;

        float pulse = settled ? 0.75f + 0.25f * (float) Math.sin(t / 420.0) : 1f;
        if (closingAt >= 0) pulse *= 1.6f * glyphs;
        drawGlow(context, cx, cy, w, (settled ? 0.55f + 0.45f * hover : 1f) * pulse);
        drawShockwave(context, t, bcx, bcy, bigW);
        // Our own book element pivots on its center, so a big book never clips at the top.
        int pad = Math.round(w * 0.35f);
        dev.iqmend.book.BookDraw.draw(context, book, BOOK_TEXTURE, open, flip,
                x1 - pad, y1 - pad, x2 + pad, y2 + pad, 40f * w / 38f);
        if (closingAt < 0) drawGlyphs(context, t, cx, cy, w, settled, hover);
        else drawClosingGlyphs(context, closeProgress(), cx, cy, Math.max(w, bigW * 0.3f));
    }

    /** A ring that collapses onto the book as it vanishes. */
    private static void drawImplosion(GuiGraphics g, float c, float cx, float cy, float size) {
        float p = (c - 0.4f) / 0.6f;
        if (p <= 0 || p >= 1) return;
        float r = size * (1.4f - 1.3f * easeOut(p));
        Draw.ring(g, new Rect(cx - r, cy - r * 0.62f, 2 * r, 1.24f * r), r * 0.62f, 1f + 2.5f * p,
                Theme.alpha(Theme.ACCENT_SOFT, 0.6f * (float) Math.sin(p * Math.PI)));
    }

    /** Glyphs fly out of the closing book and fade. */
    private void drawClosingGlyphs(GuiGraphics g, float c, float cx, float cy, float w) {
        var m = Pose.of(g);
        for (int i = 0; i < 24; i++) {
            long seed = (i + 7) * 0x9E3779B97F4A7C15L;
            float r1 = (float) ((seed >>> 11 & 0xFFFF) / 65535.0);
            float r2 = (float) ((seed >>> 27 & 0xFFFF) / 65535.0);
            float life = Math.clamp((c - r1 * 0.35f) / 0.65f, 0f, 1f);
            if (life <= 0 || life >= 1) continue;
            float angle = (float) (r2 * Math.PI * 2);
            float dist = w * (0.15f + 0.9f * easeOut(life));
            float x = cx + (float) Math.cos(angle) * dist;
            float y = cy + (float) Math.sin(angle) * dist * 0.7f - life * 12;
            float a = (float) Math.sin(life * Math.PI);
            int color = Theme.alpha(i % 3 == 0 ? 0xFFD8B5FF : i % 3 == 1 ? Theme.ACCENT_SOFT : 0xFFFFFFFF, a);
            char ch = (char) ('a' + (i * 11) % 26);
            float size = 1.2f + r1;
            m.push();
            m.translate(x, y).scale(size, size);
            g.drawString(font, FormattedCharSequence.forward(String.valueOf(ch), GLYPH), -3, -4, color, false);
            m.pop();
        }
    }

    private static void drawGlow(GuiGraphics g, float cx, float cy, float w, float strength) {
        // Soft layered halo in XP green and enchanting purple.
        for (int i = 14; i >= 1; i--) {
            float r = w * (0.22f + 0.045f * i);
            Draw.rounded(g, new Rect(cx - r, cy - r * 0.8f, 2 * r, 1.6f * r), r * 0.8f,
                    Theme.alpha(Theme.ACCENT, 0.016f * strength));
        }
        float r = w * 0.42f;
        Draw.rounded(g, new Rect(cx - r, cy - r * 0.55f, 2 * r, 1.1f * r), r * 0.55f, Theme.alpha(0xFFB57BFF, 0.07f * strength));
    }

    private static void drawShockwave(GuiGraphics g, long t, float cx, float cy, float bigW) {
        // A ring bursts out when the book finishes opening.
        float p = (t - GROW * 0.8f) / 650f;
        if (p <= 0 || p >= 1) return;
        float e = easeOut(p);
        float r = bigW * (0.35f + 0.9f * e);
        Draw.ring(g, new Rect(cx - r, cy - r * 0.62f, 2 * r, 1.24f * r), r * 0.62f, 3f * (1 - p) + 0.5f,
                Theme.alpha(Theme.ACCENT_SOFT, 0.55f * (1 - p)));
    }

    private static final Style GLYPH = dev.iqmend.ui.Fonts.fontStyle(Identifier.withDefaultNamespace("alt"));
    private static final int GLYPHS = 44;

    /** Standard Galactic letters drifting into the book, like the enchanting table's. */
    private void drawGlyphs(GuiGraphics g, long t, float cx, float cy, float w, boolean settled, float hover) {
        var font = this.font;
        var m = Pose.of(g);
        int count = settled ? 10 : GLYPHS;
        float speed = settled ? 0.35f + 0.8f * hover : 1.6f;
        for (int i = 0; i < count; i++) {
            // Deterministic per-glyph randomness.
            long seed = i * 0x9E3779B97F4A7C15L;
            float r1 = (float) ((seed >>> 11 & 0xFFFF) / 65535.0);
            float r2 = (float) ((seed >>> 27 & 0xFFFF) / 65535.0);
            float r3 = (float) ((seed >>> 43 & 0xFFFF) / 65535.0);
            float life = ((t / 1000f) * speed * (0.6f + 0.6f * r2) + r1) % 1f;
            float angle = (float) (r3 * Math.PI * 2 + life * 1.2);
            float reach = settled ? w * (0.55f + 0.35f * r2) : Math.max(width, height) * (0.25f + 0.35f * r2);
            float dist = reach * (1 - life);
            float x = cx + (float) Math.cos(angle) * dist;
            float y = cy + (float) Math.sin(angle) * dist * 0.7f - (settled ? 0 : life * 6);
            float a = (float) Math.sin(life * Math.PI);
            if (!settled) a *= Math.clamp((GROW + MOVE - t) / 300f, 0f, 1f) * Math.min(1f, t / 200f) + (settled ? 1 : 0);
            else a *= 0.45f + 0.4f * hover;
            if (a <= 0.03f) continue;
            float size = (settled ? 0.7f : 1.1f + r1) * (0.6f + 0.4f * (1 - life));
            int color = Theme.alpha(i % 3 == 0 ? 0xFFD8B5FF : i % 3 == 1 ? Theme.ACCENT_SOFT : 0xFFFFFFFF, a);
            char c = (char) ('a' + (i * 7 + (int) (life * 3)) % 26);
            m.push();
            m.translate(x, y).scale(size, size);
            g.drawString(font, FormattedCharSequence.forward(String.valueOf(c), GLYPH), -3, -4, color, false);
            m.pop();
        }
    }

    private void drawRail(GuiGraphics g) {
        // Round only the outer corners: draw past the divider and clip it there.
        g.enableScissor((int) RAIL.x(), (int) RAIL.y(), (int) RAIL.right(), (int) RAIL.bottom());
        Draw.rounded(g, new Rect(RAIL.x(), RAIL.y(), RAIL.w() + 30, RAIL.h()), 15, Theme.white(0.025f));
        g.disableScissor();
        Draw.fill(g, RAIL.right() - 1, RAIL.y(), 1, RAIL.h(), Theme.white(0.07f));
        float lx = RAIL.x() + 24, ly = RAIL.y() + 22;
        item(g, new ItemStack(Items.EXPERIENCE_BOTTLE), lx, ly, 26);
        Draw.text(g, Fonts.Face.BOLD, "Mend IQ", lx + 36, ly + 3, 19, Theme.TEXT);
        caption(g, "SETTINGS", RAIL.x() + 24, RAIL.y() + 84);
        caption(g, "GENERAL", RAIL.x() + 24, RAIL.bottom() - 150);
    }

    // A thin Minecraft-style XP bar under the title, filled to the page's position.
    private void drawXpBar(GuiGraphics g) {
        float w = 200, x = TOP_BAR.right() - 130 - w, y = TOP_BAR.centerY() - 2.5f;
        Draw.rounded(g, new Rect(x, y, w, 5), 2.5f, Theme.white(0.08f));
        float fill = (page.ordinal() + 1) / (float) Page.values().length;
        Draw.rounded(g, new Rect(x, y, w * fill, 5), 2.5f, Theme.ACCENT);
        for (int i = 1; i < 10; i++) Draw.fill(g, x + w * i / 10f, y, 1, 5, 0x66000000);
    }

    private static void caption(GuiGraphics g, String s, float x, float y) {
        for (int i = 0; i < s.length(); i++) {
            String c = String.valueOf(s.charAt(i));
            Draw.text(g, Fonts.Face.UI_BOLD, c, x, y, 11, Theme.CAPTION);
            x += Draw.width(Fonts.Face.UI_BOLD, c, 11) + 1.2f;
        }
    }

    static void item(GuiGraphics g, ItemStack stack, float x, float y, float size) {
        if (Draw.alpha < 0.98f) return;
        var m = Pose.of(g);
        m.push();
        m.translate(x, y).scale(size / 16f, size / 16f);
        g.renderItem(stack, 0, 0);
        m.pop();
    }

    private void drawSoundCard(GuiGraphics g) {
        float x = SIDE.x() + 24, y = SIDE.y() + 26;
        caption(g, "HOW IT SOUNDS", x, y);
        String[] lines = {
                "Every bottle you throw makes a",
                "short click. The clicks get deeper",
                "the closer you are to a full mend,",
                "and the last three bottles play a",
                "countdown so you know to stop."
        };
        for (int i = 0; i < lines.length; i++) {
            Draw.text(g, Fonts.Face.UI, lines[i], x, y + 26 + i * 19, 13, Theme.TEXT_SOFT);
        }
        float ty = SIDE.y() + 270;
        caption(g, "AUTO STOP", x, ty);
        String[] stop = {
                "Hold right click with bottles.",
                "Mend IQ stops the throw once the",
                "armor you wear is mended, counting",
                "bottles still in the air.",
                "Let go and click again to keep going.",
                "",
                "It never throws for you."
        };
        for (int i = 0; i < stop.length; i++) {
            Draw.text(g, Fonts.Face.UI, stop[i], x, ty + 26 + i * 19, 13, i == stop.length - 1 ? Theme.GREEN : Theme.TEXT_SOFT);
        }
    }

    private void drawPreview(GuiGraphics context) {
        float gx = offsetX + (SIDE.x() + 12) * scale;
        float top = offsetY + (SIDE.y() + 40) * scale;
        var m = Pose.of(context);
        m.push();
        m.translate(offsetX, offsetY).scale(scale, scale);
        caption(context, "HUD PREVIEW", SIDE.x() + 24, SIDE.y() + 22);
        float invCaption = (top + (12 + preview.hudHeight() + 6) * previewScale - offsetY) / scale;
        caption(context, "INVENTORY PREVIEW", SIDE.x() + 24, invCaption);
        m.pop();
        if (!config.enabled) return;
        m.push();
        m.translate(Math.round(gx), Math.round(top)).scale(previewScale, previewScale);
        preview.render(context, config, 0, 0);
        m.pop();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (closingAt >= 0) return true;
        if (uiAlpha() < 1f) {
            skipIntro();
            return true;
        }
        double mx = dx(click.x()), my = dy(click.y());
        if (restingBook().contains(mx, my) && click.button() == 0) {
            replayIntro();
            return true;
        }
        if (binding) {
            binding = false;
            keyButton.label = keyLabel();
        }
        for (var widget : List.copyOf(widgets)) {
            if (widget.mouseClicked(mx, my, click.button())) return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        double mx = dx(click.x()), my = dy(click.y());
        for (var widget : widgets) {
            if (widget.mouseDragged(mx, my)) return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        double mx = dx(click.x()), my = dy(click.y());
        for (var widget : widgets) widget.mouseReleased(mx, my);
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (!binding) return super.keyPressed(input);
        config.toggleKey = input.key() == InputConstants.KEY_ESCAPE ? null : MendingInfoClient.keyName(input);
        binding = false;
        keyButton.label = keyLabel();
        return true;
    }

    @Override
    public void onClose() {
        if (closingAt >= 0 || uiAlpha() < 1f) {
            // Second press (or closing during the intro): leave right away.
            finishClose();
            return;
        }
        binding = false;
        closingAt = clock.getAsLong();
        countdownStep = -1;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(dev.iqmend.ui.Sounds.holder(SoundEvents.BOOK_PUT), 1.0f, 0.9f));
    }

    private void finishClose() {
        config.save();
        lastPage = page;
        minecraft.setScreen(parent);
    }

    private final class RailItem extends Widget {
        private final Page target;

        RailItem(Rect bounds, Page target) {
            super(bounds);
            this.target = target;
        }

        @Override
        public void render(GuiGraphics g, double mx, double my, long now) {
            float h = hover(mx, my, now);
            boolean selected = page == target;
            if (selected) {
                Draw.rounded(g, bounds, 8, Theme.alpha(Theme.ACCENT, 0.12f));
                Draw.ring(g, bounds, 8, 1, Theme.alpha(Theme.ACCENT, 0.55f));
                Draw.rounded(g, new Rect(bounds.right() - 18, bounds.centerY() - 3, 6, 6), 3, Theme.ACCENT);
            } else {
                Draw.rounded(g, bounds, 8, Theme.white(0.05f * h));
            }
            int color = selected ? Theme.ACTIVE_TEXT : Theme.mix(Theme.RAIL_TEXT, Theme.TEXT, h);
            item(g, target.icon, bounds.x() + 12, bounds.y() + 13, 18);
            Draw.text(g, selected ? Fonts.Face.UI_BOLD : Fonts.Face.UI, target.title, bounds.x() + 42,
                    bounds.y() + 15, 14, color);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 0 || !bounds.contains(mx, my) || page == target) return false;
            Sounds.click();
            turnPage(target);
            return true;
        }
    }

    @Override
    public String toString() {
        return "MendIqScreen[" + page.name().toLowerCase(Locale.ROOT) + "]";
    }
}
