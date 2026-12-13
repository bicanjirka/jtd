package td.level;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.EffectKind;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyDefinition;
import td.enemy.FellCalledAction;
import td.enemy.HordeRule;
import td.enemy.ImmunityTrait;
import td.enemy.LaneTurnRule;
import td.enemy.MechanicAction;
import td.enemy.MomentCameTrigger;
import td.enemy.OnDeathTrigger;
import td.enemy.PackCallRule;
import td.enemy.PeriodicTrigger;
import td.enemy.PhaseBeganTrigger;
import td.enemy.PhaseSpan;
import td.enemy.PhaseTurn;
import td.enemy.PhasedTrait;
import td.enemy.Phases;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.SpawnEnemiesAction;
import td.enemy.SquadAction;
import td.enemy.StandRule;
import td.enemy.StasisTrait;
import td.enemy.TurnBackTimeAction;
import td.path.Point;
import td.stat.DisruptionAura;

import java.util.List;

/**
 * The Keeper of Hours: a boss that undoes what was done. Every so often it turns time back for the whole board while the
 * game stands still: every other enemy to where it stood and the health it had, those killed since standing again
 * unpaid, and itself to its health alone, never its steps. While it walks it calls Timekeepers. At half its health it
 * winds itself forward to the next place where its lane meets another and stands there at once in a stasis, free of what
 * held it, taking far less damage, beyond freezes and dazes, its health held short of its last third until it has
 * stood: there it turns the whole board back far, and a horde pours out of the crossing onto both its lanes, wave on
 * bigger wave, until the towers bring it to its last third, while a Timekeeper beside it turns its health back too; of
 * its own it turns no time back while it stands. Then it turns the board back far once more, the wave then due pours
 * out once more and the glass turns: every lane turns over until the next round, and it walks on alone, turning time
 * back further, calling packs of the hour's own enemies in out of what were the exits. A freeze or a daze stops its
 * regular turns of time, never a silence, and daylight keeps those to itself; nothing stops the far ones, nor the
 * horde. Nothing else is cast or born on a tick it turns time; first in its round, it ticks before every other body.
 * No heal takes it past the mark of a phase it has reached. Everything it called falls with it. Unique.
 */
final class KeeperEnemy {

    /** Where its lane meets the others, in the order it comes to them: where it may stand. */
    static final List<Point> STANDS = List.of(new Point(7, 5), new Point(2, 5), new Point(2, 9), new Point(7, 9));

    private KeeperEnemy() {
    }

    /** Registered after the Sandling, the Timekeeper, the Glass Sentinel and the Sand Reaver, which it calls. */
    static RankedEnemy keeper() {
        StandRule stand = new StandRule(1, STANDS, 1f / 3);
        HordeRule horde = new HordeRule(List.of(
                List.of(SquadAction.ofTheirKind("sandling", Rank.SOLDIER, 6)),
                List.of(SquadAction.ofTheirKind("sandling", Rank.SOLDIER, 8)),
                List.of(SquadAction.ofTheirKind("sandling", Rank.SOLDIER, 10), SquadAction.ofTheirKind("timekeeper", Rank.VETERAN, 1)),
                List.of(SquadAction.ofTheirKind("sandling", Rank.VETERAN, 12)),
                List.of(SquadAction.ofTheirKind("sandling", Rank.VETERAN, 12), SquadAction.ofTheirKind("timekeeper", Rank.VETERAN, 1),
                        SquadAction.ofTheirKind("sandReaver", Rank.VETERAN, 1))), 160);
        LaneTurnRule glass = new LaneTurnRule(3f);
        // Strongest first.
        PackCallRule packs = new PackCallRule(List.of(
                List.of(SquadAction.ofTheirKind("glassSentinel", Rank.ELITE, 2)),
                List.of(SquadAction.ofTheirKind("sandReaver", Rank.VETERAN, 2)),
                List.of(SquadAction.ofTheirKind("timekeeper", Rank.VETERAN, 1), SquadAction.ofTheirKind("sandling", Rank.VETERAN, 6))));
        return RankedEnemy.unique(EnemyDefinition.of("keeperOfHours", "The Keeper of Hours", 6000, 50, 0.32f, BodyArchetype.KEEPER)
                .withDescription("Freeze or daze it to break its Rewinds while it walks. When it stands, kill what pours out of it, and the Timekeepers beside it.")
                .withStats(50f, 50f, 12f, 12f, 0f, 0f, 40f, 40f)
                .withDisruption(new DisruptionAura(3.4375f, 0.25f, 0.4f))
                .withTraits(List.of(
                        new ImmunityTrait(EffectKind.SILENCED),
                        new PhasedTrait(PhaseSpan.between(1, 1), new StasisTrait(0.5f, 50f)),
                        new PhasedTrait(PhaseSpan.between(1, 1), new ImmunityTrait(EffectKind.FREEZE)),
                        new PhasedTrait(PhaseSpan.between(1, 1), new ImmunityTrait(EffectKind.DAZED))))
                .withAbilities(List.of(
                        new Ability(AbilityTerm.TURN_BACK_TIME, new PeriodicTrigger(300),
                                TurnBackTimeAction.regular(60).stillFor(PhaseTurn.Occasion.TIME_REWOUND))
                                .withCast(CastTime.focused(30)).inPhases(PhaseSpan.between(0, 0)),
                        new Ability(AbilityTerm.TURN_BACK_TIME, new PeriodicTrigger(300),
                                TurnBackTimeAction.regular(120).stillFor(PhaseTurn.Occasion.TIME_REWOUND))
                                .withCast(CastTime.focused(30)).inPhases(PhaseSpan.between(2, 2)),
                        new Ability(AbilityTerm.REINFORCE, new PeriodicTrigger(100),
                                new SpawnEnemiesAction("timekeeper", AbilitySpawnShape.normal().unpaid(), false).atRank(Rank.VETERAN)).withCast(CastTime.focused(20))
                                // Called after the glass turned, one would take its course and walk with it.
                                .inPhases(PhaseSpan.between(0, 1)),
                        new Ability(AbilityTerm.TURN_BACK_THE_HOUR, MomentCameTrigger.stands(),
                                TurnBackTimeAction.ofTheHour(300, PhaseTurn.Occasion.TIME_TURNED)).waitingOutHolds(),
                        // Before the glass turns, so held it still turns the board back first.
                        new Ability(AbilityTerm.TURN_BACK_THE_HOUR, new PhaseBeganTrigger(2),
                                TurnBackTimeAction.ofTheHour(300, PhaseTurn.Occasion.GLASS_TURNED)).waitingOutHolds(),
                        new Ability(AbilityTerm.TURN_THE_GLASS, new PhaseBeganTrigger(2), new MechanicAction(glass)).waitingOutHolds(),
                        // Cast, not instant, so it queues behind a turn of time and never lands on the tick one does.
                        new Ability(AbilityTerm.REINFORCE, new PeriodicTrigger(200), new MechanicAction(packs))
                                .withCast(CastTime.walking(10)).inPhases(PhaseSpan.between(2, 2)),
                        new Ability(AbilityTerm.ALL_TO_SAND, new OnDeathTrigger(), new FellCalledAction())))
                .withMechanics(List.of(stand, horde, glass, packs))
                .withPhases(Phases.startingIn(BoardMood.calm())
                        .thenAtHealth(0.5f, BoardMood.dark(Darkness.DARK)).withoutPause()
                        .thenAtHealth(1f / 3, BoardMood.dark(Darkness.BLACK))
                        .pausingAtEnd()
                        .holdingItDown()), 150);
    }
}
