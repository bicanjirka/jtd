package td.level;

import td.effect.EffectKind;
import td.effect.SprintTemplate;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyDefinition;
import td.enemy.HealthThresholdTrigger;
import td.enemy.HurtSpeedTrait;
import td.enemy.IdentifiedAbility;
import td.enemy.ImmunityTrait;
import td.enemy.KinFallenTrigger;
import td.enemy.LeaveZoneAction;
import td.enemy.MomentTrigger;
import td.enemy.RankedEnemy;
import td.enemy.SelfTarget;
import td.enemy.SpawnEnemiesAction;
import td.stat.DisruptionAura;

import java.util.List;

/**
 * The storm's twins, a boss in two bodies on two lanes that ask for opposite damage: the Thunder, slow and plated
 * against physical hits, and the Lightning, quick and insulated against magic. Whichever falls first, the other calls
 * it back, reborn and stronger, unless it falls too before the count runs out: the fight is won by bringing both down
 * close together. A reborn twin has no bond, so the chain ends there. Every body is unique.
 */
final class StormTwinsEnemy {

    /** How long a twin may lie fallen before the other calls it back. */
    private static final int BOND_TICKS = 120;

    private StormTwinsEnemy() {
    }

    /** The reborn first, so each bond names a registered id. */
    static List<RankedEnemy> pair() {
        // A reborn twin scores nothing, as it paid nothing, so the bond is no farm.
        return List.of(RankedEnemy.unique(thunderReborn(), 0), RankedEnemy.unique(lightningReborn(), 0),
                RankedEnemy.unique(thunder(), 120), RankedEnemy.unique(lightning(), 120));
    }

    private static EnemyDefinition thunder() {
        return EnemyDefinition.of("thunder", "The Thunder", 4200, 40, 0.6f, BodyArchetype.THUNDER)
                .withDescription("The slow half of the storm. It shakes the towers near it, and it never comes alone.")
                .withStats(70f, 25f, 12f, 0f, 0f, 100f, 60f, 0f)
                .withDisruption(new DisruptionAura(3.75f, 0.3f, 0.6f))
                .withTraits(List.of(new ImmunityTrait(EffectKind.DAZED)))
                .withIdentifiedAbilities(List.of(
                        bond("lightning", "lightningReborn"),
                        IdentifiedAbility.anonymous(new Ability(AbilityTerm.THUNDERCLAP, new HealthThresholdTrigger(0.5f),
                                LeaveZoneAction.blindingField(2.5f, 0.35f)).withCast(CastTime.walking(20)))));
    }

    private static EnemyDefinition lightning() {
        return EnemyDefinition.of("lightning", "The Lightning", 2400, 40, 1.6f, BodyArchetype.LIGHTNING)
                .withDescription("The quick half of the storm. Strike it where it will be, not where it is.")
                .withStats(0f, 60f, 0f, 5f, 50f, 100f, 0f, 0f)
                .withTraits(List.of(
                        new HurtSpeedTrait(1.4f),
                        new ImmunityTrait(EffectKind.DAZED)))
                .withIdentifiedAbilities(List.of(
                        bond("thunder", "thunderReborn"),
                        IdentifiedAbility.anonymous(new Ability(AbilityTerm.SIDESTEP, MomentTrigger.dodges(),
                                new ApplyEffectAction(new SprintTemplate(20), new SelfTarget())).withCooldown(20))));
    }

    private static EnemyDefinition thunderReborn() {
        return EnemyDefinition.of("thunderReborn", "The Thunder Reborn", 2600, 0, 0.7f, BodyArchetype.THUNDER)
                .withDescription("Called back by the Lightning, louder than before.")
                .withStats(90f, 35f, 16f, 0f, 0f, 100f, 60f, 0f)
                .withDisruption(new DisruptionAura(4.375f, 0.45f, 0.8f))
                .withTraits(List.of(new ImmunityTrait(EffectKind.DAZED)));
    }

    private static EnemyDefinition lightningReborn() {
        return EnemyDefinition.of("lightningReborn", "The Lightning Reborn", 1500, 0, 2.0f, BodyArchetype.LIGHTNING)
                .withDescription("Called back by the Thunder, quicker than before.")
                .withStats(0f, 80f, 0f, 7f, 65f, 100f, 0f, 0f)
                .withTraits(List.of(
                        new HurtSpeedTrait(1.5f),
                        new ImmunityTrait(EffectKind.DAZED)));
    }

    /** Calls {@code rebornId} back where this twin stands, worth no bounty, once its kin has been down long enough. */
    private static IdentifiedAbility bond(String kinId, String rebornId) {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.BOND, new KinFallenTrigger(kinId, BOND_TICKS),
                new SpawnEnemiesAction(rebornId, new AbilitySpawnShape(1, 1f, 1f, 0f, 0.0), false)).withCast(CastTime.focused(40)));
    }
}
