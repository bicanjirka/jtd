package td.enemy;

import td.damage.AttackOrigin;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.zone.Zone;
import td.zone.ZoneOwner;

/** Builds the zone an ability leaves, where its caster stands; nobody is credited with what it does. */
final class AbilityZoneFactory {

    /** How long the shield a ward mine gives lasts. */
    private static final int WARD_SHIELD_TICKS = 100;

    private AbilityZoneFactory() {
    }

    /** The zone {@code action} leaves at {@code x, y} on a board of cells {@code scale} pixels big. */
    static Zone build(LeaveZoneAction action, double x, double y, float scale) {
        float radius = action.radiusCells() * scale;
        int units = DamageUnits.ofPoints(action.power());
        return switch (action.kind()) {
            case HEALING_GROUND -> Zone.healing(x, y, radius, action.lifetimeTicks(), units, ZoneOwner.nobody());
            case HASTE_GROUND -> Zone.haste(x, y, radius, action.lifetimeTicks(), ZoneOwner.nobody());
            case WARD_MINE -> {
                AttackOrigin mine = AttackOrigin.fresh();
                yield Zone.wardMine(x, y, radius, action.lifetimeTicks(), ZoneOwner.nobody(),
                        (_, by) -> by.applyEffect(Effect.shield(units, WARD_SHIELD_TICKS, DamageSink.none()).from(mine)));
            }
            case BLINDING_FIELD -> Zone.blinding(x, y, radius, action.lifetimeTicks(), action.onTowers(),
                    ZoneOwner.nobody());
            case HARDENING_GROUND -> Zone.hardening(x, y, radius, action.lifetimeTicks(), units, ZoneOwner.nobody());
            case RAIN -> Zone.rain(x, y, radius, action.lifetimeTicks(), units, ZoneOwner.nobody());
            case PARCEL -> {
                int sprintTicks = Math.round(action.power());
                yield Zone.parcel(x, y, radius, action.lifetimeTicks(), ZoneOwner.nobody(),
                        (_, by) -> by.applyEffect(Effect.sprinting(sprintTicks, DamageSink.none())));
            }
            case JAMMING_FIELD -> Zone.jamming(x, y, radius, action.lifetimeTicks(), action.onTowers(),
                    ZoneOwner.nobody());
        };
    }
}
