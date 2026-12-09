package td.enemy;

import td.stat.DisruptionPenalty;
import td.zone.Zone;

/**
 * Leaves a zone where the caster stands. {@code power} is what a kind that works on the enemies needs: the points a
 * healing, hardening or rain ground heals each tick, the points a ward mine's shield holds, the ticks a parcel's sprint
 * lasts; a haste ground has none. {@code onTowers} is what a field that works on the towers does to each inside.
 *
 * @param radiusCells   how far the zone reaches
 * @param lifetimeTicks how long it lasts, or {@link Zone#UNTIL_WAVE_END}
 */
public record LeaveZoneAction(LeftZoneKind kind, float radiusCells, int lifetimeTicks, float power,
                              DisruptionPenalty onTowers) implements AbilityAction {

    public static LeaveZoneAction healingGround(float radiusCells, int lifetimeTicks, float pointsPerTick) {
        return onEnemies(LeftZoneKind.HEALING_GROUND, radiusCells, lifetimeTicks, pointsPerTick);
    }

    /** Ground that heals {@code pointsPerTick} and hardens what stands on it against magic. */
    public static LeaveZoneAction hardeningGround(float radiusCells, int lifetimeTicks, float pointsPerTick) {
        return onEnemies(LeftZoneKind.HARDENING_GROUND, radiusCells, lifetimeTicks, pointsPerTick);
    }

    /** Rain that heals {@code pointsPerTick} and puts out the burns of what stands in it. */
    public static LeaveZoneAction rain(float radiusCells, int lifetimeTicks, float pointsPerTick) {
        return onEnemies(LeftZoneKind.RAIN, radiusCells, lifetimeTicks, pointsPerTick);
    }

    public static LeaveZoneAction hasteGround(float radiusCells, int lifetimeTicks) {
        return onEnemies(LeftZoneKind.HASTE_GROUND, radiusCells, lifetimeTicks, 0f);
    }

    public static LeaveZoneAction wardMine(float radiusCells, int lifetimeTicks, float shieldPoints) {
        return onEnemies(LeftZoneKind.WARD_MINE, radiusCells, lifetimeTicks, shieldPoints);
    }

    /** A parcel the first enemy to step on it picks up, sprinting for {@code sprintTicks}. */
    public static LeaveZoneAction parcel(float radiusCells, int lifetimeTicks, int sprintTicks) {
        return onEnemies(LeftZoneKind.PARCEL, radiusCells, lifetimeTicks, sprintTicks);
    }

    /** Lasts until the wave is over. */
    public static LeaveZoneAction blindingField(float radiusCells, float missChance) {
        return blindingField(radiusCells, Zone.UNTIL_WAVE_END, missChance);
    }

    public static LeaveZoneAction blindingField(float radiusCells, int lifetimeTicks, float missChance) {
        return new LeaveZoneAction(LeftZoneKind.BLINDING_FIELD, radiusCells, lifetimeTicks, 0f,
                DisruptionPenalty.blinding(missChance));
    }

    /** Slows the fire of the towers inside by {@code attackSpeed} and shortens their reach, until the wave is over. */
    public static LeaveZoneAction jammingField(float radiusCells, float attackSpeed, float rangeCells) {
        return new LeaveZoneAction(LeftZoneKind.JAMMING_FIELD, radiusCells, Zone.UNTIL_WAVE_END, 0f,
                new DisruptionPenalty(attackSpeed, rangeCells));
    }

    private static LeaveZoneAction onEnemies(LeftZoneKind kind, float radiusCells, int lifetimeTicks, float power) {
        return new LeaveZoneAction(kind, radiusCells, lifetimeTicks, power, DisruptionPenalty.none());
    }

    @Override
    public boolean appliesEffects() {
        return this.kind.gives().isPresent();
    }
}
