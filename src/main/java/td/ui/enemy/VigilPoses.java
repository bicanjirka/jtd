package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.CandleRule;
import td.enemy.DefinedEnemyMob;

import java.util.Optional;

/**
 * Which of its bodies the Vigil wears: how far its fight has got and hits have worn it, or that it kneels. Both its
 * frame builder and its being read it, one by the number the other is handed.
 */
record VigilPoses(BossPoses worn, boolean kneels) {

    /** How high over its ground the hand that carries its flame is, in body radii. */
    static final double HAND_UP = 3.1;
    /** The phase it throws its armor off in. */
    static final int MARTYR = 2;
    private static final PoseNumber NUMBER = new PoseNumber(2, MARTYR + 1, BossPoses.WEARS);

    static VigilPoses of(DefinedEnemyMob mob) {
        return new VigilPoses(BossPoses.of(mob), mob.hasEffect(EffectKind.KNEELING));
    }

    static VigilPoses numbered(int number) {
        return new VigilPoses(new BossPoses(NUMBER.digit(number, 1), NUMBER.digit(number, 2)), NUMBER.digit(number, 0) == 1);
    }

    /** One that kneels does so in a single body, however worn. */
    int number() {
        return this.kneels ? NUMBER.of(1, MARTYR, BossPoses.WEARS - 1) : NUMBER.of(0, this.worn.phase(), this.worn.wear());
    }

    boolean isMartyr() {
        return this.worn.phase() >= MARTYR;
    }

    /** How many candles its rule sets round it; none for a mob with no such rule. */
    static int candles(DefinedEnemyMob mob) {
        Optional<CandleRule> rule = mob.definition().fight().mechanic(CandleRule.class);
        return rule.isPresent() ? rule.get().count() : 0;
    }
}
