package dev.iqmend.book;

import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;
import net.minecraft.client.render.entity.model.BookModel;
import net.minecraft.util.Identifier;

/** The enchanting book drawn around the center of its rectangle, so it can grow without clipping. */
public record MendBookState(BookModel bookModel, Identifier texture, float open, float flip,
                            int x1, int y1, int x2, int y2, float scale, ScreenRect scissorArea, ScreenRect bounds)
        implements SpecialGuiElementRenderState {
    public MendBookState(BookModel bookModel, Identifier texture, float open, float flip,
                         int x1, int y1, int x2, int y2, float scale, ScreenRect scissorArea) {
        this(bookModel, texture, open, flip, x1, y1, x2, y2, scale, scissorArea,
                SpecialGuiElementRenderState.createBounds(x1, y1, x2, y2, scissorArea));
    }
}
