package dev.iqmend;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.SoundCategory;
import net.minecraft.world.GameMode;

public final class SmartMendGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(client -> {
            client.options.getSoundVolumeOption(SoundCategory.MASTER).setValue(0.0);
            MendingInfoClient.config = new MendingConfig();
        });
        context.runOnClient(client -> client.getWindow().setWindowedSize(1600, 900));
        context.waitTicks(5);
        long[] base = {0};
        context.runOnClient(client -> {
            base[0] = System.currentTimeMillis();
            MendIqScreen.clock = () -> base[0];
            client.setScreen(new MendIqScreen(client.currentScreen));
        });
        context.waitForScreen(MendIqScreen.class);
        for (long step = 0; step <= 2400; step += 60) {
            final long at = step;
            context.runOnClient(client -> MendIqScreen.clock = () -> base[0] + at);
            context.waitTicks(2);
            context.takeScreenshot("intro-" + at);
        }
        // Page turn frames.
        context.runOnClient(client -> {
            MendIqScreen.clock = () -> base[0] + 3000;
            ((MendIqScreen) client.currentScreen).showTurning(MendIqScreen.Page.SMART);
        });
        for (long step = 0; step <= 400; step += 40) {
            final long at = step;
            context.runOnClient(client -> MendIqScreen.clock = () -> base[0] + 3000 + at);
            context.waitTicks(2);
            context.takeScreenshot("turn-" + at);
        }
        // Close frames: the book flies back, shuts and shrinks away, then the screen goes.
        context.runOnClient(client -> {
            MendIqScreen.clock = () -> base[0] + 5000;
            client.currentScreen.close();
        });
        for (long step = 0; step < 600; step += 40) {
            final long at = step;
            context.runOnClient(client -> MendIqScreen.clock = () -> base[0] + 5000 + at);
            context.waitTicks(1);
            context.takeScreenshot("close-" + at);
        }
        context.runOnClient(client -> MendIqScreen.clock = () -> base[0] + 5700);
        context.waitFor(client -> !(client.currentScreen instanceof MendIqScreen));
        context.runOnClient(client -> {
            MendIqScreen.clock = System::currentTimeMillis;
            var screen = new MendIqScreen(client.currentScreen);
            client.setScreen(screen);
            screen.skipIntro();
        });
        context.waitForScreen(MendIqScreen.class);
        context.runOnClient(client -> client.getWindow().setWindowedSize(854, 480));
        context.waitTicks(5);
        for (var page : MendIqScreen.Page.values()) {
            context.runOnClient(client -> ((MendIqScreen) client.currentScreen).show(page));
            context.waitTicks(8);
            context.takeScreenshot("ui-" + page.name().toLowerCase());
        }
        context.runOnClient(client -> client.getWindow().setWindowedSize(1600, 900));
        context.waitTicks(10);
        context.runOnClient(client -> ((MendIqScreen) client.currentScreen).show(MendIqScreen.Page.SMART));
        context.waitTicks(8);
        context.takeScreenshot("ui-smart-large");
        context.runOnClient(client -> ((MendIqScreen) client.currentScreen).show(MendIqScreen.Page.HUD));
        context.waitTicks(8);
        context.takeScreenshot("ui-hud-large");
        context.runOnClient(client -> client.getWindow().setWindowedSize(854, 480));
        context.waitTicks(10);
        context.runOnClient(client -> client.setScreen(null));
        try (var world = context.worldBuilder().create()) {
            var server = world.getServer();
            // Boots full, leggings slightly damaged, chestplate badly damaged, helmet nearly broken.
            int[] damage = {0, 20, 200, 340};
            server.runOnServer(game -> {
                var player = game.getPlayerManager().getPlayerList().getFirst();
                player.changeGameMode(GameMode.SURVIVAL);
                var mending = game.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT)
                        .getOrThrow(Enchantments.MENDING);
                Item[] items = {Items.DIAMOND_BOOTS, Items.DIAMOND_LEGGINGS, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_HELMET};
                for (int i = 0; i < items.length; i++) {
                    var stack = new ItemStack(items[i]);
                    stack.addEnchantment(mending, 1);
                    stack.setDamage(damage[i]);
                    player.equipStack(MendingLoadout.SLOTS[i], stack);
                }
                player.getInventory().setStack(0, new ItemStack(Items.EXPERIENCE_BOTTLE, 20));
                player.getInventory().setSelectedSlot(0);
            });
            context.waitFor(client -> client.player.getEquippedStack(EquipmentSlot.HEAD).isOf(Items.DIAMOND_HELMET)
                    && MendingPlan.carriedBottles(client.player.getInventory()) == 20);
            context.waitTicks(10);
            context.runOnClient(client -> client.inGameHud.getChatHud().clear(false));
            context.takeScreenshot("smart-hud-start");
            context.runOnClient(client -> {
                int missing = MendingInfoClient.LOADOUT.missing(client.player);
                int[] needed = MendingInfoClient.LOADOUT.neededCounts(client.player);
                System.out.println("[smart-test] missing=" + missing + " needed=" + java.util.Arrays.toString(needed)
                        + " left=" + SmartMend.bottlesLeft());
                require(missing > 0, "20 bottles should not be enough for this armor");
                require(needed[0] == 0, "Full boots should need nothing");
            });

            // Give enough bottles, then hold right click and let auto stop end the throw.
            // Smart mend case: only the chestplate is damaged, the rest are full.
            server.runOnServer(game -> {
                var player = game.getPlayerManager().getPlayerList().getFirst();
                for (var slot : MendingLoadout.SLOTS) player.getEquippedStack(slot).setDamage(0);
                player.getEquippedStack(EquipmentSlot.CHEST).setDamage(300);
                player.getInventory().setStack(0, new ItemStack(Items.EXPERIENCE_BOTTLE, 64));
            });
            context.waitFor(client -> MendingPlan.carriedBottles(client.player.getInventory()) == 64
                    && client.player.getEquippedStack(EquipmentSlot.CHEST).getDamage() == 300);
            context.waitTicks(3);
            int startLeft = context.computeOnClient(client -> SmartMend.bottlesLeft());
            context.runOnClient(client -> {
                client.player.setPitch(90);
                client.options.useKey.setPressed(true);
            });
            for (int i = 0; i < 24; i++) {
                context.waitTicks(4);
                context.takeScreenshot("smart-hud-mending-" + i);
            }
            context.waitTicks(120);
            context.takeScreenshot("smart-hud-autostop");
            int thrown = context.computeOnClient(client -> 64 - MendingPlan.carriedBottles(client.player.getInventory()));
            context.runOnClient(client -> client.options.useKey.setPressed(false));
            context.waitTicks(60);
            context.runOnClient(client -> {
                var player = client.player;
                StringBuilder state = new StringBuilder();
                for (var slot : MendingLoadout.SLOTS) {
                    var stack = player.getEquippedStack(slot);
                    state.append(MendingPlan.remaining(stack)).append('/').append(stack.getMaxDamage()).append(' ');
                }
                System.out.println("[smart-test] startLeft=" + startLeft + " thrown=" + thrown + " armor=" + state
                        + " left=" + SmartMend.bottlesLeft());
                require(thrown < 64, "Auto stop should stop before every bottle is thrown");
                require(thrown <= startLeft + 4, "Auto stop should not overshoot much");
            });
            context.takeScreenshot("smart-hud-done");
            context.runOnClient(client -> client.setScreen(new InventoryScreen(client.player)));
            context.waitTicks(3);
            context.takeScreenshot("smart-inventory");
            context.runOnClient(client -> client.currentScreen.close());
            // Smart mend targeting: helmet worn and damaged, the others taken off into the inventory.
            server.runOnServer(game -> {
                var player = game.getPlayerManager().getPlayerList().getFirst();
                player.getEquippedStack(EquipmentSlot.HEAD).setDamage(200);
                player.getEquippedStack(EquipmentSlot.CHEST).setDamage(100);
                for (int i = 0; i < 3; i++) {
                    player.getInventory().setStack(20 + i, player.getEquippedStack(MendingLoadout.SLOTS[i]).copy());
                    player.equipStack(MendingLoadout.SLOTS[i], ItemStack.EMPTY);
                }
            });
            context.waitFor(client -> client.player.getEquippedStack(EquipmentSlot.FEET).isEmpty()
                    && client.player.getEquippedStack(EquipmentSlot.HEAD).getDamage() == 200);
            context.waitTicks(5);
            context.takeScreenshot("smart-target");
            context.runOnClient(client -> {
                var screen = new MendIqScreen(null);
                client.setScreen(screen);
                screen.skipIntro();
            });
            context.waitForScreen(MendIqScreen.class);
            context.runOnClient(client -> ((MendIqScreen) client.currentScreen).show(MendIqScreen.Page.HUD));
            context.waitTicks(8);
            context.takeScreenshot("ui-in-world");
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
