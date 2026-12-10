package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;

/**
 * Which of its bodies the Vigil wears: how far its fight has got and hits have worn it, or that it kneels. Both its
 * frame builder and its being read it, one by the number the other is handed.
 */
record VigilPoses(BossPoses worn, boolean kneels) {

    /** How high over its ground the hand that carries its flame is, in body radii. */
    static final double HAND_UP = 3.1;
    /** The phase it throws its armor off in. */
    static final int MARTYR = 2;
    private static final int KNEELING = (MARTYR + 1) * BossPoses.WEARS;

    static VigilPoses of(DefinedEnemyMob mob) {
        return new VigilPoses(BossPoses.of(mob), mob.hasEffect(EffectKind.KNEELING));
    }

    static VigilPoses numbered(int number) {
        return number == KNEELING ? new VigilPoses(new BossPoses(MARTYR, BossPoses.WEARS - 1), true)
                : new VigilPoses(BossPoses.numbered(number), false);
    }

    int number() {
        return this.kneels ? KNEELING : this.worn.number();
    }

    boolean isMartyr() {
        return this.worn.phase() >= MARTYR;
    }
}
