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

    static BossPoses of(DefinedEnemyMob mob) {
        MobPhase phase = mob.appearance().phase();
        return new BossPoses(phase.shown(), Math.min(WEARS - 1, (int) ((1f - phase.left()) * WEARS)));
    }

    static BossPoses numbered(int number) {
        return new BossPoses(number / WEARS, number % WEARS);
    }

    int number() {
        return this.phase * WEARS + this.wear;
    }
}
