package td.ui.render;

/**
 * An attendant flying straight to the Warden as she seals: a streak of wax from ({@code fromX, fromY}), as far back as it
 * shows, to the attendant at ({@code toX, toY}), and a pair of wings beating over it.
 *
 * @param cell how wide a cell is, in board pixels
 * @param beat how far through a beat its wings are, 0 to 1, by the distance it has flown
 */
public record WardenFlightDraw(float fromX, float fromY, float toX, float toY, float cell, float beat, float alpha)
        implements WardenBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }
}
