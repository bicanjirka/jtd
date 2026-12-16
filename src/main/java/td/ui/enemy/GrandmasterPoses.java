package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobEscort;

import java.util.List;
import java.util.Optional;

/**
 * Which of its bodies the Grandmaster wears: how far its fight has worn it, and how its great shield is, which it carries
 * for as long as the rule of its escort shelters it: a square for each of its guards.
 */
record GrandmasterPoses(BossPoses worn, int shield) {

    /** How many squares the shield has. */
    static final int SQUARES = 4;

    private static final int DROPPED = 0;
    /** Whole, its guards yet to come. */
    private static final int ALONE = 1;
    /** From here on, a bit for each square whose guard lives. */
    private static final int GUARDED = 2;
    private static final PoseNumber NUMBER = new PoseNumber(GUARDED + (1 << SQUARES), BossPoses.BODIES);

    /** How one square of the shield is. */
    enum Square {
        WHOLE, LIT, CRACKED
    }

    static GrandmasterPoses of(DefinedEnemyMob mob) {
        return new GrandmasterPoses(BossPoses.of(mob), shieldOf(mob));
    }

    static GrandmasterPoses numbered(int number) {
        return new GrandmasterPoses(BossPoses.numbered(NUMBER.digit(number, 1)), NUMBER.digit(number, 0));
    }

    private static int shieldOf(DefinedEnemyMob mob) {
        Optional<MobEscort> escort = mob.appearance().mechanic(MobEscort.class);
        if (escort.isEmpty() || escort.get().broken().isPresent()) {
            return DROPPED;
        }
        List<DefinedEnemyMob> guards = escort.get().guards();
        if (guards.isEmpty()) {
            return ALONE;
        }
        int living = 0;
        for (int i = 0; i < Math.min(SQUARES, guards.size()); i++) {
            living |= guards.get(i).isDead() ? 0 : 1 << i;
        }
        return GUARDED + living;
    }

    int number() {
        return NUMBER.of(this.shield, this.worn.number());
    }

    boolean carriesShield() {
        return this.shield != DROPPED;
    }

    /** How square {@code i} of the shield it carries is, that of the {@code i}th guard that came. */
    Square square(int i) {
        if (this.shield == ALONE) {
            return Square.WHOLE;
        }
        return (this.shield - GUARDED & 1 << i) != 0 ? Square.LIT : Square.CRACKED;
    }
}
