package dev.iqmend.mixin;

import dev.iqmend.SmartMend;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftClientMixin {
    // Auto stop: skip the click entirely, so no packet or swing is sent for it.
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void mendIq$autoStop(CallbackInfo ci) {
        if (SmartMend.blockUse((Minecraft) (Object) this)) ci.cancel();
    }
}
