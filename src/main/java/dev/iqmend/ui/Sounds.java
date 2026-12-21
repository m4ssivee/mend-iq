package dev.iqmend.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public final class Sounds {
    private Sounds() {}

    /** 26.4 takes UI sounds only as holders. */
    //? if >=26.4 {
    /*public static net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> holder(net.minecraft.sounds.SoundEvent e) {
        return net.minecraft.core.Holder.direct(e);
    }
    *///?} else {
    public static net.minecraft.sounds.SoundEvent holder(net.minecraft.sounds.SoundEvent e) {
        return e;
    }
    //?}

    public static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f
                //? if >=26.4 {
                /*, 1f
                *///?}
        ));
    }
}
