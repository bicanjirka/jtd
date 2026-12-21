package td.ui.render;

/**
 * An Obelisk's Menhir on a lane: its foot at {@code x, y}, a cell {@code cell} pixels wide; {@code worn} of its strength
 * gone; {@code landed} 0..1 of the way down from the sky as it falls; {@code gone} 0..1 of the way sunk once it ended;
 * the stone of {@code look}, whose rune it bears.
 */
public record MenhirDraw(float x, float y, float cell, float worn, float landed, float gone, TowerLook look)
        implements TowerLifeDraw {
}
