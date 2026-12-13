package td.level;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.EffectKind;
import td.enemy.BodyArchetype;
import td.enemy.ChargeSpeedTrait;
import td.enemy.EnemyDefinition;
import td.enemy.HurtSpeedTrait;
import td.enemy.ImmunityTrait;
import td.enemy.Phases;
import td.enemy.RankedEnemy;
import td.enemy.ShieldedImmunityTrait;
import td.enemy.TraitTerm;
import td.enemy.UnspurredImmunityTrait;
import td.enemy.WallChargeRule;
import td.stat.DisruptionAura;

import java.util.List;
import java.util.Set;

/**
 * The Minotaur: bellowing so the towers near it falter and faster the more it bleeds. It charges each cracked wall it
 * comes to behind a fresh hide, faster the longer it runs; only a Daze once the hide is broken stops it.
 */
final class MinotaurEnemy {

    private MinotaurEnemy() {
    }

    static RankedEnemy minotaur() {
        return RankedEnemy.unique(
                EnemyDefinition.of("minotaur", "The Minotaur", 12000, 0, 0.5f, BodyArchetype.MINOTAUR)
                        .withDescription("Break its hide as it charges a cracked wall, then Daze it, or it breaks through.")
                        .withStats(90f, 60f, 8f, 0f, 0f, 100f, 60f, 50f)
                        .withDisruption(new DisruptionAura(3.4375f, 0.65f, 1.5f))
                        .withTraits(List.of(new HurtSpeedTrait(2.05f), new ImmunityTrait(EffectKind.FREEZE),
                                new ChargeSpeedTrait(1f, 4f), new UnspurredImmunityTrait(EffectKind.DAZED),
                                new ShieldedImmunityTrait(TraitTerm.OXHIDE, Set.of(EffectKind.DAZED))))
                        .withMechanics(List.of(new WallChargeRule(List.of(0.04f, 0.06f, 0.08f), 60, 40)))
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAtHealth(0.666f, BoardMood.dark(Darkness.DIM))
                                .thenAtHealth(0.333f, BoardMood.dark(Darkness.BLACK))
                                .pausingAtEnd())
                        .withMoodLeft(BoardMood.calm().withGroundOpened()),
                240);
    }
}
