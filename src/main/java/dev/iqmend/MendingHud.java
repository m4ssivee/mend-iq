package dev.iqmend;

import dev.iqmend.compat.Pose;

import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MendingHud {
    private static final Identifier HOTBAR = Identifier.withDefaultNamespace("hud/hotbar");
    private static final Identifier CHECKMARK = Identifier.withDefaultNamespace("icon/checkmark");
    private static final int CHECK_WIDTH = 9;
    private static final int CHECK_HEIGHT = 8;
    private static final int TARGET_COLOR = 0xFFFFD83D;
    private static final int WARNING_COLOR = 0x90FF2020;
    private static final int HOTBAR_WIDTH = 182;
    private static final int SLOT_STEP = 20;
    private static final int FRAME_HEIGHT = 22;
    private static final int OFFHAND_WIDTH = 29;
    private static final int ATTACK_INDICATOR_WIDTH = 24;
    private static final int GAP = 5;
    private static final int ITEM_SIZE = 16;
    private static final int NUMBER_Y = -9;
    private static final int BOTTLES_ABOVE_NUMBER = -11;
    private static final ItemStack BOTTLE = new ItemStack(Items.EXPERIENCE_BOTTLE);
    private static final ItemStack PLAIN_BOTTLE = new ItemStack(Items.EXPERIENCE_BOTTLE);
    static {
        PLAIN_BOTTLE.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
    }
    private static final HudBottleSprite HUD_BOTTLE = new HudBottleSprite();
    static final int ARMOR_WIDTH = MendingLoadout.SLOTS.length * SLOT_STEP + 2;

    record Position(int x, int y) {}

    static void render(GuiGraphics context, MendingConfig config) {
        if (!config.enabled) return;
        var client = Minecraft.getInstance();
        if (client.screen instanceof HudPositionScreen) return;
        if ((!config.visible && !config.hudBottlesVisible) || client.player == null || client.player.isSpectator()
                || !(client.getCameraEntity() instanceof Player player)) {
            return;
        }

        var armor = new ItemStack[MendingLoadout.SLOTS.length];
        boolean equipped = false;
        for (int i = 0; i < armor.length; i++) {
            armor[i] = player.getItemBySlot(MendingLoadout.SLOTS[i]);
            equipped |= !armor[i].isEmpty();
        }
        if (!equipped) {
            return;
        }

        int guiPixels = dev.iqmend.compat.Gui2D.guiScale();
        int maximum = PixelScale.maximum(client);
        config.migrateScales(guiPixels, maximum);
        int hudPixels = PixelScale.resolve(config.hudGuiScale, guiPixels, maximum);
        var position = locate(config, config.hudAnchor, context.guiWidth(), context.guiHeight(),
                guiPixels, hudPixels, player);
        drawArmor(context, config, player, armor, MendingInfoClient.LOADOUT.bottleCounts(player),
                hudPixels, position.x(), position.frameY());
        int missing = MendingInfoClient.LOADOUT.missing(player);
        if (config.missingLine && missing > 0) {
            String text = "Need " + missing + " more";
            int textY = position.y() >= 10 ? position.y() - 10 : position.y() + position.height() + 2;
            context.drawString(client.font, text, position.x() + 1, textY, 0xFFFF5555);
        }
    }

    // The drag box includes the labels above the armor, even when a piece needs zero bottles.
    record Box(int x, int y, int width, int height, int above) {
        int frameY() { return y + above; }
        MendingConfig.HudAnchor move(double left, double top, int screenWidth, int screenHeight) {
            return new MendingConfig.HudAnchor(
                    Math.clamp(left / Math.max(1, screenWidth - width), 0, 1),
                    Math.clamp(top / Math.max(1, screenHeight - height), 0, 1));
        }
    }

    static Box locate(MendingConfig config, MendingConfig.HudAnchor anchor, int width, int height,
                      int guiPixels, int hudPixels, Player player) {
        float scale = hudPixels / (float) guiPixels;
        int w = Math.ceilDiv(ARMOR_WIDTH * hudPixels, guiPixels);
        int frame = config.visible ? Math.ceilDiv(FRAME_HEIGHT * hudPixels, guiPixels) : 0;
        boolean numbers = config.visible && config.display != MendingConfig.DurabilityDisplay.BAR_ONLY;
        int bottlePixels = PixelScale.resolve(config.hudBottleGuiScale, hudPixels, hudPixels);
        int above = numbers ? Math.ceilDiv(11 * hudPixels, guiPixels) : 0;
        if (config.hudBottlesVisible) {
            above += Math.ceilDiv((config.stackedBottles ? 18 : 24) * bottlePixels, guiPixels);
        }
        int h = above + frame;
        int maxX = Math.max(0, width - w), maxY = Math.max(0, height - h);
        if (anchor != null) {
            return new Box((int) Math.round(maxX * anchor.x()), (int) Math.round(maxY * anchor.y()), w, h, above);
        }
        var client = Minecraft.getInstance();
        var auto = position(width, height, player == null ? HumanoidArm.LEFT : player.getMainArm().getOpposite(),
                player != null && !player.getOffhandItem().isEmpty(),
                client.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR, scale);
        return new Box(Math.clamp(auto.x(), 0, maxX), Math.clamp(auto.y() - above, 0, maxY), w, h, above);
    }

    static void drawArmor(GuiGraphics context, MendingConfig config, Player player, ItemStack[] armor,
                          int[] counts, int hudPixels, int left, int top) {
        var client = Minecraft.getInstance();
        float scale = hudPixels / (float) dev.iqmend.compat.Gui2D.guiScale();
        var matrices = Pose.of(context);
        matrices.push();
        try {
            matrices.translate(left, top).scale(scale);
            if (config.visible) drawFrame(context);
            drawPieces(context, client.font, config, player, armor, counts, hudPixels);
        } finally {
            matrices.pop();
        }
    }

    private static void drawPieces(GuiGraphics context, Font font, MendingConfig config, Player player,
                                   ItemStack[] armor, int[] counts, int hudPixels) {
        boolean showNumbers = config.visible && config.display != MendingConfig.DurabilityDisplay.BAR_ONLY;
        int bottleBottom = showNumbers ? BOTTLES_ABOVE_NUMBER : 0;
        int bottlePixels = PixelScale.resolve(config.hudBottleGuiScale, hudPixels, hudPixels);
        for (int column = 0; column < armor.length; column++) {
            int i = config.hudOrder.get(column);
            var stack = armor[i];
            if (stack.isEmpty()) continue;

            int slotLeft = column * SLOT_STEP + 1;
            int x = slotLeft + 2;
            boolean worn = player != null && stack == player.getItemBySlot(MendingLoadout.SLOTS[i]);
            float shake = worn && stack.isDamageableItem() ? HudFx.shake(stack) : 0f;
            if (config.visible) {
                var m = Pose.of(context);
                m.push();
                m.translate(shake, 0);
                if (player == null) context.renderFakeItem(stack, x, 3, i);
                else context.renderItem(player, stack, x, 3, i);
                if (shake != 0f) HudFx.drawCracks(context, stack, x, 3);
                m.pop();
            }
            if (!stack.isDamageableItem()) continue;

            int count = counts == null ? 0 : counts[i];
            if (config.hudBottlesVisible && count > 0) {
                boolean live = player != null;
                if (live) HudFx.pushBottle(context, i, count, x + 8, bottleBottom);
                HUD_BOTTLE.drawEstimate(context, font, config.bottleGlint ? BOTTLE : PLAIN_BOTTLE,
                        count, bottlePixels, hudPixels, x + 8, bottleBottom, SLOT_STEP, config.stackedBottles,
                        live ? HudFx.countColor(count) : 0xFFFFFFFF);
                if (live) Pose.of(context).pop();
            } else if (config.hudBottlesVisible && complete(player, stack, counts, i)) {
                float pop = player == null ? 1f : HudFx.tickScale(i);
                if (pop > 0f) {
                    var m = Pose.of(context);
                    m.push();
                    m.translate(x + 8, bottleBottom - 5).scale(pop, pop).translate(-(x + 8), -(bottleBottom - 5));
                    drawCheck(context, x + 8, bottleBottom - 1);
                    m.pop();
                }
            }
            if (player != null) HudFx.drawComplete(context, i, slotLeft + 1, 2, FRAME_HEIGHT - 4);
            if (!config.visible) continue;
            context.renderItemDecorations(font, stack, x, 3);
            int piece = player == null ? i : MendingInfoClient.LOADOUT.trackedPiece(player, stack);
            int color = pieceColor(stack, counts, piece, config);
            int tint = config.hudHighlights && piece >= 0 ? slotTint(color, count, config) : 0;
            if (tint != 0) context.fill(slotLeft + 1, 2, slotLeft + 19, FRAME_HEIGHT - 2, tint);
            if (player != null && stack == player.getItemBySlot(MendingLoadout.SLOTS[i])) {
                if (SmartMend.lowDurability(stack) && (System.currentTimeMillis() / 250) % 2 == 0) {
                    context.fill(slotLeft + 1, 2, slotLeft + 19, FRAME_HEIGHT - 2, WARNING_COLOR);
                }
                if (config.targetHighlight && piece >= 0 && count > 0
                        && MendingInfoClient.LOADOUT.anyCarried(player)) {
                    drawOutline(context, slotLeft + 1, 2, 18, FRAME_HEIGHT - 4, TARGET_COLOR);
                }
            }
            if (showNumbers) {
                int remaining = MendingPlan.remaining(stack);
                int percent = (int) (100L * remaining / stack.getMaxDamage());
                String value = config.display == MendingConfig.DurabilityDisplay.PERCENT
                        ? percent + "%" : Integer.toString(remaining);
                PixelNumbers.draw(context, font, value, x + 8, NUMBER_Y, color, hudPixels);
            }
        }
    }

    // A piece is complete when it needs no bottles at all, not when the supply just ran out.
    private static boolean complete(Player player, ItemStack stack, int[] counts, int slot) {
        if (!MendingInfoClient.config.checkmarks || !MendingPlan.hasMending(stack)) return false;
        if (player == null) return counts != null && counts[slot] == 0;
        if (MendingInfoClient.LOADOUT.trackedPiece(player, stack) < 0) return false;
        var needed = MendingInfoClient.LOADOUT.neededCounts(player);
        return needed != null && needed[slot] == 0;
    }

    static void drawCheck(GuiGraphics context, int centerX, int bottom) {
        dev.iqmend.compat.Gui2D.sprite(context, CHECKMARK,
                centerX - CHECK_WIDTH / 2, bottom - CHECK_HEIGHT, CHECK_WIDTH, CHECK_HEIGHT);
    }

    private static void drawOutline(GuiGraphics context, int x, int y, int width, int height, int color) {
        context.fill(x, y, x + width, y + 1, color);
        context.fill(x, y + height - 1, x + width, y + height, color);
        context.fill(x, y + 1, x + 1, y + height - 1, color);
        context.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    private static int pieceColor(ItemStack stack, int[] counts, int piece, MendingConfig config) {
        if (piece >= 0 && config.useXpPriority) return priorityColor(counts, piece, config);
        if (Boolean.TRUE.equals(config.customColors)) {
            int percent = (int) (100L * MendingPlan.remaining(stack) / stack.getMaxDamage());
            return config.colorAt(percent);
        }
        return 0xFF000000 | stack.getBarColor();
    }

    public static void drawHighlight(GuiGraphics context, Slot slot) {
        if (!MendingInfoClient.config.enabled) return;
        var player = Minecraft.getInstance().player;
        if (player == null || slot.container != player.getInventory()) return;
        int color = highlightColor(player, slot.getItem(), MendingInfoClient.config);
        if (color != 0) context.fill(slot.x, slot.y, slot.x + ITEM_SIZE, slot.y + ITEM_SIZE, color);
    }

    /** As drawHighlight, at screen coordinates (26.4 slot widgets). */
    public static void drawHighlightAt(GuiGraphics context, Slot slot, int x, int y) {
        if (!MendingInfoClient.config.enabled) return;
        var player = Minecraft.getInstance().player;
        if (player == null || slot.container != player.getInventory()) return;
        int color = highlightColor(player, slot.getItem(), MendingInfoClient.config);
        if (color != 0) context.fill(x, y, x + ITEM_SIZE, y + ITEM_SIZE, color);
    }

    static int highlightColor(Player player, ItemStack stack, MendingConfig config) {
        if (!config.armorHighlights) return 0;
        var loadout = MendingInfoClient.LOADOUT;
        int piece = loadout.trackedPiece(player, stack);
        if (piece < 0) return 0;
        return inventoryTint(stack, loadout.bottleCounts(player), piece, config);
    }

    static int inventoryTint(ItemStack stack, int[] counts, int piece, MendingConfig config) {
        if (!config.armorHighlights) return 0;
        return slotTint(pieceColor(stack, counts, piece, config), counts[piece], config);
    }

    private static int slotTint(int color, int count, MendingConfig config) {
        if (config.highlightOpacity == 0 || (count == 0 && !config.greenHighlights)) return 0;
        int alpha = Math.round(255 * config.highlightOpacity / 100f);
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    static int priorityColor(int[] counts, int piece, MendingConfig config) {
        int count = counts[piece];
        if (count == 0) return 0xFF000000 | config.priorityColors.getLast();
        // Rank distinct allocations so equal estimates always share a tint.
        int rank = 0;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] <= count) continue;
            int first = 0;
            while (counts[first] != counts[i]) first++;
            if (first == i) rank++;
        }
        return 0xFF000000 | config.priorityColors.get(rank);
    }

    public static void renderInventory(GuiGraphics context, Font font, InventoryMenu handler,
                                       boolean outsidePanel) {
        var config = MendingInfoClient.config;
        var client = Minecraft.getInstance();
        var player = client.player;
        if (!config.enabled || !config.inventoryVisible || player == null) return;
        int guiPixels = dev.iqmend.compat.Gui2D.guiScale();
        config.migrateScales(guiPixels, PixelScale.maximum(client));
        int bottlePixels = PixelScale.resolve(config.inventoryBottleGuiScale, guiPixels, guiPixels);

        // Inventory slots always follow vanilla equipment order, regardless of the HUD.
        int last = InventoryMenu.ARMOR_SLOT_END - 1;
        int width = 28;
        for (int i = 0; i < InventoryMenu.ARMOR_SLOT_COUNT; i++) {
            var slot = handler.getSlot(last - i);
            int count = MendingInfoClient.LOADOUT.bottlesFor(player, i);
            if (!slot.hasItem()) continue;
            if (count == 0) {
                if (complete(player, slot.getItem(), null, i)) {
                    int center = outsidePanel ? -width / 2 - 2 : slot.x + 18 + width / 2;
                    drawCheck(context, center, slot.y + ITEM_SIZE - 4);
                }
                continue;
            }

            int left = outsidePanel ? -width - 2 : slot.x + 18;
            int bottom = slot.y + ITEM_SIZE;
            drawInventoryBottle(context, font, config, count, bottlePixels, guiPixels, left, bottom, width);
        }
    }

    static void drawInventoryBottle(GuiGraphics context, Font font, MendingConfig config, int count,
                                    int bottlePixels, int parentPixels, int left, int bottom, int width) {
        var bottle = config.bottleGlint ? BOTTLE : PLAIN_BOTTLE;
        if (config.stackedBottles) {
            int stackBottom = bottom - 8 + Math.round(9f * bottlePixels / parentPixels);
            HUD_BOTTLE.drawEstimate(context, font, bottle, count, bottlePixels, parentPixels,
                    left + width / 2, stackBottom, width, true);
            return;
        }
        var matrices = Pose.of(context);
        int size = Math.ceilDiv(ITEM_SIZE * bottlePixels, parentPixels);
        String number = Integer.toString(count);
        int countWidth = Math.min(font.width(number), SLOT_STEP - 2);
        int gap = width - size - 1 - countWidth;
        int iconLeft = left + Math.max(-2, gap / 2);
        int textRight = Math.min(left + width - 1, iconLeft + size + 1 + countWidth);

        matrices.push();
        try {
            int raise = Math.clamp(-gap, 0, 4);
            matrices.translate(iconLeft, bottom - 2 - size - raise).scale(bottlePixels / (float) parentPixels);
            context.renderFakeItem(bottle, 0, 0);
        } finally {
            matrices.pop();
        }
        PixelNumbers.draw(context, font, number, textRight - countWidth / 2, bottom - 10, 0xFFFFFFFF, parentPixels);
    }

    static Position position(int width, int height, HumanoidArm offhandSide, boolean offhandItem,
                             boolean hotbarAttackIndicator, float scale) {
        int hotbarLeft = width / 2 - HOTBAR_WIDTH / 2;
        int hotbarRight = hotbarLeft + HOTBAR_WIDTH;
        int armorWidth = (int) Math.ceil(ARMOR_WIDTH * scale);
        int armorHeight = (int) Math.ceil(FRAME_HEIGHT * scale);
        // Reserve the attack indicator's space even while it's hidden so a swing won't shift the panel.
        int leftReserved = offhandSide == HumanoidArm.LEFT ? (offhandItem ? OFFHAND_WIDTH : 0)
                : (hotbarAttackIndicator ? ATTACK_INDICATOR_WIDTH : 0);
        int rightReserved = offhandSide == HumanoidArm.RIGHT ? (offhandItem ? OFFHAND_WIDTH : 0)
                : (hotbarAttackIndicator ? ATTACK_INDICATOR_WIDTH : 0);
        int left = hotbarLeft - leftReserved - GAP - armorWidth;
        if (left >= GAP) {
            return new Position(left, height - armorHeight);
        }
        int right = hotbarRight + rightReserved + GAP;
        if (right + armorWidth + GAP <= width) {
            return new Position(right, height - armorHeight);
        }
        return new Position((width - armorWidth) / 2, Math.max((int) Math.ceil(34 * scale), height - 66 - armorHeight));
    }

    private static void drawFrame(GuiGraphics context) {
        // Take four unscaled slots from the live hotbar sprite, then draw its right edge.
        int rowWidth = ARMOR_WIDTH - 2;
        dev.iqmend.compat.Gui2D.sprite(context, HOTBAR, HOTBAR_WIDTH, FRAME_HEIGHT,
                0, 0, 0, 0, rowWidth, FRAME_HEIGHT);
        dev.iqmend.compat.Gui2D.sprite(context, HOTBAR, HOTBAR_WIDTH, FRAME_HEIGHT,
                HOTBAR_WIDTH - 2, 0, rowWidth, 0, 2, FRAME_HEIGHT);
    }

}
