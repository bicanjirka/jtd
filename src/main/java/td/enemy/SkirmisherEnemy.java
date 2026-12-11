package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.AgilityShieldTemplate;
import td.effect.EffectKind;
import td.effect.EnGardeTemplate;
import td.effect.InvisibleTemplate;
import td.effect.SprintTemplate;

import java.util.List;

/**
 * The Skirmisher ({@code skirmisher}): nimble enough to dodge aimed shots and hard to catch cleanly, so crits land
 * softer on it and slows slip off it sooner; from Soldier it sprints off after every dodge, from Elite it gets harder
 * to hit the more it is hurt, and as a Champion it vanishes for a moment after every dodge and, once badly hurt, stands
 * still to take a stance that leaves it far harder to hit. Its boss is the Untouchable, at half a Champion's pace:
 * it farms agility instead, by walking and by taking its stance again and again, and that agility hastens it, shields
 * it and at last cuts off the towers that hurt it most.
 */
final class SkirmisherEnemy {

    private SkirmisherEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("skirmisher", "Skirmisher", 86, 3, 1.6f, BodyArchetype.SKIRMISHER)
                                .withDescription("Nimble and hard to pin down with aimed shots.")
                                .withResilience(20f)
                                .withAgility(40f)
                                .withTenacity(20f),
                        RankGrowth.stepped(120, 371, 958, 2733).paying(4, 8, 15, 28))
                .thenAt(Rank.SOLDIER, e -> e
                        .withAgility(50f)
                        .withTenacity(25f)
                        .withAdditionalAbilities(List.of(IdentifiedAbility.named("sidestep", new Ability(AbilityTerm.SIDESTEP, new OnDodgeTrigger(),
                                new ApplyEffectAction(new SprintTemplate(30), new SelfTarget())).withCooldown(30)))))
                .thenAt(Rank.VETERAN, e -> e.withAgility(60f))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(30f, 30f, 0f, 0f, 80f, 30f, 20f, 40f)
                        .withAdditionalTraits(List.of(skittish(100f))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(45f, 30f, 0f, 0f, 95f, 60f, 30f, 60f)
                        .withAdditionalTraits(List.of(skittish(250f)))
                        .withAdditionalAbilities(List.of(IdentifiedAbility.named("vanish", new Ability(AbilityTerm.VANISH, new OnDodgeTrigger(),
                                new ApplyEffectAction(new InvisibleTemplate(15), new SelfTarget())).withCooldown(15)), enGarde())))
                .thenBoss(270, e -> e
                        .withDisplayName("Skirmisher, the Untouchable")
                        .withDescription("Its agility keeps growing: crit it, and stop it as it takes its stance.")
                        .withArchetype(BodyArchetype.UNTOUCHABLE)
                        .withHealthAndPrice(18_000, 90)
                        .withBaseSpeed(0.8f)
                        .withoutTrait("skittish")
                        .withoutAbility("sidestep")
                        .withoutAbility("vanish")
                        .withoutAbility("enGarde")
                        .withAdditionalTraits(List.of(
                                IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.SILENCED)),
                                IdentifiedTrait.anonymous(new FarmedAgilityTrait(5f, 10f)),
                                IdentifiedTrait.anonymous(new AgileStrideTrait(1, 4f))))
                        .withAdditionalAbilities(List.of(
                                IdentifiedAbility.anonymous(new Ability(AbilityTerm.EN_GARDE, new PeriodicTrigger(160),
                                        new ApplyEffectAction(new EnGardeTemplate(), new SelfTarget()))
                                        .withCast(CastTime.focused(15))),
                                IdentifiedAbility.anonymous(new Ability(AbilityTerm.CROSSED_BLADES, new PhaseBeganTrigger(1),
                                        new ApplyEffectAction(new AgilityShieldTemplate(0.0005f), new SelfTarget())).waitingOutHolds()),
                                IdentifiedAbility.anonymous(new Ability(AbilityTerm.THE_CUT, new PhaseBeganTrigger(2),
                                        new CutAttackersAction(100f, 5, 160)).waitingOutHolds())))
                        .withPhases(Phases.startingIn(BoardMood.calm())
                                .thenAtHealth(0.666f, BoardMood.dark(Darkness.DIM))
                                .thenAtHealth(0.333f, BoardMood.dark(Darkness.BLACK))))
                .build());
    }

    /** Once badly hurt it stops to take its stance, and is far harder to hit from then on. */
    private static IdentifiedAbility enGarde() {
        return IdentifiedAbility.named("enGarde", new Ability(AbilityTerm.EN_GARDE, new HealthThresholdTrigger(0.5f),
                new ApplyEffectAction(new EnGardeTemplate(), new SelfTarget())).withCast(CastTime.focused(15)));
    }

    /** Agility has no ceiling: dodging only nears certainty, so a large maximum is a steep climb, not a wall. */
    private static IdentifiedTrait skittish(float maxAgility) {
        return IdentifiedTrait.named("skittish", new HurtAgilityTrait(maxAgility));
    }
}
