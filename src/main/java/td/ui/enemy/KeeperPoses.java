package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobPhase;
import td.enemy.MobStand;

import java.util.Optional;

/**
 * Which of its bodies the Keeper wears, its glass its phase bar: the upper bulb full while it walks, the sand fallen
 * through it step by step as its middle phase wears on, its sand hanging still in the waist while it stands held out of
 * time, and the glass turned over, full on top again, in its last phase. Both its frame builder and its being read it, one by the
 * number the other is handed.
 *
 * @param glass  0 walking, 1 in its middle phase, 2 turned over
 * @param fallen how many steps of its sand have fallen, 0 to {@link #STEPS} less one
 */
record KeeperPoses(int glass, int fallen, boolean held) {

    /** How many steps the sand falls in. */
    static final int STEPS = 6;
    private static final int GLASSES = 3;
    private static final PoseNumber NUMBER = new PoseNumber(GLASSES, STEPS, 2);

    static KeeperPoses of(DefinedEnemyMob mob) {
        MobPhase phase = mob.appearance().phase();
        int glass = Math.min(GLASSES - 1, phase.shown());
        if (glass != 1) {
            return new KeeperPoses(glass, 0, false);
        }
        int fallen = Math.min(STEPS - 1, (int) ((1f - phase.left()) * STEPS));
        Optional<MobStand> stand = mob.appearance().mechanic(MobStand.class);
        boolean held = stand.isPresent() && stand.get().isStanding();
        return new KeeperPoses(1, fallen, held);
    }

    static KeeperPoses numbered(int number) {
        return new KeeperPoses(NUMBER.digit(number, 0), NUMBER.digit(number, 1), NUMBER.digit(number, 2) == 1);
    }

    int number() {
        return NUMBER.of(this.glass, this.fallen, this.held ? 1 : 0);
    }

    /** How full its upper bulb is, 0 to 1, before a wind-up runs its sand back up. */
    double upper() {
        return this.glass == 1 ? 0.9 - 0.7 * this.fallen / (STEPS - 1) : 0.95;
    }
}
