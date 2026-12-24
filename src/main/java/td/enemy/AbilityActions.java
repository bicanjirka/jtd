package td.enemy;

import td.effect.EffectTemplate;

/** What a fired ability does through one caster on one tick, one method per kind of action. */
public interface AbilityActions {

    void applyEffect(EffectTemplate template, EffectTarget target);

    /** Leaves the zone {@code zone} describes where this mob stands. */
    void leaveZone(LeaveZoneAction zone);

    /** Shoves the allies near this mob along their paths, as {@code shove} describes. */
    void shoveAllies(ShoveAlliesAction shove);

    /** Turns health back, or lifts what ails them, on this mob or the allies near it, as {@code restoring} describes. */
    void restore(RestoringAction restoring);

    /** Sets {@code mechanic} of this mob's off. */
    void setOff(CastMechanic mechanic);

    /** Freezes the towers {@code freezing} describes. */
    void freezeNear(FreezeNearAction freezing);

    /** Brings onto the board what {@code birth} names. */
    void bringForth(BirthAction birth);

    /** Fells every mob this one called that still lives. */
    void fellCalled();
}
