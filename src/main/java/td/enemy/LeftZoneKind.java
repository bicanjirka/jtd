package td.enemy;

import td.effect.EffectKind;
import td.zone.ZoneKind;

import java.util.Optional;

/**
 * The zones an enemy can leave behind it: the part of {@link ZoneKind} an ability may name, so a switch over what an
 * enemy left is whole, and content cannot name a tower's zone.
 */
public enum LeftZoneKind {

    HEALING_GROUND(ZoneKind.HEALING_GROUND, Optional.of(EffectKind.HEAL)),
    HASTE_GROUND(ZoneKind.HASTE_GROUND, Optional.of(EffectKind.HASTENED)),
    WARD_MINE(ZoneKind.WARD_MINE, Optional.of(EffectKind.SHIELD)),
    /** Works on the towers, so it gives the enemies nothing. */
    BLINDING_FIELD(ZoneKind.BLINDING_FIELD, Optional.empty()),
    HARDENING_GROUND(ZoneKind.HARDENING_GROUND, Optional.of(EffectKind.HEAL)),
    RAIN(ZoneKind.RAIN, Optional.of(EffectKind.HEAL)),
    PARCEL(ZoneKind.PARCEL, Optional.of(EffectKind.SPRINTING)),
    /** Works on the towers, so it gives the enemies nothing. */
    JAMMING_FIELD(ZoneKind.JAMMING_FIELD, Optional.empty());

    private final ZoneKind zone;
    private final Optional<EffectKind> gives;

    LeftZoneKind(ZoneKind zone, Optional<EffectKind> gives) {
        this.zone = zone;
        this.gives = gives;
    }

    /** The zone it lays. */
    public ZoneKind zone() {
        return this.zone;
    }

    /** The effect it puts on the enemies it reaches; empty for one that gives them none. */
    public Optional<EffectKind> gives() {
        return this.gives;
    }
}
