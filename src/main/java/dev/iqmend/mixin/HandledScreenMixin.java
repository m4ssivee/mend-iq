package dev.iqmend.mixin;

import dev.iqmend.MendingHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.4 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;

// 26.4 draws each slot as a SlotWidget, at screen coordinates.
@Mixin(SlotWidget.class)
abstract class HandledScreenMixin {
    @Inject(method = "extractWidgetRenderState", at = @At("TAIL"))
    private void mendingInfo$highlightArmor(GuiGraphics context, CallbackInfo ci) {
        var slot = ((SlotWidget) (Object) this).slot();
        if (Minecraft.getInstance().gui.screen() instanceof InventoryScreen && slot.isActive() && slot.hasItem()) {
            MendingHud.drawHighlightAt(context, slot, ((SlotWidget) (Object) this).getX() + 1, ((SlotWidget) (Object) this).getY() + 1);
        }
    }
}
*///?} else {
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

@Mixin(AbstractContainerScreen.class)
abstract class HandledScreenMixin {
    //? if >=26.1 {
    /*@Inject(method = "extractSlot", at = @At("TAIL"))
    *///?} else {
    @Inject(method = "renderSlot", at = @At("TAIL"))
    //?}
    //? if >=1.21.11 {
    private void mendingInfo$highlightArmor(GuiGraphics context, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
    //?} else {
    /*private void mendingInfo$highlightArmor(GuiGraphics context, Slot slot, CallbackInfo ci) {
    *///?}
        if ((Object) this instanceof InventoryScreen && slot.hasItem()) {
            MendingHud.drawHighlight(context, slot);
        }
    }
}
//?}
