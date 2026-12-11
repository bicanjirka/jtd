package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobPhase;

/**
 * Which of its bodies a boss wears that hits wear down: how far its fight has got, and how far hits have worn it since.
 * Both its frame builder and its being read it, one by the number the other is handed.
 */
record BossPoses(int phase, int wear) {

    /** How far a phase wears it: from whole to this many less one. */
    static final int WEARS = 4;

    /** How many phases the numbers have room for. */
    private static final int PHASES = 8;
    /** How many bodies there are by these numbers. */
    static final int BODIES = PHASES * WEARS;
    private static final PoseNumber NUMBER = new PoseNumber(PHASES, WEARS);

    static BossPoses of(DefinedEnemyMob mob) {
        MobPhase phase = mob.appearance().phase();
        return new BossPoses(phase.shown(), Math.min(WEARS - 1, (int) ((1f - phase.left()) * WEARS)));
    }

    static BossPoses numbered(int number) {
        return new BossPoses(NUMBER.digit(number, 0), NUMBER.digit(number, 1));
    }

    int number() {
        return NUMBER.of(this.phase, this.wear);
    }
}
