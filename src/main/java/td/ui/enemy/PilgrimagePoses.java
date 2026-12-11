package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobPhase;
import td.enemy.SharedFaithTrait;

import java.util.Optional;

/**
 * Which of its bodies the Pilgrimage wears, and the lamps of faith its train carries. Both its frame builder and its
 * being read it, one by the number the other is handed.
 *
 * @param stage how far on its way it is: alone, leading its march, at the height of it, or on its last mile
 * @param worn  how far hits have worn it in that stage
 * @param bare  whether every lamp of its train is out
 */
record PilgrimagePoses(int stage, int worn, boolean bare) {

    static final int ALONE = 0;
    static final int LEADING = 1;
    static final int EXALTED = 2;
    static final int LAST_MILE = 3;
    private static final PoseNumber NUMBER = new PoseNumber(LAST_MILE + 1, BossPoses.WEARS, 2);
    /** The most lamps its train has room for: one for each of its pilgrims whose death strips it, up to these. */
    static final int LAMPS = 75;
    /** The train goes by the band, from its hem up. */
    static final int BANDS = 5;
    static final int LAMPS_A_BAND = LAMPS / BANDS;
    static PilgrimagePoses of(DefinedEnemyMob mob) {
        MobPhase phase = mob.appearance().phase();
        int stage = phase.isLast() ? LAST_MILE : Math.min(phase.shown(), EXALTED);
        // Before its last mile it wears down over all the health above the mile's mark, which no phase between ends.
        float lost = 1f - phase.left();
        int worn = stage == ALONE ? 0 : Math.clamp((int) (lost * BossPoses.WEARS), 0, BossPoses.WEARS - 1);
        return new PilgrimagePoses(stage, worn, lampsLit(mob) == 0);
    }

    static PilgrimagePoses numbered(int number) {
        return new PilgrimagePoses(NUMBER.digit(number, 0), NUMBER.digit(number, 1), NUMBER.digit(number, 2) == 1);
    }

    int number() {
        return NUMBER.of(this.stage, this.worn, this.bare ? 1 : 0);
    }

    /** How many lamps burn on it still: one for each pilgrim yet to be killed before it is stripped bare. */
    static int lampsLit(DefinedEnemyMob mob) {
        return Math.clamp(faith(mob) - mob.appearance().called().killed(), 0, LAMPS);
    }

    /** How many of its pilgrims must be killed to strip it bare; none for a mob whose faith they do not share. */
    static int faith(DefinedEnemyMob mob) {
        Optional<SharedFaithTrait> shared = mob.definition().trait(SharedFaithTrait.class);
        return shared.isPresent() ? shared.get().fallenToStrip() : 0;
    }
}
