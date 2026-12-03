package td.ui.tower;

import td.ui.render.TowerLook;

import java.util.Map;

/**
 * The works of the Burst and its forks: the onager, the Stormcaller's coil under a ball of light, and the Hexer's
 * violet glass in brass claws. A fork's top turns slowly on the wall clock (the coil's prongs, the hexes flowing in the
 * glass) as a head turned in steps; nothing of theirs aims.
 */
final class BurstWorks {

    /** How fast a fork's top turns, in radians a second: the coil's prongs, the hexes in the glass. */
    private static final double PRONG_TURN = 0.5;
    private static final double GLASS_TURN = 1.3;

    private BurstWorks() {
    }

    /** The looks this family draws, each with its design: {@link TowerWorks}' line for the family. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.BURST, new OnagerDesign(), TowerLook.STORMCALLER, new StormcallerDesign(),
                TowerLook.HEXER, new HexerDesign());
    }

    /** Where {@code look}'s turning top points at {@code seconds} of its wall clock, in radians: 0 for the onager. */
    static double turnOf(TowerLook look, float seconds) {
        if (look == TowerLook.STORMCALLER) {
            return PRONG_TURN * seconds;
        }
        return look == TowerLook.HEXER ? GLASS_TURN * seconds : 0.0;
    }
}
