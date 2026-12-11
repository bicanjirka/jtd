package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobWallCharge;

import java.util.List;

/**
 * Which of its bodies the Minotaur wears: the phase it shows, whose Bloodlust lights its horns, and how many of its
 * horns a stopped charge broke. Both its frame builder and its being read it, one by the number the other is handed.
 */
record MinotaurPoses(int phase, int broken) {

    /** It has two horns, and three phases. */
    static final int HORNS = 2;
    private static final int PHASES = 3;
    private static final PoseNumber NUMBER = new PoseNumber(PHASES, HORNS + 1);

    static MinotaurPoses of(DefinedEnemyMob mob) {
        int stopped = 0;
        for (MobWallCharge.Ended ended : mob.appearance().mechanic(MobWallCharge.class).map(MobWallCharge::ended).orElse(List.of())) {
            if (!ended.through()) {
                stopped++;
            }
        }
        return new MinotaurPoses(Math.min(PHASES - 1, mob.appearance().phase().shown()), Math.min(HORNS, stopped));
    }

    static MinotaurPoses numbered(int number) {
        return new MinotaurPoses(NUMBER.digit(number, 0), NUMBER.digit(number, 1));
    }

    int number() {
        return NUMBER.of(this.phase, this.broken);
    }
}
