package td.level;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.ShieldTemplate;
import td.effect.UnyieldingTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.AdaptiveResist;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyDefinition;
import td.enemy.HealthThresholdTrigger;
import td.enemy.ImmunityTrait;
import td.enemy.Phases;
import td.enemy.RankedEnemy;
import td.enemy.RegenerationTrait;
import td.enemy.SelfTarget;
import td.enemy.TimeSinceLastHitTrigger;

import java.util.List;

/**
 * The lone walker: slow, crit-proof, hardening against whatever hurts it most, mending whenever it is left alone and
 * hardening twice more on the way down. Letting it through ends the level.
 */
final class MonolithEnemy {

    /** Where it hardens, and its fight turns. */
    private static final float FIRST_SKIN = 0.66f;
    private static final float SECOND_SKIN = 0.33f;

    /** In ticks: how long the dark it fell in holds, until the rift has drawn it in. */
    private static final int FALLS_IN_THE_DARK = 40;

    private MonolithEnemy() {
    }

    static RankedEnemy monolith() {
        return RankedEnemy.unique(
                EnemyDefinition.of("monolith", "The Monolith", 6000, 80, 0.22f, BodyArchetype.MONOLITH)
                        .withDescription("Hurt it with both kinds of damage, and never let up: left alone, it heals.")
                        .withStats(50f, 50f, 8f, 8f, 0f, 100f, 100f, 50f)
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAtHealth(FIRST_SKIN, BoardMood.dark(Darkness.DARK).withGroundOpened()).withLongPause()
                                .thenAtHealth(SECOND_SKIN, BoardMood.dark(Darkness.BLACK).withGroundOpened()).withLongPause()
                                .takenAtEnd())
                        .withMoodHeld(FALLS_IN_THE_DARK)
                        .withTraits(List.of(
                                AdaptiveResist.againstDominant(100f),
                                new RegenerationTrait(10f),
                                new ImmunityTrait(EffectKind.FREEZE),
                                new ImmunityTrait(EffectKind.CHILL),
                                new ImmunityTrait(EffectKind.DAZED)))
                        .withAbilities(List.of(
                                new Ability(AbilityTerm.RECOVER, new TimeSinceLastHitTrigger(40),
                                        new ApplyEffectAction(new HealTemplate(8f, 40), new SelfTarget())).withCast(CastTime.walking(10)),
                                new Ability(AbilityTerm.STONE_SKIN, new HealthThresholdTrigger(FIRST_SKIN),
                                        new ApplyEffectAction(ShieldTemplate.untilBroken(1200f), new SelfTarget())).withCast(CastTime.walking(10)),
                                new Ability(AbilityTerm.STONE_SKIN, new HealthThresholdTrigger(SECOND_SKIN),
                                        new ApplyEffectAction(ShieldTemplate.untilBroken(1800f), new SelfTarget())).withCast(CastTime.walking(10)),
                                new Ability(AbilityTerm.LAST_STAND, new HealthThresholdTrigger(0.08f),
                                        new ApplyEffectAction(UnyieldingTemplate.untilDeath(), new SelfTarget())).withCast(CastTime.walking(10)))),
                240);
    }
}
