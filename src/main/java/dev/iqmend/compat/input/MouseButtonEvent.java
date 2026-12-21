package dev.iqmend.compat.input;

//? if <1.21.9 {
/*/^* Before 1.21.9 mouse buttons arrive as (x, y, button); the screens use the 1.21.9+ record shape (see InputScreen). ^/
public record MouseButtonEvent(double x, double y, int button) {
}
*///?}
