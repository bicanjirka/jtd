package td.ui.render;

/** What holds a disrupted tower, at its foot: stings where a jam does, panes of mirror where it is blinded, one of each where both do. */
public record TowerSnagDraw(TowerSpriteDraw sprite) implements TowerLifeDraw {
}
