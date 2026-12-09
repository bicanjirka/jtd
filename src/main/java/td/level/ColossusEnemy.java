package td.level;

import td.effect.EffectKind;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyDefinition;
import td.enemy.HealthThresholdTrigger;
import td.enemy.HurtSpeedTrait;
import td.enemy.ImmunityTrait;
import td.enemy.LeaveZoneAction;
import td.enemy.OnDeathTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.Rank;
import td.enemy.RankGrowth;
import td.enemy.RankedEnemy;
import td.enemy.SpawnEnemiesAction;

import java.util.List;

/**
 * The Iron Colossus: a boss in two bodies that ask for opposite damage. Its iron shell blunts physical hits, and
 * once badly hurt it melts down into a Molten Core that shrugs off magic, runs faster the more it is hurt, heals
 * the escorts behind it and bursts into embers when it dies. Both bodies are unique; the embers are not.
 */
final class ColossusEnemy {

    private ColossusEnemy() {
    }

    /** What the core bursts into: fast, fireproof and fragile, each one a life if it gets through. */
    private static RankedEnemy ember() {
        return RankedEnemy
                .startingAt(EnemyDefinition.of("ember", "Ember", 5, 1, 1.7f, BodyArchetype.EMBER)
                                .withDescription("A burning shard of a Molten Core, quick and fireproof.")
                                .withAgility(20f)
                                .withTraits(List.of(new ImmunityTrait(EffectKind.BURN))),
                        RankGrowth.stepped(9, 31, 78, 240).paying(1, 1, 1, 1))
                .build();
    }

    /** What each body spawns comes before it, so every spawn names a registered id. */
    static List<RankedEnemy> chain() {
        return List.of(ember(), RankedEnemy.unique(moltenCore(), 120), RankedEnemy.unique(colossus(), 120));
    }

    private static EnemyDefinition colossus() {
        return EnemyDefinition.of("ironColossus", "The Iron Colossus", 5000, 40, 0.45f, BodyArchetype.COLOSSUS)
                .withDescription("A walking foundry in an iron shell. Break the shell and what is inside comes out running.")
                .withStats(60f, 30f, 15f, 0f, 0f, 100f, 100f, 0f)
                .withTraits(List.of(
                        new ImmunityTrait(EffectKind.DAZED)))
                .withAbilities(List.of(
                        new Ability(AbilityTerm.WARD_MINE, new PeriodicTrigger(60),
                                LeaveZoneAction.wardMine(0.6f, 240, 300f)),
                        new Ability(AbilityTerm.REINFORCE, new PeriodicTrigger(300),
                                new SpawnEnemiesAction("knight", new AbilitySpawnShape(2, 0.0).unpaid(), false).atRank(Rank.VETERAN)).withCast(CastTime.focused(30)),
                        new Ability(AbilityTerm.REFORGE, new HealthThresholdTrigger(0.5f),
                                new SpawnEnemiesAction("moltenCore", 1, true)).withCast(CastTime.focused(30))));
    }

    private static EnemyDefinition moltenCore() {
        return EnemyDefinition.of("moltenCore", "The Molten Core", 3800, 40, 0.6f, BodyArchetype.MOLTEN_CORE)
                .withDescription("The Colossus's burning heart, loose at last.")
                .withStats(0f, 100f, 0f, 4f, 0f, 0f, 60f, 0f)
                .withTraits(List.of(
                        new HurtSpeedTrait(1.5f),
                        new ImmunityTrait(EffectKind.BURN),
                        new ImmunityTrait(EffectKind.FREEZE),
                        new ImmunityTrait(EffectKind.DAZED)))
                .withAbilities(List.of(
                        new Ability(AbilityTerm.HEALING_POOL, new PeriodicTrigger(30),
                                LeaveZoneAction.healingGround(1f, 120, 2f)),
                        new Ability(AbilityTerm.BROOD, new OnDeathTrigger(),
                                new SpawnEnemiesAction("ember", AbilitySpawnShape.brood(4, 1f, 1f), false))));
    }
}
