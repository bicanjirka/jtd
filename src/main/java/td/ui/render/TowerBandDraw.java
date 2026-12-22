package td.ui.render;

/** The bands round a tower's own picture, under it: the enemies' while they disrupt it, the player's hand's while it is selected. */
public record TowerBandDraw(TowerSpriteDraw sprite) implements TowerLifeDraw {
}
