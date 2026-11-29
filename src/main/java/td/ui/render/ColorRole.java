package td.ui.render;

/**
 * What a colour is for, keeping the frame model AWT-free: an interface tone, or a board look whose table in
 * {@code td.ui} holds its colour. Text takes any of them, so a term reads in the colour the board draws its thing in.
 */
public sealed interface ColorRole permits Palette, MarkerLook, ZoneLook, EffectLook {
}
