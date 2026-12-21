package dev.iqmend.compat.input;

//? if <1.21.9 {
/*/^* Before 1.21.9 key presses arrive as three ints; the screens use the 1.21.9+ record shape (see InputScreen). ^/
public record KeyEvent(int key, int scancode, int modifiers) {
}
*///?}
