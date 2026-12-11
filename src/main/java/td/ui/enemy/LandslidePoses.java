package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;

/**
 * Which of its bodies a piece of the Landslide wears: its size, how far hits have worn it, and whether a shield of stone
 * holds on it. Both its frame builder and its being read it, one by the number the other is handed.
 *
 * @param size 0 for the whole, 1 for a half, 2 for a quarter, 3 for an eighth
 */
record LandslidePoses(int size, int wear, boolean hardened) {

    static final int SIZES = 4;
    private static final PoseNumber NUMBER = new PoseNumber(SIZES, BossPoses.WEARS, 2);

    static LandslidePoses of(DefinedEnemyMob mob) {
        int wear = Math.min(BossPoses.WEARS - 1, (int) ((1f - mob.getHealthFraction()) * BossPoses.WEARS));
        return new LandslidePoses(Math.min(SIZES - 1, mob.appearance().phase().shown()), mob.isDead() ? BossPoses.WEARS - 1 : wear,
                mob.appearance().effects().contains(EffectKind.SHIELD));
    }

    static LandslidePoses numbered(int number) {
        return new LandslidePoses(NUMBER.digit(number, 0), NUMBER.digit(number, 1), NUMBER.digit(number, 2) == 1);
    }

    int number() {
        return NUMBER.of(this.size, this.wear, this.hardened ? 1 : 0);
    }
}
