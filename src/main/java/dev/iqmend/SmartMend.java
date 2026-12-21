package dev.iqmend;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Countdown sounds, auto stop and break warnings. Everything here only reads the player's own
 * state and plays client-side sounds; auto stop skips a use-item click before anything is sent.
 */
public final class SmartMend {
    private static final int POINTS_PER_BOTTLE = 14;
    // Bottles fly and their orbs travel before they repair anything. Forget throws after two seconds.
    private static final int PENDING_TICKS = 40;

    private static PlayerEntity owner;
    private static int deficit;
    private static int lastWornPoints;
    private static int pendingPoints;
    private static int ticks;
    private static int lastThrowTick = -PENDING_TICKS;
    private static boolean armed;
    private static boolean stopped;
    private static final boolean[] warned = new boolean[MendingLoadout.SLOTS.length];

    private SmartMend() {}

    static void tick(MinecraftClient client) {
        ticks++;
        var player = client.player;
        if (player != owner) {
            owner = player;
            pendingPoints = 0;
            armed = stopped = false;
            java.util.Arrays.fill(warned, false);
            HudFx.reset();
            lastWornPoints = 0;
        }
        if (player == null) return;

        var config = MendingInfoClient.config;
        HudFx.update(MendingInfoClient.LOADOUT.bottleCounts(player), MendingInfoClient.LOADOUT.neededCounts(player));
        var armor = MendingInfoClient.LOADOUT.armor(player);
        int target = armor == null ? Integer.MAX_VALUE : MendingPlan.equalTarget(armor);
        int worn = 0;
        deficit = 0;
        for (int i = 0; i < MendingLoadout.SLOTS.length; i++) {
            var stack = player.getEquippedStack(MendingLoadout.SLOTS[i]);
            if (!stack.isDamageable()) {
                warned[i] = false;
                continue;
            }
            int remaining = MendingPlan.remaining(stack);
            int percent = (int) (100L * remaining / stack.getMaxDamage());
            if (MendingPlan.hasMending(stack)) {
                worn += remaining;
                deficit += Math.max(0, Math.min(stack.getMaxDamage(), target) - remaining);
            }
            if (percent < config.breakWarningPercent) {
                if (!warned[i] && config.breakWarning) {
                    play(client, SoundEvents.BLOCK_NOTE_BLOCK_PLING, 0.5f, 1f);
                    play(client, SoundEvents.BLOCK_NOTE_BLOCK_BASS, 0.5f, 1f);
                }
                warned[i] = true;
            } else if (percent >= config.breakWarningPercent + 2) {
                warned[i] = false;
            }
        }
        int gained = worn - lastWornPoints;
        if (gained > 0) pendingPoints = Math.max(0, pendingPoints - gained);
        lastWornPoints = worn;
        if (ticks - lastThrowTick > PENDING_TICKS) pendingPoints = 0;

        if (!client.options.useKey.isPressed()) {
            armed = false;
            stopped = false;
        }
    }

    /** Bottles still needed by the worn pieces, counting bottles that are already in the air. */
    static int bottlesLeft() {
        return Math.ceilDiv(Math.max(0, deficit - pendingPoints), POINTS_PER_BOTTLE);
    }

    static boolean lowDurability(ItemStack stack) {
        var config = MendingInfoClient.config;
        return config.breakWarning && stack.isDamageable()
                && 100L * MendingPlan.remaining(stack) / stack.getMaxDamage() < config.breakWarningPercent;
    }

    /** Called from the client's use-item handler. Returns true to skip this click. */
    public static boolean blockUse(MinecraftClient client) {
        var config = MendingInfoClient.config;
        var player = client.player;
        if (config == null || !config.enabled || !config.autoStop || player == null || player != owner) return false;
        if (!holdingBottle(player)) return false;
        // Only stop a press that has already thrown towards the target. A fresh press always goes through.
        if (!armed || bottlesLeft() > 0) return false;
        if (!stopped) {
            stopped = true;
            client.inGameHud.setOverlayMessage(Text.literal("Mend done").formatted(Formatting.GREEN), false);
        }
        return true;
    }

    /** Called when the client actually uses an item. */
    public static void onUse(MinecraftClient client, ItemStack stack) {
        if (!stack.isOf(Items.EXPERIENCE_BOTTLE)) return;
        var config = MendingInfoClient.config;
        if (config == null || !config.enabled || client.player != owner) return;
        int left = bottlesLeft();
        if (left > 0) armed = true;
        pendingPoints += POINTS_PER_BOTTLE;
        lastThrowTick = ticks;
        if (config.sounds && left > 0) countdown(client, left);
    }

    private static void countdown(MinecraftClient client, int left) {
        switch (left) {
            case 3 -> play(client, SoundEvents.BLOCK_NOTE_BLOCK_BIT, 1.5f, 1f);      // TIK
            case 2 -> play(client, SoundEvents.BLOCK_NOTE_BLOCK_BIT, 1.0f, 1f);      // TUK
            case 1 -> {                                                             // TUUUKK
                play(client, SoundEvents.BLOCK_NOTE_BLOCK_BIT, 0.5f, 1f);
                play(client, SoundEvents.BLOCK_NOTE_BLOCK_BASS, 0.5f, 1f);
                play(client, SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM, 0.6f, 0.8f);
            }
            default -> {
                // Higher and lighter far from the target, deeper as the last bottles get close.
                float closeness = Math.min(left - 4, 12) / 12f;
                play(client, SoundEvents.BLOCK_NOTE_BLOCK_HAT, 0.9f + 0.9f * closeness, 0.8f);
            }
        }
    }

    static void preview(MinecraftClient client, int left) {
        countdown(client, left);
    }

    private static boolean holdingBottle(PlayerEntity player) {
        return player.getMainHandStack().isOf(Items.EXPERIENCE_BOTTLE)
                || player.getOffHandStack().isOf(Items.EXPERIENCE_BOTTLE);
    }

    private static void play(MinecraftClient client, RegistryEntry<SoundEvent> sound, float pitch, float volume) {
        float level = MendingInfoClient.config.soundVolume / 100f * volume;
        if (level <= 0) return;
        client.getSoundManager().play(PositionedSoundInstance.ui(sound.value(), pitch, level));
    }
}
