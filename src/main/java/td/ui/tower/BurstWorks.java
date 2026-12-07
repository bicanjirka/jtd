package td.ui.tower;

import td.ui.render.TowerLook;

import java.util.Map;

/**
 * The works of the Burst and its forks: the onager, the Stormcaller's coil under a ball of light, and the Hexer's
 * violet glass in brass claws. A fork's top turns slowly on the wall clock (the coil's prongs, the hexes flowing in the
 * glass) as a head turned in steps; nothing of theirs aims.
 */
final class BurstWorks {

    private BurstWorks() {
    }

    /** The looks this family draws, each with its design: {@link TowerWorks}' line for the family. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.BURST, new OnagerDesign(), TowerLook.STORMCALLER, new StormcallerDesign(),
                TowerLook.HEXER, new HexerDesign());
    }}
