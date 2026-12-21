package dev.iqmend.compat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//? if <1.21.9 {
/*import dev.iqmend.compat.input.CharacterEvent;
import dev.iqmend.compat.input.KeyEvent;
import dev.iqmend.compat.input.MouseButtonEvent;
*///?}

/**
 * Base of Lyrica's screens. From 1.21.9 the game passes input as event records and this adds nothing. Before 1.21.9
 * it turns the game's (x, y, button) / (key, scancode, modifiers) / (char, modifiers) calls into the same record
 * methods, so the screens override one set of methods on every version.
 */
@Environment(EnvType.CLIENT)
public abstract class InputScreen extends Screen {
    protected InputScreen(Component title) {
        super(title);
    }

    /**
     * Call first in {@code render}. Up to 1.21.5 the game does not draw the background itself (Screen.render did, and
     * Lyrica's screens replace render), so it is drawn here; from 1.21.6 the game draws it before render: nothing to do.
     */
    protected void backgroundBeforeRender(GuiGraphics g, int mouseX, int mouseY, float delta) {
        //? if <1.21.6 {
        /*this.renderBackground(g, mouseX, mouseY, delta);
        *///?}
    }
    //? if >=26.4 {
    /*// 26.4 dropped the mouse position and partial tick from Screen.extractBackground / extractRenderState (they come
    // from the extractor now). These pass them on, so the screens override the same four-argument methods as on 26.1-26.3.
    @Override
    public final void extractBackground(GuiGraphics g) {
        this.extractBackground(g, g.mouseX(), g.mouseY(), g.partialTicks());
    }

    @Override
    public final void extractRenderState(GuiGraphics g) {
        this.extractRenderState(g, g.mouseX(), g.mouseY(), g.partialTicks());
    }

    public void extractBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g);
    }

    public void extractRenderState(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g);
    }
    *///?}
    //? if <1.21.9 {
    /*
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(event.x(), event.y(), event.button());
    }

    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return super.mouseDragged(event.x(), event.y(), event.button(), dx, dy);
    }

    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(event.x(), event.y(), event.button());
    }

    public boolean keyPressed(KeyEvent event) {
        return super.keyPressed(event.key(), event.scancode(), event.modifiers());
    }

    public boolean charTyped(CharacterEvent event) {
        return super.charTyped((char)event.codepoint(), event.modifiers());
    }

    @Override
    public final boolean mouseClicked(double x, double y, int button) {
        return this.mouseClicked(new MouseButtonEvent(x, y, button), false);
    }

    @Override
    public final boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return this.mouseDragged(new MouseButtonEvent(x, y, button), dx, dy);
    }

    @Override
    public final boolean mouseReleased(double x, double y, int button) {
        return this.mouseReleased(new MouseButtonEvent(x, y, button));
    }

    @Override
    public final boolean keyPressed(int key, int scancode, int modifiers) {
        return this.keyPressed(new KeyEvent(key, scancode, modifiers));
    }

    @Override
    public final boolean charTyped(char c, int modifiers) {
        return this.charTyped(new CharacterEvent(c, modifiers));
    }
    *///?}
}
