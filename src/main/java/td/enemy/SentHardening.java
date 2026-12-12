package td.enemy;

import td.damage.DamageUnits;
import td.stat.EnemyStat;

/**
 * What each earlier sending of its caster adds to those it sends in its place: in points of plating, and in tenacity and
 * spirit, for at most {@code mostTimes} earlier sendings. The first ones sent have their kind's own.
 */
public record SentHardening(float plating, float tenacity, float spirit, int mostTimes) {

    private static final SentHardening NONE = new SentHardening(0f, 0f, 0f, 0);

    public static SentHardening none() {
        return NONE;
    }

    /** {@code kind} as it comes after {@code earlier} sendings of its caster. */
    EnemyDefinition after(EnemyDefinition kind, int earlier) {
        int times = Math.min(earlier, this.mostTimes);
        if (times == 0) {
            return kind;
        }
        return kind.withBase(EnemyStat.PLATING, kind.baseStats().value(EnemyStat.PLATING) + DamageUnits.ofPoints(this.plating * times))
                .withBase(EnemyStat.TENACITY, kind.baseStats().value(EnemyStat.TENACITY) + this.tenacity * times)
                .withBase(EnemyStat.SPIRIT, kind.baseStats().value(EnemyStat.SPIRIT) + this.spirit * times);
    }
}
