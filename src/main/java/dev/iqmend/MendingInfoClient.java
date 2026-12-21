package dev.iqmend;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
*///?} else {
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//?}
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
//?} else if >=1.21.4 {
/*import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
*///?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
*///?}
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
*///?} else if >=1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
//?}

public final class MendingInfoClient implements ClientModInitializer {
    static final String ID = "iq_mend";
    static final MendingLoadout LOADOUT = new MendingLoadout();
    static MendingConfig config;

    static void setEnabled(boolean enabled) {
        config.enabled = enabled;
        LOADOUT.update(enabled ? Minecraft.getInstance().player : null);
    }

    // Vanilla key binds (Options > Controls > Key Binds > Mend IQ).
    static final KeyMapping OPEN_MENU = key("key.iq_mend.open_menu", InputConstants.KEY_I);
    static final KeyMapping TOGGLE = key("key.iq_mend.toggle", InputConstants.UNKNOWN.getValue());

    private static KeyMapping key(String name, int code) {
        //? if >=1.21.9 {
        var mapping = new KeyMapping(name, code, Category.MEND_IQ);
        //?} else {
        /*var mapping = new KeyMapping(name, code, "key.categories.iq_mend");
        *///?}
        //? if >=26.1 {
        /*return KeyMappingHelper.registerKeyMapping(mapping);
        *///?} else {
        return KeyBindingHelper.registerKeyBinding(mapping);
        //?}
    }

    //? if >=1.21.9 {
    private static final class Category {
        static final KeyMapping.Category MEND_IQ = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("iq_mend", "main"));
    }
    //?}

    /** Binds the toggle key from the menu, as the Controls screen would. */
    static void bindToggle(InputConstants.Key key) {
        var client = Minecraft.getInstance();
        TOGGLE.setKey(key);
        KeyMapping.resetMapping();
        client.options.save();
    }

    private static boolean migrated;

    private static void handleKeys(Minecraft client) {
        if (!migrated && client.options != null) {
            migrated = true;
            // Older configs kept the toggle key themselves: move it into the vanilla binding once.
            if (config.toggleKey != null) {
                try {
                    bindToggle(InputConstants.getKey(config.toggleKey));
                } catch (RuntimeException ignored) {
                }
                config.toggleKey = null;
                config.save();
            }
        }
        while (OPEN_MENU.consumeClick()) {
            if (client.player != null) client.setScreen(new MendIqScreen(null));
        }
        while (TOGGLE.consumeClick()) toggle(client);
    }

    private static void toggle(Minecraft client) {
        if (client.player == null) return;
        setEnabled(!config.enabled);
        config.save();
        String message = config.enabled ? "Mend IQ: On" : "Mend IQ: Off";
        client.gui.setOverlayMessage(Component.literal(message), false);
    }

    static InputConstants.Key key(KeyEvent input) {
        //? if >=1.21.9 {
        return InputConstants.getKey(input);
        //?} else {
        /*return InputConstants.getKey(input.key(), input.scancode());
        *///?}
    }

    @Override
    public void onInitializeClient() {
        config = MendingConfig.load();
        if (Boolean.getBoolean("iqmend.selftest")) {
            try {
                Class.forName("dev.iqmend.SelfTest").getMethod("start").invoke(null);
            } catch (ReflectiveOperationException ignored) {
            }
        }
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            handleKeys(client);
            if (config.enabled) {
                LOADOUT.update(client.player);
                SmartMend.tick(client);
            }
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (world.isClientSide()) SmartMend.onUse(Minecraft.getInstance(), player.getItemInHand(hand));
            //? if >=1.21.2 {
            return InteractionResult.PASS;
            //?} else {
            /*return net.minecraft.world.InteractionResultHolder.pass(player.getItemInHand(hand));
            *///?}
        });
        //? if >=26.2 {
        /*PictureInPictureRendererRegistry.register(context -> new dev.iqmend.book.MendBookRenderer());
        *///?} else if >=26.1 {
        /*PictureInPictureRendererRegistry.register(context -> new dev.iqmend.book.MendBookRenderer(context.bufferSource()));
        *///?} else if >=1.21.6 {
        SpecialGuiElementRegistry.register(context -> new dev.iqmend.book.MendBookRenderer(context.vertexConsumers()));
        //?}
        //? if >=26.4 {
        /*HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath(ID, "armor"),
                context -> MendingHud.render(context, config));
        *///?} else if >=1.21.6 {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath(ID, "armor"),
                (context, tickCounter) -> MendingHud.render(context, config));
        //?} else if >=1.21.4 {
        /*HudLayerRegistrationCallback.EVENT.register(layers -> layers.attachLayerAfter(IdentifiedLayer.HOTBAR_AND_BARS,
                Identifier.fromNamespaceAndPath(ID, "armor"), (context, tickCounter) -> MendingHud.render(context, config)));
        *///?} else {
        /*HudRenderCallback.EVENT.register((context, tickCounter) -> MendingHud.render(context, config));
        *///?}
    }
}
