package dev.iqmend.mixin;

import dev.iqmend.MendingHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
abstract class InventoryScreenMixin extends AbstractContainerScreen<InventoryMenu> {
    protected InventoryScreenMixin(InventoryMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title);
    }

    //? if >=26.4 {
    /*@Inject(method = "extractLabels", at = @At("TAIL"))
    private void mendingInfo$renderBottleEstimates(GuiGraphics context, CallbackInfo ci) {
    *///?} else if >=26.1 {
    /*@Inject(method = "extractLabels", at = @At("TAIL"))
    private void mendingInfo$renderBottleEstimates(GuiGraphics context, int mouseX, int mouseY, CallbackInfo ci) {
    *///?} else {
    @Inject(method = "renderLabels", at = @At("TAIL"))
    private void mendingInfo$renderBottleEstimates(GuiGraphics context, int mouseX, int mouseY, CallbackInfo ci) {
    //?}
        // The recipe book moves the inventory to the right and occupies the space to its left.
        boolean outsidePanel = leftPos >= 30 && leftPos <= (width - imageWidth) / 2;
        MendingHud.renderInventory(context, font, menu, outsidePanel);
    }
}
