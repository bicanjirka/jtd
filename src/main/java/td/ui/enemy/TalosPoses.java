package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;

/**
 * Which of its bodies Talos wears: in its bright shell or bare, and how much of its vein of ichor hits have drained.
 * Both its frame builder and its being read it, one by the number the other is handed.
 */
record TalosPoses(boolean bare, int drained) {

    /** How many steps the vein drains in, whole to all but empty. */
    static final int STEPS = 8;
    private static final PoseNumber NUMBER = new PoseNumber(2, STEPS);

    static TalosPoses of(DefinedEnemyMob mob) {
        return new TalosPoses(!mob.hasEffect(EffectKind.SHIELD), Math.min(STEPS - 1, (int) ((1f - mob.getHealthFraction()) * STEPS)));
    }

    static TalosPoses numbered(int number) {
        return new TalosPoses(NUMBER.digit(number, 0) == 1, NUMBER.digit(number, 1));
    }

    int number() {
        return NUMBER.of(this.bare ? 1 : 0, this.drained);
    }

    /** How much of the vein is still full, 1 to a last trace. */
    double vein() {
        return 1.0 - (double) this.drained / STEPS;
    }
}
