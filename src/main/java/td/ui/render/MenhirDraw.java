package td.ui.render;

/**
 * An Obelisk's Menhir on a lane: its foot at {@code x, y}, a cell {@code cell} pixels wide; {@code worn} of its strength
 * gone; {@code fall} 0..1 of the way down, from {@code rise} pixels up the board, then {@code settle} 0..1 of the way through its landing;
 * {@code gone} 0..1 of the way through its end, {@code broken} when it was worn through rather than its time over; the
 * stone of {@code look}, whose rune it bears.
 */
public record MenhirDraw(float x, float y, float cell, float worn, float rise, float fall, float settle, float gone, boolean broken,
                         TowerLook look) implements TowerLifeDraw {
}
