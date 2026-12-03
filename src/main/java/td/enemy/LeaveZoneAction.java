package td.enemy;

import td.zone.Zone;

/**
 * Leaves a zone where the caster stands. {@code power} is what the kind needs: the points a healing ground heals each
 * tick, the points a ward mine's shield holds, the chance a blinding field makes a tower miss; a haste ground has none.
 *
 * @param radiusCells   how far the zone reaches
 * @param lifetimeTicks how long it lasts, or {@link Zone#UNTIL_WAVE_END}
 */
public record LeaveZoneAction(LeftZoneKind kind, float radiusCells, int lifetimeTicks, float power)
        implements AbilityAction {

    public static LeaveZoneAction healingGround(float radiusCells, int lifetimeTicks, float pointsPerTick) {
        return new LeaveZoneAction(LeftZoneKind.HEALING_GROUND, radiusCells, lifetimeTicks, pointsPerTick);
    }

    public static LeaveZoneAction hasteGround(float radiusCells, int lifetimeTicks) {
        return new LeaveZoneAction(LeftZoneKind.HASTE_GROUND, radiusCells, lifetimeTicks, 0f);
    }

    public static LeaveZoneAction wardMine(float radiusCells, int lifetimeTicks, float shieldPoints) {
        return new LeaveZoneAction(LeftZoneKind.WARD_MINE, radiusCells, lifetimeTicks, shieldPoints);
    }

    /** Lasts until the wave is over. */
    public static LeaveZoneAction blindingField(float radiusCells, float missChance) {
        return blindingField(radiusCells, Zone.UNTIL_WAVE_END, missChance);
    }

    public static LeaveZoneAction blindingField(float radiusCells, int lifetimeTicks, float missChance) {
        return new LeaveZoneAction(LeftZoneKind.BLINDING_FIELD, radiusCells, lifetimeTicks, missChance);
    }

    @Override
    public boolean appliesEffects() {
        return this.kind.gives().isPresent();
    }
}
