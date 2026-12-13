package td.level;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.EffectKind;
import td.effect.ShieldTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyDefinition;
import td.enemy.ImmunityTrait;
import td.enemy.MechanicAction;
import td.enemy.MobMoments.Moment;
import td.enemy.NearestWallBreakRule;
import td.enemy.OnDeathTrigger;
import td.enemy.OnceTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.Phases;
import td.enemy.RankedEnemy;
import td.enemy.SelfTarget;

import java.util.List;

/**
 * The bronze guardian: a body that breaks easily under a crit, inside a shield too big to shoot through and recast
 * again and again. A tower that strips, pierces, blocks or turns shields is the way in. The board is dark until its
 * first shield breaks, and its fall brings down the wall nearest it.
 */
final class TalosEnemy {

    private TalosEnemy() {
    }

    static RankedEnemy talos() {
        NearestWallBreakRule breaksNearestWall = new NearestWallBreakRule();
        return RankedEnemy.unique(
                EnemyDefinition.of("talos", "Talos", 6000, 60, 0.35f, BodyArchetype.TALOS)
                        .withDescription("Where it falls, the nearest wall of the maze falls with it: choose where you kill it.")
                        .withStats(75f, 75f, 0f, 0f, -25f, 0f, -60f, 25f)
                        .withTraits(List.of(new ImmunityTrait(EffectKind.DAZED), new ImmunityTrait(EffectKind.FREEZE)))
                        .withAbilities(List.of(
                                new Ability(AbilityTerm.BRONZE_SHELL, new OnceTrigger(1),
                                        new ApplyEffectAction(ShieldTemplate.ofHealthUntilBroken(1f), new SelfTarget())),
                                new Ability(AbilityTerm.BRONZE_SHELL, new PeriodicTrigger(240),
                                        new ApplyEffectAction(ShieldTemplate.ofHealthUntilBroken(0.5f), new SelfTarget())).withCast(CastTime.walking(20)),
                                new Ability(AbilityTerm.TOPPLE, new OnDeathTrigger(), new MechanicAction(breaksNearestWall))))
                        .withMechanics(List.of(breaksNearestWall))
                        .withPhases(Phases.startingIn(BoardMood.dark(Darkness.DIM)).thenAtMoment(Moment.SHIELD_BROKEN, BoardMood.calm())),
                180);
    }
}
