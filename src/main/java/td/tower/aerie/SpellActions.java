package td.tower.aerie;

/**
 * What a stone's spell is, told to whoever asks: how it is aimed, what an aim would do, the cast itself, or where the
 * tower would cast it. Each answers {@code R}.
 *
 * @param <R> what the asker makes of the spell
 */
interface SpellActions<R> {

    /**
     * Eagles fly from the nest at {@code flyCells} cells a second to one visible enemy within {@code nearCells} of its
     * exit along its lane, no Boss and none another Aerie's eagles carry already; they carry it back {@code backCells}
     * along its lane at {@code carryCells} a second.
     */
    R eagles(float nearCells, float flyCells, float backCells, float carryCells);

    /**
     * A ring grows from the tower at {@code cellsPerSecond} over the whole board; each enemy it passes is frozen in ice
     * that holds the immune, through a Shield, withered as long, takes one Unravel and {@code points} of magic damage.
     */
    R ring(float cellsPerSecond, float points);
}
