package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.Cleanse;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.EffectTemplate;
import td.effect.HealTemplate;
import td.effect.InvisibleTemplate;
import td.effect.ShieldTemplate;
import td.effect.SprintTemplate;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.util.RandomSource;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Abilities cast by a live mob: when it sees the moment each trigger waits for, and where each action lands.
 * Whether a trigger fires for a given moment is {@code AbilityEvaluatorTest}'s.
 */
class DefinedEnemyMobAbilityTest {

    private static final float RADIUS_CELLS = 2.5f;
    private static final float RADIUS = RADIUS_CELLS * BoardFixtures.SCALE;
    private static final int CAST_TICK = 3;
    private static final int HATCH_TICK = 40;
    /** Each time it is critically hit and lives: a moment the test can land at will. */
    private static final MomentTrigger CRIT_TAKEN = new MomentTrigger(MobMoments.Moment.CRITICAL_HIT, "each time it is crit", false);
    private static final int FREEZE_TICKS = 10;
    private static final int LONG_TICKS = 1000;
    private static final Damage LETHAL = Damage.physical(1_000_000_000);
    private static final EnemyDefinition ALLY = EnemyFixtures.simpleDefinition("ally");

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    private static EnemyDefinition casting(String id, AbilityTrigger trigger, AbilityAction action) {
        return EnemyFixtures.simpleDefinition(id).withAbilities(List.of(new Ability(AbilityTerm.GUARD, trigger, action)));
    }

    private static ApplyEffectAction healAround() {
        return new ApplyEffectAction(new HealTemplate(1f, 20), new RadiusTarget(RADIUS_CELLS));
    }

    private static ApplyEffectAction onItself(EffectTemplate template) {
        return new ApplyEffectAction(template, new SelfTarget());
    }

    /** Calls one {@link #ALLY} each time {@code trigger} fires, so the allies on the board count the fires. */
    private EnemyDefinition callingAnAlly(String id, AbilityTrigger trigger) {
        this.world.getEnemyCatalog().register(ALLY);
        return casting(id, trigger, new SpawnEnemiesAction(ALLY.id(), 1, false));
    }

    private long alliesCalled() {
        return Arrays.stream(this.world.enemies().getEnemies())
                .filter(mob -> mob.accept(defined -> defined.definition().id().equals(ALLY.id()))).count();
    }

    private static DefinedEnemyMob wounded(DefinedEnemyMob mob) {
        mob.doDamage(Damage.physical(mob.getHealth() / 2));
        return mob;
    }

    @Test
    void aPeriodicAbilityCountsOnlyInItsPhases() {
        BoardMood calm = BoardMood.calm();
        EnemyDefinition calling = this.callingAnAlly("boss", new PeriodicTrigger(CAST_TICK));
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world,
                calling.withAbilities(List.of(calling.abilities().getFirst().inPhases(PhaseSpan.between(1, 1))))
                        .withPhases(Phases.startingIn(calm).thenAtHealth(0.5f, calm).thenAtHealth(0.25f, calm)));

        EnemyFixtures.tickEnemies(this.world, 1, 2 * CAST_TICK);
        long inTheFirst = this.alliesCalled();
        wounded(boss).doTick(2 * CAST_TICK + 1);
        EnemyFixtures.tickEnemies(this.world, 2 * CAST_TICK + 2, 3 * CAST_TICK);
        long inTheSecond = this.alliesCalled();
        wounded(wounded(boss));
        EnemyFixtures.tickEnemies(this.world, 3 * CAST_TICK + 1, 6 * CAST_TICK);

        assertThat(inTheFirst).isZero();
        assertThat(inTheSecond).isEqualTo(1);
        assertThat(this.alliesCalled()).isEqualTo(1);
    }

    @Test
    void aRadiusAbilityReachesTheAlliesWithinItsRadiusAndNoOneBeyond() {
        EnemyFixtures.liveMob(this.world, casting("healer", new PeriodicTrigger(CAST_TICK), healAround()));
        DefinedEnemyMob near = wounded(EnemyFixtures.liveMob(this.world, ALLY));
        DefinedEnemyMob far = EnemyFixtures.liveMob(this.world, ALLY);
        far.jumpToDistance(2 * RADIUS);
        wounded(far);
        int nearWounded = near.getHealth();
        int farWounded = far.getHealth();

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK + 1);

        assertThat(near.getHealth()).isGreaterThan(nearWounded);
        assertThat(far.getHealth()).isEqualTo(farWounded);
    }

    @Test
    void healsFromTwoCastersAddUpWhileOneCastersRecastOnlyRefreshesItsOwn() {
        EnemyFixtures.liveMob(this.world, casting("healerA", new PeriodicTrigger(CAST_TICK), healAround()));
        EnemyFixtures.liveMob(this.world, casting("healerB", new PeriodicTrigger(CAST_TICK), healAround()));
        DefinedEnemyMob ally = wounded(EnemyFixtures.liveMob(this.world, ALLY));

        EnemyFixtures.tickEnemies(this.world, 1, 2 * CAST_TICK);

        assertThat(ally.activeEffects()).filteredOn(effect -> effect.kind() == EffectKind.HEAL)
                .extracting(Effect::healPerTick).containsExactly(2 * DamageUnits.ofPoints(1f));
    }

    @Test
    void aCasterStandingInDaylightGivesItsAlliesNothing() {
        DefinedEnemyMob healer = EnemyFixtures.liveMob(this.world, casting("healer", new PeriodicTrigger(CAST_TICK), healAround()));
        DefinedEnemyMob near = wounded(EnemyFixtures.liveMob(this.world, ALLY));
        int nearWounded = near.getHealth();
        this.world.daylight().add(healer.getX(), healer.getY(), 10 * RADIUS);

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK + 1);

        assertThat(near.getHealth()).isEqualTo(nearWounded);
    }

    @Test
    void aRadiusAbilityNeverReachesItsCaster() {
        DefinedEnemyMob healer = wounded(
                EnemyFixtures.liveMob(this.world, casting("healer", new PeriodicTrigger(CAST_TICK), healAround())));
        int woundedHealth = healer.getHealth();

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK + 1);

        assertThat(healer.getHealth()).isEqualTo(woundedHealth);
    }

    @Test
    void aCastIsRecordedWithItsFamilyRadiusAndTickAndASelfCastHasNoRadius() {
        DefinedEnemyMob aroundCaster = EnemyFixtures.liveMob(this.world,
                casting("warder", new PeriodicTrigger(CAST_TICK), new ApplyEffectAction(new ShieldTemplate(10f, 100),
                        new RadiusTarget(RADIUS_CELLS))));
        DefinedEnemyMob selfCaster = EnemyFixtures.liveMob(this.world,
                casting("vanisher", new PeriodicTrigger(CAST_TICK), onItself(new InvisibleTemplate(100))));
        boolean recordedBeforeCasting = aroundCaster.moments().lastAbilityCast().isPresent();

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK);

        assertThat(recordedBeforeCasting).isFalse();
        assertThat(aroundCaster.moments().lastAbilityCast()).contains(new AbilityCast(CastFamily.WARD,
                Optional.of(EffectKind.SHIELD), RADIUS, CAST_TICK));
        assertThat(selfCaster.moments().lastAbilityCast()).contains(new AbilityCast(CastFamily.BOON,
                Optional.of(EffectKind.INVISIBLE), 0f, CAST_TICK));
    }

    @Test
    void aFirstHitAbilityIsCastOnTheMobsTickAfterTheHit() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world,
                casting("vanisher", new OnFirstDamageTakenTrigger(), onItself(new InvisibleTemplate(100))));
        mob.doDamage(Damage.physical(10));
        boolean castOnTheHit = mob.hasEffect(EffectKind.INVISIBLE);

        mob.doTick(1);

        assertThat(castOnTheHit).isFalse();
        assertThat(mob.hasEffect(EffectKind.INVISIBLE)).isTrue();
    }

    @Test
    void anAbilityWithACooldownAnswersAgainOnlyOnceItHasRested() {
        int rest = 10;
        this.world.getEnemyCatalog().register(ALLY);
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("bracer")
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, CRIT_TAKEN,
                        new SpawnEnemiesAction(ALLY.id(), 1, false)).withCooldown(rest))));

        mob.doDamage(Damage.physical(1), AttackProfile.critChance(1f));
        mob.doTick(1);
        mob.doDamage(Damage.physical(1), AttackProfile.critChance(1f));
        mob.doTick(rest);
        long whileResting = this.alliesCalled();
        mob.doDamage(Damage.physical(1), AttackProfile.critChance(1f));
        mob.doTick(1 + rest);

        assertThat(whileResting).isEqualTo(1);
        assertThat(this.alliesCalled()).isEqualTo(2);
    }

    @Test
    void aDodgeAbilityIsCastOnceTheMobDodges() {
        GameWorld everyRollSucceeds = WorldFixtures.newWorldOnStraightPath(() -> 0.0);
        DefinedEnemyMob mob = EnemyFixtures.liveMob(everyRollSucceeds,
                casting("skirmisher", MomentTrigger.dodges(), onItself(new SprintTemplate(20))).withAgility(50f));

        boolean dodged = mob.takeHit(Damage.physical(100), AttackProfile.none().asAimed()).dodged();
        mob.doTick(1);

        assertThat(dodged).isTrue();
        assertThat(mob.hasEffect(EffectKind.SPRINTING)).isTrue();
    }

    @Test
    void aThresholdAbilityIsCastOnceHealthFallsBelowItsShare() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world,
                casting("bracer", new HealthThresholdTrigger(0.5f), onItself(new ShieldTemplate(10f, 100))));
        int full = mob.getHealth();
        mob.doDamage(Damage.physical(full * 4 / 10));
        mob.doTick(1);
        boolean castAboveHalf = mob.hasEffect(EffectKind.SHIELD);

        mob.doDamage(Damage.physical(full * 2 / 10));
        mob.doTick(2);

        assertThat(castAboveHalf).isFalse();
        assertThat(mob.hasEffect(EffectKind.SHIELD)).isTrue();
    }

    @Test
    void aDeathAbilityIsCastOnTheTickTheMobDies() {
        DefinedEnemyMob martyr = EnemyFixtures.liveMob(this.world, casting("martyr", new OnDeathTrigger(), healAround()));
        DefinedEnemyMob ally = wounded(EnemyFixtures.liveMob(this.world, ALLY));

        martyr.doDamage(LETHAL);
        martyr.doTick(1);

        assertThat(ally.hasEffect(EffectKind.HEAL)).isTrue();
    }

    @Test
    void aDeadCasterFiresNothingThatDoesNotAnswerItsDeath() {
        DefinedEnemyMob caller = EnemyFixtures.liveMob(this.world, this.callingAnAlly("caller", new PeriodicTrigger(CAST_TICK)));
        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK - 1);

        caller.doDamage(LETHAL);
        EnemyFixtures.tickEnemies(this.world, CAST_TICK, CAST_TICK);

        assertThat(this.alliesCalled()).isZero();
    }

    @Test
    void aMobThatLeaksCastsNoDeathAbility() {
        this.world.setPath(new Path(List.of(new Vec2(0, 0), new Vec2(40, 0))));
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("child"));
        DefinedEnemyMob parent = EnemyFixtures.liveMob(this.world, EnemyFixtures.definitionThatSpawns("parent", "child"));

        EnemyFixtures.tickEnemies(this.world, 1, 200);

        assertThat(parent.fate()).isEqualTo(EnemyInspection.Fate.LEAKED);
        assertThat(this.world.enemies().getEnemies()).containsExactly(parent);
    }

    @Test
    void whatADeathAbilitySpawnsAppearsWhereTheMobDied() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("child"));
        DefinedEnemyMob parent = EnemyFixtures.liveMob(this.world, EnemyFixtures.definitionThatSpawns("parent", "child"));
        EnemyFixtures.tickEnemies(this.world, 1, 10);

        parent.doDamage(LETHAL);
        parent.doTick(11);

        assertThat(this.world.enemies().getEnemies()).filteredOn(mob -> mob != parent).singleElement()
                .satisfies(child -> {
                    assertThat(child.getX()).isEqualTo(parent.getX());
                    assertThat(child.getY()).isEqualTo(parent.getY());
                });
    }

    @Test
    void aSpawnThatConsumesItsCasterReplacesItWhereItStood() {
        DefinedEnemyMob egg = this.eggOf("hatchling");

        EnemyFixtures.tickEnemies(this.world, 1, HATCH_TICK);

        assertThat(this.world.enemies().getEnemies()).singleElement()
                .satisfies(hatched -> {
                    assertThat(((DefinedEnemyMob) hatched).definition().id()).isEqualTo("hatchling");
                    assertThat(hatched.getX()).isEqualTo(egg.getX());
                });
    }

    @Test
    void aReplacedCasterHandsItsCastToItsReplacement() {
        DefinedEnemyMob egg = this.eggOf("hatchling");

        EnemyFixtures.tickEnemies(this.world, 1, HATCH_TICK);

        DefinedEnemyMob hatched = (DefinedEnemyMob) this.world.enemies().getEnemies()[0];
        assertThat(hatched.moments().lastAbilityCast()).isEqualTo(egg.moments().lastAbilityCast())
                .map(AbilityCast::tick).contains(HATCH_TICK);
    }

    @Test
    void aCastRemembersWhatItGave() {
        DefinedEnemyMob mender = EnemyFixtures.liveMob(this.world, casting("mender", new PeriodicTrigger(CAST_TICK),
                LeaveZoneAction.healingGround(RADIUS_CELLS, 40, 1f)));
        DefinedEnemyMob gale = EnemyFixtures.liveMob(this.world, casting("gale", new PeriodicTrigger(CAST_TICK),
                new ShoveAlliesAction(1f, 2f)));

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK);

        assertThat(mender.moments().lastAbilityCast()).flatMap(AbilityCast::gives).contains(EffectKind.HEAL);
        assertThat(gale.moments().lastAbilityCast()).map(AbilityCast::family).contains(CastFamily.SHOVE);
        assertThat(gale.moments().lastAbilityCast()).flatMap(AbilityCast::gives).isEmpty();
    }

    @Test
    void aCasterKilledBeforeItsSpawnIsDueNeverSpawns() {
        DefinedEnemyMob egg = this.eggOf("hatchling");
        EnemyFixtures.tickEnemies(this.world, 1, HATCH_TICK / 2);

        egg.doDamage(LETHAL);
        EnemyFixtures.tickEnemies(this.world, HATCH_TICK / 2 + 1, 2 * HATCH_TICK);

        assertThat(this.world.enemies().getEnemies()).containsExactly(egg);
    }

    @Test
    void aShotStillOnItsWayToAHatchedCasterKillsNobody() {
        DefinedEnemyMob egg = this.eggOf("hatchling");
        EnemyFixtures.tickEnemies(this.world, 1, HATCH_TICK);
        int before = this.world.enemies().aliveCount();

        egg.doDamage(LETHAL);

        assertThat(egg.validTarget()).isFalse();
        assertThat(egg.fate()).isEqualTo(EnemyInspection.Fate.HATCHED);
        assertThat(this.world.enemies().aliveCount()).isEqualTo(before);
    }

    @Test
    void aSelectedCasterThatIsReplacedKeepsItsSnapshotMarkedHatched() {
        DefinedEnemyMob egg = this.eggOf("hatchling");
        EnemySelection selection = new EnemySelection();
        selection.requestAt((int) egg.getX(), (int) egg.getY());
        selection.applyRequest(this.world.enemies());

        EnemyFixtures.tickEnemies(this.world, 1, HATCH_TICK);

        assertThat(selection.inspect(this.world.enemies())).map(EnemyInspection::fate)
                .contains(EnemyInspection.Fate.HATCHED);
        assertThat(selection.selectedAlive()).isEmpty();
    }

    @Test
    void aSpawnAtAFixedRankComesAtThatRankWhateverTheCastersRank() {
        this.world.getEnemyCatalog().register(RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("guard"),
                RankGrowth.of(4f)).build());
        DefinedEnemyMob caller = EnemyFixtures.liveMob(this.world,
                casting("caller", new OnceTrigger(1), new SpawnEnemiesAction("guard", 1, false).atRank(Rank.ELITE)));

        caller.doTick(1);

        assertThat(this.world.enemies().getEnemies()).filteredOn(mob -> mob != caller)
                .extracting(EnemyMob::getRank).containsExactly(Rank.ELITE);
    }

    @Test
    void aOnceTriggerWithAWindowFiresAtTheMomentItsMobDrewAnywhereInIt() {
        int earliest = 2;
        int latest = 6;

        int soonest = castTickOfAWindowedCaller(() -> 0.0, earliest, latest);
        int last = castTickOfAWindowedCaller(() -> 0.999, earliest, latest);

        assertThat(soonest).isEqualTo(earliest);
        assertThat(last).isEqualTo(latest);
    }

    @Test
    void aMobOnlyBuiltDrawsNoMomentFromTheGamesRandom() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath(() -> {
            throw new AssertionError("drew from the game's random");
        });

        EnemyDefinition caller = casting("caller", OnceTrigger.within(2, 6), new SpawnEnemiesAction("guard", 1, false));

        assertThatCode(() -> EnemyFixtures.liveMob(world, caller)).doesNotThrowAnyException();
    }

    /** The tick a caller whose once-trigger spans {@code earliest} to {@code latest} first spawns, drawing from {@code random}. */
    private static int castTickOfAWindowedCaller(RandomSource random, int earliest, int latest) {
        GameWorld world = WorldFixtures.newWorldOnStraightPath(random);
        world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("guard"));
        DefinedEnemyMob caller = EnemyFixtures.liveMob(world,
                casting("caller", OnceTrigger.within(earliest, latest), new SpawnEnemiesAction("guard", 1, false)));
        for (int tick = 1; tick <= 2 * latest; tick++) {
            caller.doTick(tick);
            if (world.enemies().getEnemies().length > 1) {
                return tick;
            }
        }
        return -1;
    }

    @Test
    void aCasterThatTakesNoLivesSpawnsEnemiesThatTakeNone() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("guard"));
        DefinedEnemyMob caller = EnemyFixtures.liveMob(this.world,
                casting("caller", new OnceTrigger(1), new SpawnEnemiesAction("guard", 1, false)).withLeakCost(LeakCost.NOTHING));

        caller.doTick(1);

        assertThat(this.world.enemies().getEnemies()).filteredOn(mob -> mob != caller)
                .extracting(EnemyMob::livesOnLeak).containsExactly(0);
    }

    @Test
    void whatABossCallsCostsTheLivesOfAnyEnemyAndNotTheLevel() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("guard"));
        DefinedEnemyMob boss = EnemyFixtures.liveMob(this.world,
                casting("boss", new OnceTrigger(1), new SpawnEnemiesAction("guard", 1, false)).withLeakCost(LeakCost.LEVEL));

        boss.doTick(1);

        assertThat(this.world.enemies().getEnemies()).filteredOn(mob -> mob != boss)
                .extracting(EnemyMob::livesOnLeak).containsExactly(LeakCost.LIVES.lives());
    }

    @Test
    void aZoneAbilityLeavesItsZoneWhereTheCasterStandsAsWideAsItsCells() {
        DefinedEnemyMob blinder = EnemyFixtures.liveMob(this.world,
                casting("blinder", new OnDeathTrigger(), LeaveZoneAction.blindingField(2f, 0.5f)));
        blinder.jumpToDistance(300);
        float cell = BoardFixtures.SCALE;

        blinder.doDamage(LETHAL);
        blinder.doTick(1);

        assertThat(this.world.zones().disruptionAt(blinder.getX() + 1.9 * cell, blinder.getY()).missChance())
                .isEqualTo(0.5f);
        assertThat(this.world.zones().disruptionAt(blinder.getX() + 2.1 * cell, blinder.getY()).isNone()).isTrue();
    }

    @Test
    void aHealingGroundAbilityLeavesGroundThatHealsByItsPower() {
        DefinedEnemyMob healer = EnemyFixtures.liveMob(this.world,
                casting("pooler", new OnceTrigger(1), LeaveZoneAction.healingGround(1f, 100, 0.5f)));
        DefinedEnemyMob ally = wounded(EnemyFixtures.liveMob(this.world, ALLY));

        healer.doTick(1);
        this.world.zones().doTick(2);

        assertThat(ally.activeEffects()).filteredOn(effect -> effect.kind() == EffectKind.HEAL)
                .extracting(Effect::healPerTick).containsExactly(DamageUnits.ofPoints(0.5f));
    }

    /** An egg that hatches into {@code hatchlingId} at {@link #HATCH_TICK}, replacing itself. */
    private DefinedEnemyMob eggOf(String hatchlingId) {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition(hatchlingId));
        return EnemyFixtures.liveMob(this.world,
                casting("egg", new OnceTrigger(HATCH_TICK), new SpawnEnemiesAction(hatchlingId, 1, true)));
    }

    @Test
    void aKinFallenAbilityCastsOnceItsKinHasFallenAndStayedDown() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("reborn"));
        EnemyFixtures.liveMob(this.world, casting("twin", new KinFallenTrigger("kin", CAST_TICK),
                new SpawnEnemiesAction("reborn", 1, false)));
        DefinedEnemyMob kin = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("kin"));
        EnemyFixtures.tickEnemies(this.world, 1, 2);

        kin.doDamage(LETHAL);
        EnemyFixtures.tickEnemies(this.world, 3, 3 + 2 * CAST_TICK);

        assertThat(this.world.enemies().getEnemies())
                .filteredOn(mob -> ((DefinedEnemyMob) mob).definition().id().equals("reborn")).hasSize(1);
    }

    @Test
    void anOnFreezeAbilityFiresOncePerFreezeThatLands() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, callingAnAlly("caller", new OnFreezeTrigger()));

        mob.applyEffect(Effect.freeze(FREEZE_TICKS, DamageSink.none()));
        EnemyFixtures.tickEnemies(this.world, 1, 2);
        mob.applyEffect(Effect.freeze(FREEZE_TICKS, DamageSink.none()));
        EnemyFixtures.tickEnemies(this.world, 3, 4 * FREEZE_TICKS);
        long afterOne = this.alliesCalled();
        mob.applyEffect(Effect.freeze(FREEZE_TICKS, DamageSink.none()));
        EnemyFixtures.tickEnemies(this.world, 4 * FREEZE_TICKS + 1, 8 * FREEZE_TICKS);

        assertThat(afterOne).isEqualTo(1);
        assertThat(this.alliesCalled()).isEqualTo(2);
    }

    @Test
    void anOnFreezeAbilityFiresWhileItsCasterIsFrozen() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, callingAnAlly("caller", new OnFreezeTrigger()));

        mob.applyEffect(Effect.freeze(FREEZE_TICKS, DamageSink.none()));
        mob.doTick(1);

        assertThat(mob.hasEffect(EffectKind.FREEZE)).isTrue();
        assertThat(this.alliesCalled()).isEqualTo(1);
    }

    @Test
    void aFreezeKeptOutFiresNothing() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, callingAnAlly("caller", new OnFreezeTrigger())
                .withTraits(List.of(new ImmunityTrait(EffectKind.FREEZE))));

        mob.applyEffect(Effect.freeze(FREEZE_TICKS, DamageSink.none()));
        EnemyFixtures.tickEnemies(this.world, 1, 2 * FREEZE_TICKS);

        assertThat(this.alliesCalled()).isZero();
    }

    @Test
    void anAbilityFiresEachTimeItsEffectEnds() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world,
                callingAnAlly("caller", new EffectEndedTrigger(EffectKind.INVISIBLE)));

        mob.applyEffect(Effect.invisible(FREEZE_TICKS, DamageSink.none()));
        EnemyFixtures.tickEnemies(this.world, 1, 2 * FREEZE_TICKS);
        long afterOne = this.alliesCalled();
        mob.applyEffect(Effect.invisible(FREEZE_TICKS, DamageSink.none()));
        EnemyFixtures.tickEnemies(this.world, 2 * FREEZE_TICKS + 1, 4 * FREEZE_TICKS);

        assertThat(afterOne).isEqualTo(1);
        assertThat(this.alliesCalled()).isEqualTo(2);
    }

    @Test
    void aKinFallingWithinReachFiresAndOneOutsideDoesNot() {
        EnemyFixtures.liveMob(this.world, callingAnAlly("reaver", new KinFallenNearbyTrigger("kin", RADIUS_CELLS)));
        DefinedEnemyMob near = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("kin"));
        DefinedEnemyMob far = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("kin"));
        far.jumpToDistance(2 * RADIUS);

        far.doDamage(LETHAL);
        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK);
        long afterFar = this.alliesCalled();
        near.doDamage(LETHAL);
        EnemyFixtures.tickEnemies(this.world, CAST_TICK + 1, 2 * CAST_TICK);

        assertThat(afterFar).isZero();
        assertThat(this.alliesCalled()).isEqualTo(1);
    }

    @Test
    void aCleanseInReachLiftsOneDebuffFromEachAlly() {
        EnemyFixtures.liveMob(this.world, casting("priest", new PeriodicTrigger(CAST_TICK),
                new CleanseAction(new RadiusTarget(RADIUS_CELLS), Cleanse.strongestDebuff())));
        DefinedEnemyMob near = EnemyFixtures.liveMob(this.world, ALLY);
        DefinedEnemyMob alsoNear = EnemyFixtures.liveMob(this.world, ALLY);
        DefinedEnemyMob far = EnemyFixtures.liveMob(this.world, ALLY);
        far.jumpToDistance(2 * RADIUS);
        for (DefinedEnemyMob ally : List.of(near, alsoNear, far)) {
            ally.applyEffect(Effect.silenced(LONG_TICKS, DamageSink.none()));
            ally.applyEffect(Effect.sundered(2));
        }

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK);

        assertThat(near.activeEffectKinds()).containsExactly(EffectKind.SUNDERED);
        assertThat(alsoNear.activeEffectKinds()).containsExactly(EffectKind.SUNDERED);
        assertThat(far.activeEffectKinds()).contains(EffectKind.SILENCED, EffectKind.SUNDERED);
    }

    @Test
    void aShoveThatLiftsClearsOnlyWhatItShoves() {
        float scale = this.world.getBoard().scale();
        EnemyFixtures.liveMob(this.world, casting("gale", new PeriodicTrigger(CAST_TICK),
                new ShoveAlliesAction(1f, 2f).lifting(Cleanse.slows())).withBaseSpeed(0f));
        DefinedEnemyMob near = EnemyFixtures.liveMob(this.world, ALLY.withBaseSpeed(0f));
        DefinedEnemyMob far = EnemyFixtures.liveMob(this.world, ALLY.withBaseSpeed(0f));
        far.jumpToDistance(10 * scale);
        for (DefinedEnemyMob ally : List.of(near, far)) {
            ally.applyEffect(Effect.chill(0.3f, LONG_TICKS, DamageSink.none()));
            ally.applyEffect(Effect.sundered(2));
        }

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK);

        assertThat(near.activeEffectKinds()).containsExactly(EffectKind.SUNDERED);
        assertThat(far.activeEffectKinds()).contains(EffectKind.CHILL, EffectKind.SUNDERED);
    }

    @Test
    void aShoveMovesTheAlliesWithinItsReachAlongTheirPathAndNoOneBeyond() {
        float scale = this.world.getBoard().scale();
        EnemyFixtures.liveMob(this.world, casting("gale", new PeriodicTrigger(CAST_TICK),
                new ShoveAlliesAction(1f, 2f)).withBaseSpeed(0f));
        DefinedEnemyMob near = EnemyFixtures.liveMob(this.world, ALLY.withBaseSpeed(0f));
        DefinedEnemyMob far = EnemyFixtures.liveMob(this.world, ALLY.withBaseSpeed(0f));
        far.jumpToDistance(10 * scale);

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK);

        assertThat(near.getX()).isEqualTo(2 * scale);
        assertThat(far.getX()).isEqualTo(10 * scale);
    }

    @Test
    void aShovedAllyRemembersTheShove() {
        EnemyFixtures.liveMob(this.world, casting("gale", new PeriodicTrigger(CAST_TICK),
                new ShoveAlliesAction(1f, 2f)).withBaseSpeed(0f));
        DefinedEnemyMob ally = EnemyFixtures.liveMob(this.world, ALLY.withBaseSpeed(0f));

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK);

        assertThat(ally.moments().ticksSince(MobMoments.Moment.SHOVED, CAST_TICK + 2)).hasValue(2);
    }

    @Test
    void aShoveNeverCarriesAnAllyPastTheEndOfItsPath() {
        float scale = this.world.getBoard().scale();
        DefinedEnemyMob gale = EnemyFixtures.liveMob(this.world, casting("gale", new PeriodicTrigger(CAST_TICK),
                new ShoveAlliesAction(1f, 5f)).withBaseSpeed(0f));
        DefinedEnemyMob ally = EnemyFixtures.liveMob(this.world, ALLY.withBaseSpeed(0f));
        gale.jumpToDistance(1000 - scale);
        ally.jumpToDistance(1000 - scale);

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK + 1);

        assertThat(ally.isDead()).isFalse();
        assertThat(ally.getX()).isLessThan(1000);
    }
}
