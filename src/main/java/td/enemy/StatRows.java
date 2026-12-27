package td.enemy;

import td.stat.EnemyStat;

/** Which stats the enemy pane lists, and which of them say something. */
public final class StatRows {

    private StatRows() {
    }

    /** Every stat but stealth, whose buff icon shows it, and true damage taken, which the guard that lowers it says. */
    public static boolean listed(EnemyStat stat) {
        return stat != EnemyStat.STEALTH && stat != EnemyStat.TRUE_DAMAGE_TAKEN;
    }

    /**
     * A listed stat that says something: speed always, any other when its base or its current value is off the
     * default. The wave preview shows only these; the live pane dims the rest, so its rows never move.
     */
    public static boolean shows(EnemyStat stat, float base, float current) {
        boolean offDefault = base != stat.defaultBase() || current != stat.defaultBase();
        return switch (stat) {
            case MOVE_SPEED -> true;
            case STEALTH, TRUE_DAMAGE_TAKEN -> false;
            case ARMOR, MAGIC_RESIST, PLATING, INSULATION, PHYSICAL_DAMAGE_TAKEN, MAGIC_DAMAGE_TAKEN, RESILIENCE,
                 AGILITY, PERIODIC_DAMAGE_TAKEN, SPIRIT, REGENERATION, TENACITY, CAST_SPEED -> offDefault;
        };
    }
}
