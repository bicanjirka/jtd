package td.level;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.DazeTemplate;
import td.effect.EffectKind;
import td.effect.SealTemplate;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.AttendRule;
import td.enemy.BodyArchetype;
import td.enemy.CalledTarget;
import td.enemy.CastTime;
import td.enemy.EnemyDefinition;
import td.enemy.HivemindTrait;
import td.enemy.ImmunityTrait;
import td.enemy.MarchAction;
import td.enemy.MobMoments.Moment;
import td.enemy.OnDeathTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.PhaseSpan;
import td.enemy.PhasedTrait;
import td.enemy.Phases;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.RecklessTrait;
import td.enemy.RetinuePlaces;
import td.enemy.SealRule;
import td.enemy.SpawnEnemiesAction;
import td.enemy.Trait;
import td.enemy.TraitTerm;

import java.util.List;
import java.util.stream.Stream;

/**
 * The Warden: one boss that seals itself in amber twice, where a whole shell lets little through, it grows back and the
 * Nurses that walk behind it feed it by cords until they are killed, and runs in a frenzy out of the last seal. It calls
 * drones to its side and hardens for every enemy on the board, so its escort and its feeders are what the player picks
 * apart.
 */
final class WardenEnemy {

    private static final int FRENZY = 4;
    // Called drones come one after another, never on one pixel.
    private static final double DRONE_SPACING = 0.5;
    private static final SealRule SEAL = new SealRule(new SealTemplate(200), List.of(1, 3), new SealRule.Shell(0.06f, 0.25f, 0.06f),
            new SealRule.Feeding(new SealRule.Kin("wardenNurse", "Brood Nurse", 10f), 3.0f, 4, 0.04f));

    private WardenEnemy() {
    }

    static RankedEnemy warden() {
        return RankedEnemy.unique(EnemyDefinition.of("warden", "The Warden", 26850, 300, 0.64f, BodyArchetype.WARDEN)
                .withDescription("Thin her Nurses before she seals. In a seal, cut the cords and break the shell.")
                .withStats(100f, 100f, 8f, 0f, -30f, 0f, 40f, 0f)
                .withTraits(Stream.concat(Stream.of(HivemindTrait.onTheBoard(5f, 10), new ImmunityTrait(EffectKind.DAZED),
                                new PhasedTrait(PhaseSpan.from(FRENZY), new RecklessTrait(TraitTerm.FRENZY, 75f, 75f, 2f))),
                        Stream.of(EffectKind.CHILL, EffectKind.FREEZE, EffectKind.TARRED, EffectKind.DRAGGED, EffectKind.ANCHORED)
                                .map(kind -> (Trait) new PhasedTrait(PhaseSpan.from(FRENZY), new ImmunityTrait(kind)))).toList())
                .withMechanics(List.of(SEAL, new AttendRule("wardenNurse", new RetinuePlaces.File(1.0f, 0.45f))))
                .withAbilities(List.of(
                        droneCall(2, PhaseSpan.between(0, 0)),
                        droneCall(4, PhaseSpan.between(2, 2)),
                        new Ability(AbilityTerm.RETINUE, new PeriodicTrigger(100), MarchAction.of("wardenNurse", List.of(Rank.ELITE), 1, 4).refilling())
                                .inPhases(PhaseSpan.between(0, FRENZY - 1)),
                        new Ability(AbilityTerm.BEREFT, new OnDeathTrigger(), new ApplyEffectAction(new DazeTemplate(180), new CalledTarget()))))
                .withPhases(Phases.startingIn(BoardMood.dark(Darkness.DARK))
                        .thenAtHealth(0.5f, BoardMood.dark(Darkness.BLACK))
                        .thenAtMoment(Moment.HATCHED, BoardMood.dark(Darkness.DIM))
                        .thenAtHealth(0.19f, BoardMood.dark(Darkness.BLACK))
                        .thenAtMoment(Moment.HATCHED, BoardMood.dark(Darkness.DIM))
                        .pausingAtEnd()), 300);
    }

    /** {@code drones} Elite drones called to her side every few seconds while she walks between her seals. */
    private static Ability droneCall(int drones, PhaseSpan between) {
        return new Ability(AbilityTerm.REINFORCE, new PeriodicTrigger(100),
                new SpawnEnemiesAction("drone", new AbilitySpawnShape(drones, DRONE_SPACING).unpaid(), false).atRank(Rank.ELITE))
                .withCast(CastTime.focused(20)).inPhases(between);
    }
}
