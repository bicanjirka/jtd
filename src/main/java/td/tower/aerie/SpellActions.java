package td.tower.aerie;

/**
 * What a stone's spell is, told to whoever asks: how it is aimed, what an aim would do, the cast itself, or where the
 * tower would cast it. Each answers {@code R}.
 *
 * @param <R> what the asker makes of the spell
 */
interface SpellActions<R> {

    /**
     * Eagles fly from the nest at {@code flyCells} cells a second to one visible enemy, no Boss and none that
     * eagles of any Aerie took before; they carry it back {@code backCells} along its lane at {@code carryCells} a second.
     */
    R eagles(float flyCells, float backCells, float carryCells);

    /**
     * A ring grows from the tower at {@code cellsPerSecond} over the whole board; each enemy it passes is frozen in ice
     * that holds the immune, through a Shield, withered as long, takes one Unravel and, as magic, the damage of {@code missiles} of the
     * tower's Ruby missiles.
     */
    R ring(float cellsPerSecond, int missiles);
}
