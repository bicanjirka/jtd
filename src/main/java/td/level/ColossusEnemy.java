package td.level;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.EffectKind;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.BodyArchetype;
import td.enemy.CrossingStopRule;
import td.enemy.EnemyDefinition;
import td.enemy.HurtSpeedTrait;
import td.enemy.ImmunityTrait;
import td.enemy.LeaveZoneAction;
import td.enemy.MechanicAction;
import td.enemy.OnDeathTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.Phases;
import td.enemy.Rank;
import td.enemy.RankGrowth;
import td.enemy.RankedEnemy;
import td.enemy.ShedRule;
import td.enemy.SpawnEnemiesAction;
import td.enemy.SquadAction;

import java.util.List;

/**
 * The Iron Colossus: a boss in two bodies that ask for opposite damage. Its iron shell blunts physical hits and stands
 * open at each crossing of the rush lane, where runners of its own come through a gate that plates them; what hurts it
 * then is carried into the Molten Core. Emptied, it gives way to the core at the next crossing, or where it falls. The
 * core shrugs off magic, runs faster the more it is hurt, heals the escorts behind it and bleeds embers behind it as it
 * is hurt. Both bodies are unique; the embers are not.
 */
final class ColossusEnemy {

    private static final CrossingStopRule STOPS = new CrossingStopRule(new CrossingStopRule.Stops(0, 160, List.of(
            new CrossingStopRule.StopSquad(new SquadAction("runner", Rank.SOLDIER, 5, 0.05f, 0), CrossingStopRule.From.START),
            new CrossingStopRule.StopSquad(new SquadAction("runner", Rank.VETERAN, 6, 0.05f, 0), CrossingStopRule.From.DOOR),
            new CrossingStopRule.StopSquad(new SquadAction("runner", Rank.VETERAN, 5, 0.05f, 0), CrossingStopRule.From.END))),
            1, new CrossingStopRule.Plating(1f, 0.5f), 0.25f);

    private static final ShedRule BLEEDING = new ShedRule("ember", 3, 1f, 7);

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
                .withDescription("Strike its open door at each crossing, and guard the rush lane both ways; then run down the bleeding core.")
                .withStats(60f, 30f, 15f, 0f, 0f, 100f, 100f, 0f)
                .withTraits(List.of(
                        new ImmunityTrait(EffectKind.DAZED)))
                .withMechanics(List.of(STOPS))
                .withAbilities(List.of(
                        new Ability(AbilityTerm.REFORGE, new OnDeathTrigger(), new SpawnEnemiesAction("moltenCore", 1, false))))
                .withPhases(Phases.startingIn(BoardMood.dark(Darkness.DARK)).thenAtHealth(0.5f, BoardMood.dark(Darkness.DARK)));
    }

    private static EnemyDefinition moltenCore() {
        return EnemyDefinition.of("moltenCore", "The Molten Core", 3800, 40, 0.6f, BodyArchetype.MOLTEN_CORE)
                .withDescription("The Colossus's burning heart, loose at last, bleeding embers as it is hurt.")
                .withStats(0f, 100f, 0f, 4f, 0f, 0f, 60f, 0f)
                .withTraits(List.of(
                        new HurtSpeedTrait(1.5f),
                        new ImmunityTrait(EffectKind.BURN),
                        new ImmunityTrait(EffectKind.FREEZE),
                        new ImmunityTrait(EffectKind.DAZED)))
                .withMechanics(List.of(BLEEDING))
                .withAbilities(List.of(
                        new Ability(AbilityTerm.HEALING_POOL, new PeriodicTrigger(30),
                                LeaveZoneAction.healingGround(1f, 120, 2f)),
                        new Ability(AbilityTerm.BLEED, new OnDeathTrigger(), new MechanicAction(BLEEDING))))
                .withPhases(Phases.startingIn(BoardMood.dark(Darkness.BLACK).withGroundOpened()).pausingAtEnd());
    }
}
