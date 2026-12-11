package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobSeal;

/**
 * Which of her bodies the Warden wears: walking as she came, sealed in whole amber, bare in a broken shell, reborn out of
 * the first seal or in her frenzy out of the last; and, while she walks, how many wax plates her escort lays on her back.
 * Both her frame builder and her being read it, one by the number the other is handed.
 */
record WardenPoses(Form form, int plates) {

    /** None, some, many: the steps her plates come in. */
    static final int PLATES = 3;
    /** How far round her an ally lays a plate on her, in cells. */
    private static final float NEAR_CELLS = 1.5f;
    /** How many allies near her lay her second plate. */
    private static final int MANY = 4;
    private static final int FRENZY_PHASE = 4;
    private static final PoseNumber NUMBER = new PoseNumber(Form.values().length, PLATES);

    /** What she is in. */
    enum Form {
        GUARD,
        SEALED,
        BARE,
        REBORN,
        FRENZY
    }

    static WardenPoses of(DefinedEnemyMob mob) {
        int phase = mob.appearance().phase().shown();
        Form form = mob.appearance().mechanic(MobSeal.class).filter(MobSeal::isSealed)
                .map(seal -> seal.shellLeft() > 0f ? Form.SEALED : Form.BARE)
                .orElse(phase >= FRENZY_PHASE ? Form.FRENZY : phase >= 2 ? Form.REBORN : Form.GUARD);
        return new WardenPoses(form, form == Form.GUARD || form == Form.REBORN ? plates(mob) : 0);
    }

    private static int plates(DefinedEnemyMob mob) {
        double reach = NEAR_CELLS * mob.cellSize();
        long near = mob.appearance().allOnBoard().stream()
                .filter(other -> other != mob && Math.hypot(other.getX() - mob.getX(), other.getY() - mob.getY()) <= reach)
                .limit(MANY).count();
        return near == 0 ? 0 : near < MANY ? 1 : 2;
    }

    static WardenPoses numbered(int number) {
        return new WardenPoses(Form.values()[NUMBER.digit(number, 0)], NUMBER.digit(number, 1));
    }

    int number() {
        return NUMBER.of(this.form.ordinal(), this.plates);
    }
}
