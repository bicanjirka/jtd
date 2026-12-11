package td.ui.render;

import td.path.PathColor;

/**
 * What the Blackout's fight shows of its own. Wherever one is of a lamp, that is the number of the arm that holds it, or
 * {@link #HOST_LIGHT}.
 */
public sealed interface BlackoutBossDraw extends BossDraw permits BlackoutArmDraw, BlackoutLostArmDraw, BlackoutLightDraw,
        BlackoutBeamDraw, BlackoutPulseDraw, BlackoutTouchDraw, BlackoutShieldDraw, BlackoutWreckDraw {

    int LAMPS = 4;
    /** Of no lamp's colour: the light that comes back as it dies, and the one its squads come by. */
    int HOST_LIGHT = LAMPS;

    /** The colour of the light of {@code lamp}. */
    static PathColor colorOf(int lamp) {
        return switch (lamp) {
            case 0 -> PathColor.of(0xB2, 0x7C, 0xFF);
            case 1 -> PathColor.of(0x5C, 0xE8, 0x86);
            case 2 -> PathColor.of(0x6F, 0xC8, 0xFF);
            case 3 -> PathColor.of(0xFF, 0xB0, 0x3A);
            default -> PathColor.of(0xFF, 0xF0, 0xCC);
        };
    }
}
