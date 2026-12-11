package td.enemy;

import td.board.BoardMood;
import td.board.Darkness;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.ShieldTemplate;
import td.effect.SprintTemplate;

import java.util.List;
import java.util.stream.Stream;

/**
 * The Golem ({@code golem}): a slow stone hulk with heavy armor. It shrugs off crits, and once hurt it hardens into a
 * shield that holds until broken and grows with rank. From Soldier it hardens a second time once badly hurt; from
 * Veteran, when it dies it splits into two smaller Golemites with its defences and little health, a definition of their
 * own because a golem that spawns golems would be a cycle. From Elite it is plated and tougher against magic too, but
 * too heavy to step aside from a crit or shake off what slows it, and so are its Golemites, which also harden once,
 * badly hurt. From Veteran ice crusts its stone into a shield each time a freeze lands on it. A Champion cannot be Dazed,
 * and each stone skin it raises also shields the allies near it. Its boss is the Landslide, at half a Champion's pace:
 * it breaks into halves, quarters and eighths, each size a definition of its own with less to defend it than the one
 * before and something for it to come apart with.
 */
final class GolemEnemy {

    /** A phase of the Landslide for each size it breaks down to. */
    private static final Phases LANDSLIDE = Phases.startingIn(BoardMood.calm())
            .thenAtSplit(BoardMood.dark(Darkness.DIM))
            .thenAtSplit(BoardMood.dark(Darkness.DARK)).withoutPause()
            .thenAtSplit(BoardMood.dark(Darkness.BLACK)).withoutPause()
            .pausingAtEnd();
    /** How long what breaks off it flies, in ticks: what a small body starts with waits for it to land. */
    private static final int FLIGHT_TICKS = 11;

    private GolemEnemy() {
    }

    static void registerIn(EnemyCatalog catalog) {
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("golemite", "Golemite", 50, 1, 0.9f, BodyArchetype.GOLEM)
                                .withDescription("A chunk of a broken Golem: as hard, but far easier to break.")
                                .withArmor(35f)
                                .withResilience(40f),
                        RankGrowth.of(18f))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(50f, 20f, 5f, 0f, 0f, -20f, 60f, 0f)
                        .withAdditionalAbilities(List.of(lastStoneSkin(250))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(65f, 35f, 10f, 0f, 0f, -40f, 80f, 0f))
                .build());
        catalog.register(RankedEnemy
                .startingAt(EnemyDefinition.of("golem", "Golem", 222, 3, 0.65f, BodyArchetype.GOLEM)
                                .withDescription("Slow, stone-skinned and hard to crack.")
                                .withArmor(35f)
                                .withResilience(40f)
                                .withIdentifiedAbilities(List.of(stoneSkin(80))),
                        RankGrowth.stepped(359, 818, 2826, 11425).paying(5, 5, 11, 29))
                .thenAt(Rank.SOLDIER, e -> e
                        .withArmor(45f)
                        .withResilience(50f)
                        .withAdditionalAbilities(List.of(stoneSkin(80), lastStoneSkin(80))))
                .thenAt(Rank.VETERAN, e -> e
                        .withAdditionalAbilities(List.of(stoneSkin(160), lastStoneSkin(240), split(), rime(60f))))
                .thenAt(Rank.ELITE, e -> e
                        .withStats(80f, 20f, 2f, 0f, -20f, -20f, 60f, 0f)
                        .withAdditionalAbilities(List.of(stoneSkin(320), lastStoneSkin(480), rime(120f))))
                .thenAt(Rank.CHAMPION, e -> e
                        .withStats(110f, 35f, 6f, 0f, -40f, -20f, 80f, 0f)
                        .withAdditionalTraits(List.of(IdentifiedTrait.anonymous(new ImmunityTrait(EffectKind.DAZED))))
                        .withAdditionalAbilities(List.of(stoneSkin(1200), lastStoneSkin(1600), rime(300f),
                                stoneWard(0.666f, 300f), stoneWard(0.333f, 300f))))
                .thenBoss(270, e -> e
                        .withDisplayName("Golem, the Landslide")
                        .withDescription("It breaks in two again and again, and every piece must fall.")
                        .withArchetype(BodyArchetype.LANDSLIDE)
                        // The health of the whole fight, of which the body that walks in holds only its own part.
                        .withHealthAndPrice(90_000, 90)
                        .withHealthDivisor(4f)
                        .withBaseSpeed(0.325f)
                        .withStats(100f, 0f, 0f, 0f, 0f, 0f, 40f, 0f)
                        .withTraits(List.of(new ImmunityTrait(EffectKind.DAZED)))
                        .withAbilities(Stream.concat(stoneShields(), Stream.of(crust(), breakInto("landslideHalf", 0.75f, 4.8f))).toList())
                        .withPhases(LANDSLIDE))
                .build());
        catalog.register(piece("landslideHalf", "Landslide's Half", 11_250, 75f, Stream.concat(stoneShields(), Stream.of(crust(),
                new Ability(AbilityTerm.BEDROCK, new PhaseBeganTrigger(1),
                        new ApplyEffectAction(ShieldTemplate.ofHealthUntilBroken(0.2f), new SelfTarget())),
                breakInto("landslideQuarter", 0.57f, 2.8f))), EnemyDefinition.ALL_LIVES));
        catalog.register(piece("landslideQuarter", "Landslide's Quarter", 5625, 50f, Stream.concat(stoneShields(), Stream.of(
                new Ability(AbilityTerm.ROCKSLIDE, new OnceTrigger(FLIGHT_TICKS),
                        new ApplyEffectAction(new SprintTemplate(80), new SelfTarget())),
                breakInto("landslideEighth", 0.44f, 1.6f))), EnemyDefinition.ALL_LIVES));
        catalog.register(piece("landslideEighth", "Landslide's Eighth", 2813, 25f, Stream.of(
                new Ability(AbilityTerm.OVERGROWTH, new OnceTrigger(FLIGHT_TICKS),
                        new ApplyEffectAction(HealTemplate.ofHealth(0.16f, 160), new SelfTarget()))), 1));
    }

    /**
     * A body the Landslide breaks into; {@code points} is its health only where a wave sends it by itself. As it breaks
     * the one that broke off with it hardens.
     */
    private static RankedEnemy piece(String id, String name, int points, float armor, Stream<Ability> abilities, int lives) {
        return RankedEnemy.bossBody(EnemyDefinition.of(id, name, points, 0, 0.325f, BodyArchetype.LANDSLIDE)
                .withDescription("A part of the Landslide: the fight is not over until every part has fallen.")
                .withArmor(armor)
                .withResilience(40f)
                .withAbilities(Stream.concat(Stream.of(new Ability(AbilityTerm.KINSTONE, new OnDeathTrigger(),
                        new ApplyEffectAction(ShieldTemplate.ofHealthUntilBroken(0.15f), new TwinTarget()))), abilities).toList())
                .withLivesOnLeak(lives)
                .withPhases(LANDSLIDE));
    }

    /** As it dies it breaks into two {@code id}, {@code size} beside the whole Landslide and {@code apartCells} apart. */
    private static Ability breakInto(String id, float size, float apartCells) {
        return new Ability(AbilityTerm.SPLIT, new OnDeathTrigger(), new SplitAction(id, 0.5f, size, apartCells));
    }

    private static Stream<Ability> stoneShields() {
        return Stream.of(stoneShield(0.666f), stoneShield(0.333f));
    }

    /** The boss's {@link #rime}. */
    private static Ability crust() {
        return new Ability(AbilityTerm.RIME, new OnFreezeTrigger(),
                new ApplyEffectAction(ShieldTemplate.ofHealthUntilBroken(0.04f), new SelfTarget())).withCooldown(10);
    }

    private static Ability stoneShield(float belowHealth) {
        return new Ability(AbilityTerm.STONE_SKIN, new HealthThresholdTrigger(belowHealth),
                new ApplyEffectAction(ShieldTemplate.ofHealthUntilBroken(0.08f), new SelfTarget())).withCast(CastTime.walking(10));
    }

    /** Once hurt: a shield around itself that only damage takes down, so it has to be broken. */
    private static IdentifiedAbility stoneSkin(float points) {
        return IdentifiedAbility.named("stoneSkin", new Ability(AbilityTerm.STONE_SKIN, new HealthThresholdTrigger(0.666f),
                new ApplyEffectAction(ShieldTemplate.untilBroken(points), new SelfTarget())).withCast(CastTime.walking(10)));
    }

    /** The same once badly hurt, the last layer of stone. */
    private static IdentifiedAbility lastStoneSkin(float points) {
        return IdentifiedAbility.named("lastStoneSkin", new Ability(AbilityTerm.STONE_SKIN, new HealthThresholdTrigger(0.333f),
                new ApplyEffectAction(ShieldTemplate.untilBroken(points), new SelfTarget())).withCast(CastTime.walking(10)));
    }

    /** Each freeze that lands crusts it in ice that holds until broken; a new freeze tops the crust up, never adds one. */
    private static IdentifiedAbility rime(float points) {
        return IdentifiedAbility.named("rime", new Ability(AbilityTerm.RIME, new OnFreezeTrigger(),
                new ApplyEffectAction(ShieldTemplate.untilBroken(points), new SelfTarget())).withCooldown(10));
    }

    /** Beside a stone skin: a shield of stone for every ally near it, holding until broken. */
    private static IdentifiedAbility stoneWard(float belowHealth, float points) {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.STONE_WARD, new HealthThresholdTrigger(belowHealth),
                new ApplyEffectAction(ShieldTemplate.untilBroken(points), new RadiusTarget(2.5f)))
                .withCast(CastTime.walking(10)));
    }

    private static IdentifiedAbility split() {
        return IdentifiedAbility.anonymous(new Ability(AbilityTerm.SPLIT, new OnDeathTrigger(),
                new SpawnEnemiesAction("golemite", AbilitySpawnShape.brood(2, 1f, 1f), false)));
    }
}
