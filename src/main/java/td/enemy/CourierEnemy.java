package td.enemy;

import td.effect.ShieldTemplate;
import td.effect.SprintTemplate;
import td.util.TickRate;

import java.util.List;

/**
 * The Courier ({@code courier}): very fast, fragile and a little nimble, and pays well for the tower that catches it.
 * With rank it gets nimbler and shakes off slows sooner; from Veteran it bolts when first hit, from Elite each dodge
 * raises a brief shield, and as a Champion each dodge also sends it sprinting off and drops a parcel that sends the
 * next enemy to walk over it sprinting too.
 */
final class CourierEnemy {

    private CourierEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("courier", "Courier", 29, 4, 3.0f, BodyArchetype.COURIER)
                                .withDescription("Quick and fragile, it slips past slow towers.")
                                .withAgility(25f)
                                .withTenacity(15f),
                        RankGrowth.stepped(47, 196, 649, 1620).paying(6, 9, 13, 20))
                .thenAt(Rank.VETERAN, e -> e
                        .withAgility(45f)
                        .withTenacity(25f)
                        .withMoreAbilities(List.of(bolt())))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(15f, 25f, 0f, 2f, 55f, 35f, 20f, 25f)
                        .withMoreAbilities(List.of(parry())))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(30f, 55f, 0f, 5f, 70f, 70f, 45f, 45f)
                        .withMoreAbilities(List.of(sidestep(), droppedParcel())))
                .build());
    }

    private static Ability bolt() {
        return new Ability(AbilityTerm.BOLT,
                new OnFirstDamageTakenTrigger(),
                new ApplyEffectAction(new SprintTemplate(40), new SelfTarget()));
    }

    /** A shield on each dodge, short enough that only the shots straight after the miss meet it. */
    private static Ability parry() {
        return new Ability(AbilityTerm.PARRY, MomentTrigger.dodges(),
                new ApplyEffectAction(new ShieldTemplate(45, 60), new SelfTarget())).withCooldown(10);
    }

    /** A parcel left on the path at each dodge, for whoever walks over it next. */
    private static Ability droppedParcel() {
        return new Ability(AbilityTerm.DROPPED_PARCEL, MomentTrigger.dodges(),
                LeaveZoneAction.parcel(0.5f, Math.round(8 * TickRate.TICKS_PER_SECOND), Math.round(3 * TickRate.TICKS_PER_SECOND))).withCooldown(20);
    }

    private static Ability sidestep() {
        return new Ability(AbilityTerm.SIDESTEP, MomentTrigger.dodges(),
                new ApplyEffectAction(new SprintTemplate(20), new SelfTarget())).withCooldown(20);
    }
}
