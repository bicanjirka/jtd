package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;

/**
 * What a rule of a boss's fight lets through of the damage dealt to it: {@code lets} of every hit, of damage over time as
 * much, since that is taken by its type before it is taken as periodic, and of true damage as much where the guard
 * {@code holdsTrue}. The one place that says what such a guard does to stats, whichever rule or trait puts it up.
 *
 * @param lets      the share that gets through, over 0 to 1
 * @param holdsTrue whether true damage is cut as well; else it goes past the guard
 */
record FightGuard(float lets, boolean holdsTrue) {

    FightGuard {
        if (lets <= 0f || lets > 1f) {
            throw new IllegalArgumentException("A guard lets some damage through, was " + lets);
        }
    }

    /** No guard: everything lands as it would. */
    static FightGuard none() {
        return new FightGuard(1f, false);
    }

    /** Lets {@code lets} of all damage through, true damage too. */
    static FightGuard againstAll(float lets) {
        return new FightGuard(lets, true);
    }

    /** Lets {@code lets} of every hit through and true damage whole. */
    static FightGuard butTrue(float lets) {
        return new FightGuard(lets, false);
    }

    StatModifiers<EnemyStat> modifiers() {
        if (this.lets == 1f) {
            return StatModifiers.none();
        }
        StatModifier share = StatModifier.times(this.lets);
        StatModifiers<EnemyStat> typed = StatModifiers.of(EnemyStat.PHYSICAL_DAMAGE_TAKEN, share)
                .and(EnemyStat.MAGIC_DAMAGE_TAKEN, share);
        return this.holdsTrue ? typed.and(EnemyStat.TRUE_DAMAGE_TAKEN, share) : typed;
    }
}
