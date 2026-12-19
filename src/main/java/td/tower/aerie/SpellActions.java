package td.tower.aerie;

/**
 * What a stone's spell may make the Aerie do when its bar is full; each says whether it found a target and cast, or, on
 * a trial, whether it would, doing nothing.
 */
interface SpellActions {

    /**
     * Sends eagles from the nest at {@code flyCells} cells a second to the visible enemy nearest its exit among those
     * at their lane's end, no Boss and none another Aerie's eagles fly for; they carry it back {@code backCells} along
     * its lane at {@code carryCells} a second.
     */
    boolean eagles(float flyCells, float backCells, float carryCells);

    /**
     * While an enemy is in range, a ring grows from the tower at {@code cellsPerSecond} over the whole board; each enemy
     * it passes is frozen in ice that holds the immune, through a Shield, withered as long, takes one Unravel and
     * {@code points} of magic damage.
     */
    boolean ring(float cellsPerSecond, float points);
}
