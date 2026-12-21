package dev.iqmend.book;

//? if >=1.21.6 {
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.resources.Identifier;

/** The enchanting book drawn around the center of its rectangle, so it can grow without clipping. */
public record MendBookState(BookModel bookModel, Identifier texture, float open, float flip,
                            int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea, ScreenRectangle bounds)
        implements PictureInPictureRenderState {
    public MendBookState(BookModel bookModel, Identifier texture, float open, float flip,
                         int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea) {
        this(bookModel, texture, open, flip, x0, y0, x1, y1, scale, scissorArea,
                PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea));
    }
}
//?} else {
/*/^* Not used before 1.21.6: the book is drawn straight into the GUI there. ^/
final class MendBookState {
}
*///?}
