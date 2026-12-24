package td.ui.render;

/** {@code captive}, out on the board, passing into its element or out of it as {@code pass} says. */
public record CaptivePassDraw(CaptiveDraw captive, CaptivePass pass) implements LooseCaptiveDraw {
}
