package td.ui.render;

/** A Scorcher's captive out on the board, there as it is or passing into its element and out of it, or the fire it pours. */
public sealed interface LooseCaptiveDraw extends TowerEffectDraw permits CaptiveDraw, CaptivePassDraw, DragonFireDraw {
}
