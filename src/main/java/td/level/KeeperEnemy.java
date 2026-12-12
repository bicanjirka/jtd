package td.level;

import td.board.BoardMood;
import td.board.Darkness;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyDefinition;
import td.enemy.FellCalledAction;
import td.enemy.HealthThresholdTrigger;
import td.enemy.LaneForwardRule;
import td.enemy.LaneTurnRule;
import td.enemy.MechanicAction;
import td.enemy.OnDeathTrigger;
import td.enemy.PackCallRule;
import td.enemy.PeriodicTrigger;
import td.enemy.PhaseBeganTrigger;
import td.enemy.PhaseSpan;
import td.enemy.Phases;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.SpawnEnemiesAction;
import td.enemy.SquadAction;
import td.enemy.TurnBackTimeAction;
import td.stat.DisruptionAura;

import java.util.List;

/**
 * The Keeper of Hours: a boss that undoes what was done. Every so often it turns time back for the whole board, itself
 * too: health (its own, but not its steps), steps, and those killed since, who stand again unpaid. It calls Timekeepers that turn its health back
 * further, until the glass turns: as its last third begins every lane turns over and the board turns about, but it walks
 * on alone, calling packs of the hour's own enemies back in out of what were the exits, one lane after another, and the
 * lanes run forward again as it falls. What stops a cast stops it (a freeze, a daze, a silence), and
 * what keeps heals out keeps the health out; or it has to fall faster than it turns back. Everything it called falls
 * with it. Unique.
 */
final class KeeperEnemy {

    private KeeperEnemy() {
    }

    /** Registered after the Sandling, the Timekeeper, the Glass Sentinel and the Sand Reaver, which it calls. */
    static RankedEnemy keeper() {
        LaneTurnRule glass = new LaneTurnRule(3f);
        LaneForwardRule righted = new LaneForwardRule();
        // Strongest first.
        PackCallRule packs = new PackCallRule(List.of(
                List.of(SquadAction.ofTheirKind("glassSentinel", Rank.ELITE, 2)),
                List.of(SquadAction.ofTheirKind("sandReaver", Rank.VETERAN, 2)),
                List.of(SquadAction.ofTheirKind("timekeeper", Rank.VETERAN, 1), SquadAction.ofTheirKind("sandling", Rank.VETERAN, 6))));
        return RankedEnemy.unique(EnemyDefinition.of("keeperOfHours", "The Keeper of Hours", 6000, 50, 0.45f, BodyArchetype.KEEPER)
                .withDescription("Break its Turn Back Time with a freeze, a daze or a silence, or the whole board goes back three seconds.")
                .withStats(50f, 50f, 12f, 12f, 0f, 0f, 40f, 40f)
                .withDisruption(new DisruptionAura(3.4375f, 0.25f, 0.4f))
                .withAbilities(List.of(
                        new Ability(AbilityTerm.TURN_BACK_TIME, new PeriodicTrigger(200), new TurnBackTimeAction(60))
                                .withCast(CastTime.focused(30)),
                        new Ability(AbilityTerm.REINFORCE, new PeriodicTrigger(100),
                                new SpawnEnemiesAction("timekeeper", AbilitySpawnShape.normal().unpaid(), false).atRank(Rank.VETERAN)).withCast(CastTime.focused(20))
                                // Called after the glass turned, one would take its course and walk with it.
                                .inPhases(PhaseSpan.between(0, 1)),
                        new Ability(AbilityTerm.SWARM, new HealthThresholdTrigger(0.5f),
                                new SpawnEnemiesAction("sandling", AbilitySpawnShape.brood(6, 1f, 0f), false)
                                        .atRank(Rank.SOLDIER)).withCast(CastTime.focused(30))
                                // As the Reinforce: none called after the glass turned.
                                .inPhases(PhaseSpan.between(0, 1)),
                        new Ability(AbilityTerm.TURN_THE_GLASS, new PhaseBeganTrigger(2), new MechanicAction(glass)),
                        new Ability(AbilityTerm.TURN_THE_GLASS, new OnDeathTrigger(), new MechanicAction(righted)),
                        new Ability(AbilityTerm.REINFORCE, new PeriodicTrigger(200), new MechanicAction(packs))
                                .inPhases(PhaseSpan.between(2, 2)),
                        new Ability(AbilityTerm.ALL_TO_SAND, new OnDeathTrigger(), new FellCalledAction())))
                .withMechanics(List.of(glass, righted, packs))
                .withPhases(Phases.startingIn(BoardMood.calm())
                        .thenAtHealth(0.5f, BoardMood.dark(Darkness.DARK)).withoutPause()
                        .thenAtHealth(1f / 3, BoardMood.dark(Darkness.BLACK))
                        .pausingAtEnd()), 150);
    }
}
