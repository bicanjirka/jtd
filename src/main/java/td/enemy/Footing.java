package td.enemy;

import td.zone.ZoneKind;

/** Whether an enemy walks on the ground or is over it: flying, Airborne, or lifted on a carry. */
public final class Footing {

    private Footing() {
    }

    /** Whether {@code enemy} touches what lies on the ground it walks: none reaches one over it, while one only marked for a carry still walks. */
    public static boolean onTheGround(EnemyMob enemy) {
        // Tar is ground for whoever stands on any: nothing is immune to standing in it.
        return enemy.standsOn(ZoneKind.TAR);
    }
}
