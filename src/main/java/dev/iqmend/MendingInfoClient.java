package dev.iqmend;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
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

    public static void onKeyPress(KeyEvent input) {
        if (config == null || config.toggleKey == null || !config.toggleKey.equals(keyName(input))) return;
        var client = Minecraft.getInstance();
        if (client.player == null || client.screen != null || client.getOverlay() != null) return;
        setEnabled(!config.enabled);
        config.save();
        String message = config.enabled ? "Mend IQ: On" : "Mend IQ: Off";
        client.gui.setOverlayMessage(Component.literal(message), false);
    }

    static String keyName(KeyEvent input) {
        //? if >=1.21.9 {
        return InputConstants.getKey(input).getName();
        //?} else {
        /*return InputConstants.getKey(input.key(), input.scancode()).getName();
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
