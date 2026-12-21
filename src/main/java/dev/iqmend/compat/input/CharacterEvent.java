package dev.iqmend.compat.input;

//? if <1.21.9 {
/*/^* Before 1.21.9 typed characters arrive as (char, modifiers); the screens use the 1.21.9+ record shape. ^/
public record CharacterEvent(int codepoint, int modifiers) {
}
*///?}
