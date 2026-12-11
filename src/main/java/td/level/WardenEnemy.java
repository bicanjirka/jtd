package td.level;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.EffectKind;
import td.effect.SealTemplate;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyDefinition;
import td.enemy.FrenzyTrait;
import td.enemy.HivemindTrait;
import td.enemy.ImmunityTrait;
import td.enemy.MechanicAction;
import td.enemy.MobMoments.Moment;
import td.enemy.PeriodicTrigger;
import td.enemy.PhaseBeganTrigger;
import td.enemy.PhaseSpan;
import td.enemy.PhasedTrait;
import td.enemy.Phases;
import td.enemy.Rank;
import td.enemy.RankedEnemy;
import td.enemy.SealRule;
import td.enemy.SpawnEnemiesAction;
import td.enemy.Trait;

import java.util.List;
import java.util.stream.Stream;

/**
 * The Warden: one boss that seals itself in amber twice, where it grows back and the brood that reaches it feeds it, and
 * runs in a frenzy out of the last seal. It calls drones to its side and hardens for every ally near it, so its escort
 * and its feeders are what the player picks apart.
 */
final class WardenEnemy {

    private static final int FRENZY = 4;
    private static final SealRule SEAL = new SealRule(new SealTemplate(200), 0.06f, 0.06f,
            new SealRule.Feeding(new SealRule.Kin("broodNurse", "Brood Nurse"), 2.2f, 3, 0.04f));

    private WardenEnemy() {
    }

    static RankedEnemy warden() {
        return RankedEnemy.unique(EnemyDefinition.of("warden", "The Warden", 26850, 300, 0.64f, BodyArchetype.WARDEN)
                .withDescription("Guardian of the hive. Twice it seals itself in amber and the brood feeds it; the third"
                        + " time it runs.")
                .withStats(100f, 100f, 8f, 0f, -30f, 0f, 40f, 0f)
                .withTraits(Stream.concat(Stream.of(new HivemindTrait(5f, 10), new ImmunityTrait(EffectKind.DAZED),
                                new PhasedTrait(PhaseSpan.from(FRENZY), new FrenzyTrait(2f, 75f))),
                        Stream.of(EffectKind.CHILL, EffectKind.FREEZE, EffectKind.TARRED, EffectKind.DRAGGED, EffectKind.ANCHORED)
                                .map(kind -> (Trait) new PhasedTrait(PhaseSpan.from(FRENZY), new ImmunityTrait(kind)))).toList())
                .withMechanics(List.of(SEAL))
                .withAbilities(List.of(
                        new Ability(AbilityTerm.REINFORCE, new PeriodicTrigger(100),
                                new SpawnEnemiesAction("drone", new AbilitySpawnShape(2, 0.0).unpaid(), false).atRank(Rank.ELITE))
                                .withCast(CastTime.focused(30)).inPhases(PhaseSpan.between(0, FRENZY - 1)),
                        new Ability(AbilityTerm.AMBER_SEAL, new PhaseBeganTrigger(1), new MechanicAction(SEAL)),
                        new Ability(AbilityTerm.AMBER_SEAL, new PhaseBeganTrigger(3), new MechanicAction(SEAL))))
                .withPhases(Phases.startingIn(BoardMood.dark(Darkness.DARK))
                        .thenAtHealth(0.5f, BoardMood.dark(Darkness.BLACK))
                        .thenAtMoment(Moment.HATCHED, BoardMood.dark(Darkness.DIM))
                        .thenAtHealth(0.19f, BoardMood.dark(Darkness.BLACK))
                        .thenAtMoment(Moment.HATCHED, BoardMood.dark(Darkness.DIM))
                        .pausingAtEnd()), 900);
    }
}
