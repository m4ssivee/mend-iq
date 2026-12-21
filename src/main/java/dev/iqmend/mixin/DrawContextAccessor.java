package dev.iqmend.mixin;

//? if >=1.21.6 {
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiGraphics.class)
public interface DrawContextAccessor {
    @Accessor("guiRenderState")
    GuiRenderState mendIq$state();
}
//?} else {
/*/^* Not used (and not in the mixin config) before 1.21.6. ^/
public interface DrawContextAccessor {
}
*///?}
