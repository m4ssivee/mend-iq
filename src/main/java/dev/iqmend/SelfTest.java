package dev.iqmend;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

/**
 * Dev-only smoke test, started with -Diqmend.selftest=true and left out of the release jar. It equips damaged mending
 * armor through the integrated server, checks the plan, opens the inventory and the menu, holds right click with XP
 * bottles to check auto stop, prints "[selftest] SHOT name" before each view worth a screenshot, then quits.
 */
public final class SelfTest {
    private static int tick = -1;
    private static int startLeft, thrown;
    private static boolean failed;

    private SelfTest() {}

    public static void start() {
        ClientTickEvents.END_CLIENT_TICK.register(SelfTest::step);
    }

    //? if >=1.21.5 {
    private static final String MENDING = "[enchantments={mending:1},damage=%d]";
    //?} else {
    /*private static final String MENDING = "[enchantments={levels:{mending:1}},damage=%d]";
    *///?}

    private static void run(Minecraft minecraft, String... commands) {
        var server = minecraft.getSingleplayerServer();
        server.execute(() -> {
            for (String c : commands) server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
        });
    }

    private static String armor(String slot, String item, int damage) {
        return "item replace entity @a armor." + slot + " with minecraft:" + item + String.format(MENDING, damage);
    }

    private static net.minecraft.client.gui.screens.Screen screen(Minecraft minecraft) {
        //? if >=26.2 {
        /*return minecraft.gui.screen();
        *///?} else {
        return minecraft.screen;
        //?}
    }

    private static void log(String s) {
        System.out.println("[selftest] " + s);
    }

    private static void check(boolean ok, String what) {
        log((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failed = true;
    }

    private static void step(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.getSingleplayerServer() == null) return;
        tick++;
        var player = minecraft.player;
        switch (tick) {
            case 40 -> run(minecraft, "gamemode survival @a", "time set noon", "weather clear",
                    "effect give @a minecraft:resistance 600 255 true", "clear @a",
                    armor("feet", "diamond_boots", 0), armor("legs", "diamond_leggings", 20),
                    armor("chest", "diamond_chestplate", 200), armor("head", "diamond_helmet", 340),
                    "item replace entity @a hotbar.0 with minecraft:experience_bottle 20");
            case 100 -> {
                int missing = MendingInfoClient.LOADOUT.missing(player);
                int[] needed = MendingInfoClient.LOADOUT.neededCounts(player);
                log("missing=" + missing + " needed=" + java.util.Arrays.toString(needed) + " left=" + SmartMend.bottlesLeft());
                check(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET), "armor equipped");
                check(missing > 0, "20 bottles are not enough, missing shown");
                check(needed != null && needed[0] == 0, "full boots need nothing");
                log("SHOT hud");
            }
            case 110 -> {
                check(java.util.Arrays.asList(minecraft.options.keyMappings).contains(MendingInfoClient.OPEN_MENU),
                        "open-menu key is in Controls");
                check(java.util.Arrays.asList(minecraft.options.keyMappings).contains(MendingInfoClient.TOGGLE),
                        "toggle key is in Controls");
                check(!net.minecraft.client.resources.language.I18n.get("key.iq_mend.open_menu").startsWith("key."), "key name translated");
                log("open key = " + MendingInfoClient.OPEN_MENU.getTranslatedKeyMessage().getString());
                net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.i"));
            }
            case 115 -> {
                check(screen(minecraft) instanceof MendIqScreen, "pressing I opens the menu");
                minecraft.setScreen(null);
            }
            case 140 -> {
                minecraft.setScreen(new InventoryScreen(player));
                }
            case 150 -> log("SHOT inventory");
            case 180 -> {
                minecraft.setScreen(null);
                minecraft.setScreen(new MendIqScreen(null));
            }
            case 182 -> log("SHOT intro");
            case 260 -> log("SHOT menu");
            case 290 -> {
                check(screen(minecraft) instanceof MendIqScreen, "menu open");
                if (screen(minecraft) instanceof MendIqScreen screen) screen.showTurning(MendIqScreen.Page.SMART);
            }
            case 310 -> log("SHOT smart");
            case 330 -> {
                if (screen(minecraft) != null) screen(minecraft).onClose();
            }
            case 400 -> {
                check(screen(minecraft) == null, "menu closed after close animation");
                run(minecraft, armor("feet", "diamond_boots", 0), armor("legs", "diamond_leggings", 0),
                        armor("chest", "diamond_chestplate", 300), armor("head", "diamond_helmet", 0),
                        "item replace entity @a hotbar.0 with minecraft:experience_bottle 64");
            }
            case 440 -> {
                startLeft = SmartMend.bottlesLeft();
                log("startLeft=" + startLeft + " carried=" + MendingPlan.carriedBottles(player.getInventory()));
                player.setXRot(90);
                minecraft.options.keyUse.setDown(true);
            }
            case 470 -> log("SHOT mending");
            case 640 -> {
                thrown = 64 - MendingPlan.carriedBottles(player.getInventory());
                minecraft.options.keyUse.setDown(false);
                log("SHOT autostop");
            }
            case 700 -> {
                var chest = player.getItemBySlot(EquipmentSlot.CHEST);
                log("thrown=" + thrown + " chest=" + MendingPlan.remaining(chest) + "/" + chest.getMaxDamage());
                check(startLeft > 0, "plan had bottles to throw");
                check(thrown > 0, "bottles were thrown while holding right click");
                check(thrown < 64, "auto stop stopped before all bottles");
                check(thrown <= startLeft + 4, "auto stop did not overshoot");
                check(chest.getDamageValue() < 240, "chestplate got mended");
                log(failed ? "RESULT FAIL" : "RESULT PASS");
                minecraft.stop();
            }
            default -> {
            }
        }
    }
}
