package td.enemy;

import td.effect.EffectTemplate;

/** What a fired ability does through one caster on one tick, one method per kind of action. */
public interface AbilityActions extends TowerActions {

    void applyEffect(EffectTemplate template, EffectTarget target);

    /** Spawns what {@code spawn} names, optionally consuming this mob. */
    void spawnEnemies(SpawnEnemiesAction spawn);

    /** Leaves the zone {@code zone} describes where this mob stands. */
    void leaveZone(LeaveZoneAction zone);

    /** Shoves the allies near this mob along their paths, as {@code shove} describes. */
    void shoveAllies(ShoveAlliesAction shove);

    /** Turns health back, or lifts what ails them, on this mob or the allies near it, as {@code restoring} describes. */
    void restore(RestoringAction restoring);
}
