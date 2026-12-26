package td.enemy;

import td.util.TickRate;

/**
 * How the plates of the Caldera's crust fall shut under their own weight once the cold lets go of them. It decides nothing
 * of the fight, but the board shows it and it is heard, and both must go by the same ticks.
 */
public final class CrustFall {

    /** How long after it warms the crust still counts as cold: until then no new cold flings its plates open anew. */
    public static final int CALM_TICKS = Math.round(1.2f * TickRate.TICKS_PER_SECOND);
    /** How far open a crust that is only chilled holds them, 1 being as far as a frozen one does. */
    public static final float CHILLED_OPEN = 0.46f;

    /** How much of its speed a swing loses each tick: as they are let go while opening, and as they fall. */
    private static final float LET_GO_DRAG = 0.6f;
    private static final float FALLING_DRAG = 0.15f;
    private static final float WEIGHT = 0.009f;

    /** How many ticks after a thaw they slam shut, and how many after one that leaves the crust chilled they come to rest. */
    public static final int SHUT_AFTER_TICKS = ticksDownTo(0f);
    public static final int AT_REST_AFTER_TICKS = ticksDownTo(CHILLED_OPEN);

    private CrustFall() {
    }

    /** What the {@code speed} they swing at, above 0 while they still open, is a tick later with nothing to hold them. */
    public static float speedAfter(float speed) {
        return speed * (1f - (speed > 0f ? LET_GO_DRAG : FALLING_DRAG)) - WEIGHT;
    }

    private static int ticksDownTo(float goal) {
        int ticks = 0;
        float speed = 0f;
        for (float open = 1f; open > goal; open += speed) {
            speed = speedAfter(speed);
            ticks++;
        }
        return ticks;
    }
}
