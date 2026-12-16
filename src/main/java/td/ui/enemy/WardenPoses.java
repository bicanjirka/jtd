package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.HivemindTrait;
import td.enemy.MobSeal;

import java.util.Optional;

/**
 * Which of her bodies the Warden wears: walking as she came, sealed in whole amber, bare in a broken shell, reborn out of
 * the first seal or in her frenzy out of the last; while she walks, how many wax plates her escort lays on her back, and
 * while she lies in a whole shell, how far it has cracked. Both her frame builder and her being read it, one by the
 * number the other is handed.
 *
 * @param marks her plates while she walks, the cracks of her shell while she lies in a whole one, else none
 */
record WardenPoses(Form form, int marks) {

    /** The most plates her back holds, and none. */
    static final int PLATES = 5;
    /** The steps a whole shell cracks in, before it breaks. */
    static final int CRACKS = 5;
    private static final PoseNumber NUMBER = new PoseNumber(Form.values().length, Math.max(PLATES, CRACKS + 1));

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
        return new WardenPoses(form, switch (form) {
            case GUARD, REBORN -> plates(mob);
            case SEALED -> cracks(mob);
            case BARE, FRENZY -> 0;
        });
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
        Optional<HivemindTrait> pack = mob.definition().trait(HivemindTrait.class);
        float lent = pack.isPresent() ? pack.get().shareOf(mob.stats()) : 0f;
        return (int) Math.ceil(lent * (PLATES - 1));
    }

    /** A crack for the first damage the shell takes, and one more each step of it lost. */
    private static int cracks(DefinedEnemyMob mob) {
        Optional<MobSeal> seal = mob.appearance().mechanic(MobSeal.class);
        float left = seal.isPresent() ? seal.get().shellLeft() : 1f;
        return Math.min(CRACKS, (int) Math.ceil((1f - left) * CRACKS));
    }

    static WardenPoses numbered(int number) {
        return new WardenPoses(Form.values()[NUMBER.digit(number, 0)], NUMBER.digit(number, 1));
    }

    int number() {
        return NUMBER.of(this.form.ordinal(), this.marks);
    }
}
