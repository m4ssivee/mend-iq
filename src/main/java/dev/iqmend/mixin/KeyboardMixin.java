package dev.iqmend.mixin;

import dev.iqmend.MendingInfoClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class KeyboardMixin {
    // Observe gameplay presses only, leaving vanilla bindings and key repeats untouched.
    @Inject(method = "keyPress", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;click(Lcom/mojang/blaze3d/platform/InputConstants$Key;)V"))
    //? if >=1.21.9 {
    private void mendingInfo$toggle(long window, int action, KeyEvent input, CallbackInfo ci) {
        if (action == InputConstants.PRESS) MendingInfoClient.onKeyPress(input);
    }
    //?} else {
    /*private void mendingInfo$toggle(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
        if (action == InputConstants.PRESS) MendingInfoClient.onKeyPress(new KeyEvent(key, scancode, modifiers));
    }
    *///?}
}
