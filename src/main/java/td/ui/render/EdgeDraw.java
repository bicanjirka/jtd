package td.ui.render;

/**
 * {@code draw}, of an enemy that still stands beyond the board's top edge, on its way in or out: over the edge it shows only
 * {@code shown} of the way, 0 to 1, so an enemy neither pops up in the strip there nor vanishes from it.
 */
public record EdgeDraw(BoardDraw draw, float shown) implements BoardDraw {

    @Override
    public BoardDraw unedged() {
        return this.draw;
    }
}
