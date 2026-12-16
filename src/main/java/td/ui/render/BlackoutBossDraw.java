package td.ui.render;

/**
 * What the Blackout's fight shows of its own. Wherever one is of a lamp, that is the number of the arm that holds it, or
 * {@link #HOST_LIGHT}.
 */
public sealed interface BlackoutBossDraw extends BossDraw permits BlackoutArmDraw, BlackoutLostArmDraw, BlackoutLightDraw,
        BlackoutBeamDraw, BlackoutPulseDraw, BlackoutTouchDraw, BlackoutShieldDraw, BlackoutWreckDraw {

    int LAMPS = 4;
    /** Of no lamp's colour: the light that comes back as it dies, and the one its squads come by. */
    int HOST_LIGHT = LAMPS;
    /** The lamp its shield is of. */
    int SHIELD_LAMP = 2;
}
