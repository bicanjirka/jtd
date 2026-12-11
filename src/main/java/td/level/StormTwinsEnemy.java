package td.level;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.EffectKind;
import td.effect.SprintTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyDefinition;
import td.enemy.HealthThresholdTrigger;
import td.enemy.HurtSpeedTrait;
import td.enemy.IdentifiedAbility;
import td.enemy.ImmunityTrait;
import td.enemy.KinCallBackRule;
import td.enemy.KinFallenTrigger;
import td.enemy.LeaveZoneAction;
import td.enemy.MechanicAction;
import td.enemy.MobMoments.Moment;
import td.enemy.MomentTrigger;
import td.enemy.Phases;
import td.enemy.RankedEnemy;
import td.enemy.SelfTarget;
import td.stat.DisruptionAura;

import java.util.List;

/**
 * The storm's twins, a boss in two bodies on two lanes that ask for opposite damage: the Thunder, slow and plated
 * against physical hits, and the Lightning, quick and insulated against magic. Whichever falls first, the other calls
 * it back, reborn and stronger, on its own lane where the lanes cross nearest its fall, unless the other falls too
 * before the count runs out: the fight is won by bringing both down close together. Nothing breaks the call; what holds
 * the survivor holds its count. A reborn twin has no bond, so the chain ends there. Every body is unique, and the storm
 * clears once the last of them lies.
 */
final class StormTwinsEnemy {

    /** How long a twin may lie fallen before the other calls it back. */
    private static final int BOND_TICKS = 200;

    private static final String ASK = "Bring both down within ten seconds, or the first rises again where the lanes cross.";

    private static final KinCallBackRule THUNDER_BOND = new KinCallBackRule("lightning", "lightningReborn");
    private static final KinCallBackRule LIGHTNING_BOND = new KinCallBackRule("thunder", "thunderReborn");
    /** A reborn twin comes into the dark its caller turned the board to. */
    private static final Phases REBORN = Phases.startingIn(BoardMood.dark(Darkness.DARK));
    /** The board once the storm's last body lies: its own light, and dry. */
    private static final BoardMood CLEARED = BoardMood.calm().withGroundOpened();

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
                .withDescription(ASK)
                .withStats(70f, 25f, 12f, 0f, 0f, 100f, 60f, 0f)
                .withDisruption(new DisruptionAura(3.75f, 0.3f, 0.6f))
                .withTraits(List.of(new ImmunityTrait(EffectKind.DAZED)))
                .withIdentifiedAbilities(List.of(
                        bond(THUNDER_BOND),
                        IdentifiedAbility.anonymous(new Ability(AbilityTerm.THUNDERCLAP, new HealthThresholdTrigger(0.5f),
                                LeaveZoneAction.blindingField(2.5f, 0.35f)).withCast(CastTime.walking(20)))))
                .withMechanics(List.of(THUNDER_BOND))
                .withPhases(bonded())
                .withMoodLeft(CLEARED);
    }

    private static EnemyDefinition lightning() {
        return EnemyDefinition.of("lightning", "The Lightning", 2400, 40, 1.6f, BodyArchetype.LIGHTNING)
                .withDescription(ASK)
                .withStats(0f, 60f, 0f, 5f, 50f, 100f, 0f, 0f)
                .withTraits(List.of(
                        new HurtSpeedTrait(1.4f),
                        new ImmunityTrait(EffectKind.DAZED)))
                .withIdentifiedAbilities(List.of(
                        bond(LIGHTNING_BOND),
                        IdentifiedAbility.anonymous(new Ability(AbilityTerm.SIDESTEP, MomentTrigger.dodges(),
                                new ApplyEffectAction(new SprintTemplate(20), new SelfTarget())).withCooldown(20))))
                .withMechanics(List.of(LIGHTNING_BOND))
                .withPhases(bonded())
                .withMoodLeft(CLEARED);
    }

    private static EnemyDefinition thunderReborn() {
        return EnemyDefinition.of("thunderReborn", "The Thunder Reborn", 2600, 0, 0.7f, BodyArchetype.THUNDER)
                .withDescription("Called back by the Lightning, louder than before.")
                .withStats(90f, 35f, 16f, 0f, 0f, 100f, 60f, 0f)
                .withDisruption(new DisruptionAura(4.375f, 0.45f, 0.8f))
                .withTraits(List.of(new ImmunityTrait(EffectKind.DAZED)))
                .withPhases(REBORN)
                .withMoodLeft(CLEARED);
    }

    private static EnemyDefinition lightningReborn() {
        return EnemyDefinition.of("lightningReborn", "The Lightning Reborn", 1500, 0, 2.0f, BodyArchetype.LIGHTNING)
                .withDescription("Called back by the Thunder, quicker than before.")
                .withStats(0f, 80f, 0f, 7f, 65f, 100f, 0f, 0f)
                .withTraits(List.of(
                        new HurtSpeedTrait(1.5f),
                        new ImmunityTrait(EffectKind.DAZED)))
                .withPhases(REBORN)
                .withMoodLeft(CLEARED);
    }

    /**
     * Calm while both stand; black, the rain stopped, as the kin falls, which the game stands still for; dark, the rain
     * back, once the kin is called back.
     */
    private static Phases bonded() {
        return Phases.startingIn(BoardMood.calm())
                .thenAtMoment(Moment.KIN_FELL, BoardMood.dark(Darkness.BLACK).withGroundOpened())
                .thenAfterCalls(1, BoardMood.dark(Darkness.DARK)).withoutPause();
    }

    /** Calls its kin back once that has been down long enough, unless it falls too. */
    private static IdentifiedAbility bond(KinCallBackRule rule) {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.BOND, new KinFallenTrigger(rule.kinId(), BOND_TICKS),
                new MechanicAction(rule)));
    }
}
