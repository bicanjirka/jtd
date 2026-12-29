package td.level;

import td.effect.ShieldTemplate;
import td.effect.SprintTemplate;
import td.enemy.Ability;
import td.enemy.AbilityTerm;
import td.enemy.ApplyEffectAction;
import td.enemy.BodyArchetype;
import td.enemy.CastTime;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.GroundTrait;
import td.enemy.HivemindTrait;
import td.enemy.HurtSpeedTrait;
import td.enemy.IdentifiedAbility;
import td.enemy.IdentifiedTrait;
import td.enemy.LeaveZoneAction;
import td.enemy.MomentTrigger;
import td.enemy.OnDeathTrigger;
import td.enemy.OnceTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.RadiusTarget;
import td.enemy.Rank;
import td.enemy.RankGrowth;
import td.enemy.RankedEnemy;
import td.enemy.SelfTarget;
import td.enemy.SpawnEnemiesAction;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * The brood of the hive, strong only together: its workers and guards harden for every ally beside them, so a defence
 * has to break the pack apart; its larvae spin cocoons and hatch into hornets if they are let walk; and the Warden calls
 * them to her side. How tough it is, is its level's to say; those the Warden calls are as tough on every level, so her
 * fight is the same.
 */
final class HiveBrood {

    private static final RankedEnemy WALKER = EnemyCatalog.builtIn().ranked("walker");
    /** An enemy says the same at every rank, so it is told beside the Walker at the one in the middle. */
    private static final Rank COMPARED = Rank.VETERAN;

    /** A Walker that never walks alone: tougher for every ally beside it, and as a Champion its death rouses them. */
    private static final RankedEnemy DRONE = WALKER.cappedAt(Rank.CHAMPION).cloneAs("drone",
            (rank, simple) -> {
                EnemyDefinition drone = simple
                        .withDisplayName("Drone")
                        .withArchetype(BodyArchetype.DRONE)
                        .withDescription("A worker of the hive. Never alone, and never as weak as it looks.")
                        .withAdditionalTraits(List.of(IdentifiedTrait.named("hivemind", HivemindTrait.near(4f, 10))));
                return rank == Rank.CHAMPION ? drone.withAdditionalAbilities(List.of(IdentifiedAbility.named("alarm",
                        new Ability(AbilityTerm.ALARM_PHEROMONE, new OnDeathTrigger(),
                                new ApplyEffectAction(new SprintTemplate(60), new RadiusTarget(2.5f)))))) : drone;
            });

    /** A slow, thick-shelled drone that hardens far more in company, and as a Champion in the company of the whole wave. */
    private static final RankedEnemy HIVE_GUARD = WALKER.cappedAt(Rank.CHAMPION).cloneAs("hiveGuard",
            (rank, simple) -> {
                EnemyDefinition guard = simple
                        .withDisplayName("Hive Guard")
                        .withArchetype(BodyArchetype.HIVE_GUARD)
                        .withDescription("A beetle in amber chitin. Alone it is slow; in a crowd it is a wall.")
                        .withHealthAndPrice(Math.round(simple.baseHealth() * 2.8f), simple.price() * 2)
                        .withBaseSpeed(simple.baseSpeed() / 2f)
                        .withPlating(5f);
                return rank == Rank.CHAMPION
                        ? guard.withTenacity(60f).withAdditionalTraits(List.of(IdentifiedTrait.named("hivemind", HivemindTrait.wholeHive(9f))))
                        : guard.withAdditionalTraits(List.of(IdentifiedTrait.named("hivemind", HivemindTrait.near(9f, 10))));
            });

    /**
     * What a cocoon breaks open into: quick and nimble, faster still once it is hurt; as a Champion its sting stays in the
     * ground where it falls.
     */
    private static final RankedEnemy HORNET = RankedEnemy
            .startingAt(EnemyDefinition.of("hornet", "Hornet", 69, 3, 2.0f, BodyArchetype.HORNET)
                    .withDescription("What the cocoon was keeping. It does not walk the coil; it flies it.")
                    .withAgility(30f)
                    .withTenacity(10f)
                    .withResilience(-20f)
                    .withIdentifiedTraits(List.of(IdentifiedTrait.named("hurtSpeed", new HurtSpeedTrait(1.4f)))),
                    RankGrowth.stepped(117, 359, 880, 2765).paying(5, 8, 11, 20))
            .thenAt(Rank.SOLDIER, e -> e.withAgility(40f))
            .thenAt(Rank.VETERAN, e -> e
                    .withAgility(50f)
                    .withTenacity(15f)
                    .withAdditionalTraits(List.of(IdentifiedTrait.named("hivemind", HivemindTrait.near(6f, 10))))
                    .withAdditionalAbilities(List.of(IdentifiedAbility.named("sidestep", new Ability(AbilityTerm.SIDESTEP,
                            MomentTrigger.dodges(), new ApplyEffectAction(new SprintTemplate(20), new SelfTarget())).withCooldown(20)))))
            .thenAt(Rank.ELITE, e -> e
                    .withStats(40f, 40f, 0f, 0f, 65f, 25f, -30f, 30f)
                    .withAdditionalTraits(List.of(IdentifiedTrait.named("hurtSpeed", new HurtSpeedTrait(2.2f)))))
            .thenAt(Rank.CHAMPION, e -> e
                    .withStats(55f, 55f, 0f, 0f, 75f, 40f, -30f, 30f)
                    .withAdditionalAbilities(List.of(IdentifiedAbility.named("deathSting", new Ability(AbilityTerm.DEATH_STING,
                            new OnDeathTrigger(), LeaveZoneAction.jammingField(1.2f, 0.4f, 0.8f))))))
            .build();

    /** A larva left to walk long enough: still, armored and soft to a crit, and hatching unless it is broken open. */
    private static final RankedEnemy COCOON = RankedEnemy
            .startingAt(EnemyDefinition.of("cocoon", "Cocoon", 240, 3, 0f, BodyArchetype.COCOON)
                    .withDescription("Silk wound round something that is still changing. It will not be still for long.")
                    .withStats(30f, 0f, 4f, 0f, -20f, -20f, -40f, 0f)
                    .withIdentifiedAbilities(List.of(IdentifiedAbility.named("hatch", new Ability(AbilityTerm.HATCH,
                            new OnceTrigger(120), new SpawnEnemiesAction("hornet", 1, true))))),
                    RankGrowth.of(14f))
            .thenAt(Rank.SOLDIER, e -> e.withArmor(60f))
            .thenAt(Rank.VETERAN, e -> e.withStats(90f, 10f, 10f, 0f, -30f, -30f, -40f, 0f))
            .thenAt(Rank.ELITE, e -> e.withStats(140f, 25f, 15f, 5f, -35f, -35f, -40f, -10f))
            .build()
            .cappedAt(Rank.ELITE);

    /** A soft grub that crawls a while, then spins a cocoon where it stands. */
    private static final RankedEnemy LARVA = WALKER.cloneAs("larva",
            simple -> simple
                    .withDisplayName("Larva")
                    .withArchetype(BodyArchetype.LARVA)
                    .withDescription("Soft, slow and nothing to fear - if it dies before it spins.")
                    .withHealthAndPrice(Math.round(simple.baseHealth() * 0.9f), simple.price())
                    .withBaseSpeed(simple.baseSpeed() * 0.7f)
                    .withAdditionalAbilities(List.of(IdentifiedAbility.named("pupate", new Ability(AbilityTerm.PUPATE,
                            OnceTrigger.within(120, 280), new SpawnEnemiesAction("cocoon", 1, true)).withCast(CastTime.focused(20))))))
            .cappedAt(Rank.ELITE);

    private HiveBrood() {
    }

    /**
     * Every enemy of it, for a level to register: the brood with {@code toughness} times its authored health and wards
     * and {@code pay} times its authored pay, and the Warden with those she calls as authored.
     */
    static List<RankedEnemy> enemies(float toughness, float pay) {
        return enemies(toughness, pay, HORNET);
    }

    /** As {@link #enemies(float, float)}, but its Hornets are {@link GroundTrait#airborne() Airborne}. */
    static List<RankedEnemy> withFlyingHornets(float toughness, float pay) {
        return enemies(toughness, pay, HORNET.cloneAs(HORNET.id(), hornet -> hornet.withMoreTraits(List.of(GroundTrait.airborne()))));
    }

    private static List<RankedEnemy> enemies(float toughness, float pay, RankedEnemy hornet) {
        return Stream.concat(
                Stream.of(DRONE, HIVE_GUARD, nurse(toughness), hornet, COCOON, LARVA)
                        .map(enemy -> toughened(enemy, toughness, pay)),
                Stream.concat(called(), Stream.of(WardenEnemy.warden()))).toList();
    }

    /**
     * The Drones the Warden calls to her side, and the Nurses to walk behind her, at twice their pace, so they catch her up.
     * Both have names of their own, since one with another health under the same name could not be told apart.
     */
    private static Stream<RankedEnemy> called() {
        return Stream.of(DRONE.cloneAs("wardenDrone", (_, drone) -> drone
                        .withDisplayName("Royal Drone")
                        .withDescription("A worker of the queen's own court, called to her side.")),
                nurse(1f).cloneAs("wardenNurse", (_, nurse) -> nurse
                        .withDisplayName("Royal Nurse")
                        .withDescription("Walks behind the queen, heals and wards her brood, and feeds her in her amber.")
                        .withBaseSpeed(2 * nurse.baseSpeed())))
                .map(enemy -> toughened(enemy, 1f, 1f));
    }

    /**
     * The hive's Menders: from Veteran they also ward the allies near them with a shield that takes every damage type,
     * so the answer is to deny heals and shields, or to reach the nurse first. A ward grows with the brood's
     * {@code toughness}, so it stays the same share of what it covers.
     */
    private static RankedEnemy nurse(float toughness) {
        return EnemyCatalog.builtIn().ranked("mender").cappedAt(Rank.CHAMPION).cloneAs("broodNurse", (rank, mender) -> {
            EnemyDefinition nurse = mender
                    .withDisplayName("Brood Nurse")
                    .withArchetype(BodyArchetype.NURSE)
                    .withDescription("Tends the brood on the march: heals it, and from Veteran wards it.");
            return switch (rank) {
                case GRUNT, SOLDIER -> nurse;
                case VETERAN -> warding(nurse, 140f * toughness);
                case ELITE -> warding(nurse, 350f * toughness);
                case CHAMPION, BOSS -> warding(nurse, 720f * toughness);
            };
        });
    }

    /**
     * {@code enemy} with {@code toughness} times its health and {@code pay} times its pay, told beside the Walker, by which
     * a player judges a rank.
     */
    private static RankedEnemy toughened(RankedEnemy enemy, float toughness, float pay) {
        String besideAWalker = besideAWalker(enemy.definitionFor(COMPARED).baseHealth() * toughness);
        return enemy.cloneAs(enemy.id(), authored -> authored
                .withHealthAndPrice(Math.round(authored.baseHealth() * toughness), Math.round(authored.price() * pay))
                .withDescription(authored.description() + " " + besideAWalker));
    }

    private static String besideAWalker(float health) {
        String times = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.ROOT))
                .format(health / WALKER.definitionFor(COMPARED).baseHealth());
        return times.equals("1") ? "About as much health as a Walker." : "About " + times + " times a Walker's health.";
    }

    private static EnemyDefinition warding(EnemyDefinition nurse, float points) {
        return nurse.withAdditionalAbilities(List.of(IdentifiedAbility.named("ward", new Ability(AbilityTerm.WARD,
                new PeriodicTrigger(100), new ApplyEffectAction(new ShieldTemplate(points, 60), new RadiusTarget(2.5f))).withCast(CastTime.walking(15)))));
    }
}
