package td.ui.render;

/** A glow round a tower's own picture, {@code strength} 0 to 1; {@code blinded} when what glows is a loss of sight. */
public record TowerGlowDraw(TowerSpriteDraw sprite, float strength, boolean blinded) implements TowerLifeDraw {
}
