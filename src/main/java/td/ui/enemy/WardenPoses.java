package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobSeal;

import java.util.Optional;

/**
 * Which of her bodies the Warden wears: walking as she came, sealed in whole amber, bare in a broken shell, reborn out of
 * the first seal or in her frenzy out of the last; and, while she walks, how many wax plates her escort lays on her back.
 * Both her frame builder and her being read it, one by the number the other is handed.
 */
record WardenPoses(Form form, int plates) {

    /** The most plates her back holds, and none. */
    static final int PLATES = 5;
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
        Form form = formOf(mob);
        return new WardenPoses(form, form == Form.GUARD || form == Form.REBORN ? plates(mob) : 0);
    }

    /** Sealed or bare while in a seal; out of it, in her frenzy in her last phase, else reborn once she has been sealed. */
    private static Form formOf(DefinedEnemyMob mob) {
        Optional<MobSeal> seal = mob.appearance().mechanic(MobSeal.class);
        if (seal.isPresent() && seal.get().isSealed()) {
            return seal.get().shellLeft() > 0f ? Form.SEALED : Form.BARE;
        }
        if (mob.appearance().phase().isLast()) {
            return Form.FRENZY;
        }
        return seal.isPresent() && !seal.get().eggs().isEmpty() ? Form.REBORN : Form.GUARD;
    }

    /** Her plates are the ward her pack lends her made visible: as many of those her back holds as it is full. */
    private static int plates(DefinedEnemyMob mob) {
        return (int) Math.ceil(mob.stats().packShare() * (PLATES - 1));
    }

    static WardenPoses numbered(int number) {
        return new WardenPoses(Form.values()[NUMBER.digit(number, 0)], NUMBER.digit(number, 1));
    }

    int number() {
        return NUMBER.of(this.form.ordinal(), this.plates);
    }
}
