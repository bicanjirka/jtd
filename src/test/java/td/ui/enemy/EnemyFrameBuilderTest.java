package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Landmark;
import td.board.LandmarkKind;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.AffixContext;
import td.enemy.AffixPower;
import td.enemy.BodyArchetype;
import td.enemy.CarriedAffix;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.Phases;
import td.enemy.Rank;
import td.enemy.StatAffix;
import td.enemy.TrickAffix;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.stat.DisruptionAura;
import td.ui.render.AffixPipsDraw;
import td.ui.render.BoardReadouts;
import td.ui.render.EnemyBarLook;
import td.ui.render.EnemyBarsDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyRingDraw;
import td.ui.render.MarkerLook;
import td.ui.render.RankBadgeDraw;
import td.ui.render.Scenery;
import td.ui.render.SceneryPiece;
import td.ui.render.Underpasses;
import td.world.GameWorld;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.ui.enemy.EnemyFrameBuilds.contextWithStraightPath;
import static td.ui.enemy.EnemyFrameBuilds.overlaysOf;

class EnemyFrameBuilderTest {

    private static final float SECOND_PHASE_AT = 0.5f;
    private static final int LONG_AFTER = 200;

    private static EnemyBodyDraw bodyDrawAt(EnemyMob enemy, int gameTime, double alpha) {
        EnemyFrameBuilder builder = new EnemyFrameBuilder(gameTime, alpha);
        enemy.accept(builder);
        return (EnemyBodyDraw) builder.build().getFirst();
    }

    private static RankBadgeDraw badgeOf(EnemyMob enemy) {
        return badgeOf(enemy, 0);
    }

    private static RankBadgeDraw badgeOf(EnemyMob enemy, int gameTime) {
        return overlaysOf(enemy, gameTime).stream()
                .filter(RankBadgeDraw.class::isInstance)
                .map(RankBadgeDraw.class::cast)
                .findFirst().orElseThrow();
    }

    private static List<EnemyBarsDraw> barsOf(EnemyMob enemy, int gameTime) {
        return overlaysOf(enemy, gameTime).stream()
                .filter(EnemyBarsDraw.class::isInstance)
                .map(EnemyBarsDraw.class::cast)
                .toList();
    }

    @Test
    void aHurtEnemyCarriesAHealthBarFilledToItsHealth() {
        EnemyMob enemy = EnemyFixtures.plainMob(contextWithStraightPath(), 50, 3);

        enemy.doDamage(Damage.physical(10));

        assertThat(barsOf(enemy, 0)).singleElement().satisfies(bars -> {
            assertThat(bars.bars()).containsExactly(new EnemyBarsDraw.Bar(EnemyBarLook.HEALTH, enemy.getHealthFraction()));
            assertThat(bars.alpha()).isEqualTo(1f);
        });
    }

    @Test
    void alphaZeroReproducesThePreviousTickPosition() {
        GameWorld context = contextWithStraightPath();
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);
        DefinedEnemyMob mob = (DefinedEnemyMob) enemy;
        enemy.doTick(1);

        EnemyBodyDraw draw = bodyDrawAt(enemy, 1, 0.0);

        assertThat(draw.x()).isEqualTo((float) mob.appearance().prevX());
        assertThat(draw.y()).isEqualTo((float) mob.appearance().prevY());
    }

    @Test
    void alphaOneReproducesTheCurrentTickPosition() {
        GameWorld context = contextWithStraightPath();
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);
        DefinedEnemyMob mob = (DefinedEnemyMob) enemy;
        enemy.doTick(1);

        EnemyBodyDraw draw = bodyDrawAt(enemy, 1, 1.0);

        assertThat(draw.x()).isEqualTo((float) mob.getX());
        assertThat(draw.y()).isEqualTo((float) mob.getY());
    }

    @Test
    void alphaOneHalfIsTheMidpointBetweenPreviousAndCurrentPosition() {
        GameWorld context = contextWithStraightPath();
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);
        DefinedEnemyMob mob = (DefinedEnemyMob) enemy;
        enemy.doTick(1);
        float expectedX = (float) ((mob.appearance().prevX() + mob.getX()) / 2.0);
        float expectedY = (float) ((mob.appearance().prevY() + mob.getY()) / 2.0);

        EnemyBodyDraw draw = bodyDrawAt(enemy, 1, 0.5);

        assertThat(draw.x()).isCloseTo(expectedX, within(0.01f));
        assertThat(draw.y()).isCloseTo(expectedY, within(0.01f));
    }

    private static List<AffixPipsDraw> pipsOf(EnemyMob enemy) {
        return overlaysOf(enemy, 0).stream().filter(AffixPipsDraw.class::isInstance).map(AffixPipsDraw.class::cast)
                .toList();
    }

    private static EnemyDefinition withAffixes(CarriedAffix... affixes) {
        return EnemyFixtures.simpleDefinition("plain").withAffixes(List.of(affixes), new AffixContext(Rank.GRUNT, 1f));
    }

    @Test
    void anEnemyHiddenByAStealthOfItsOwnIsCloakedAtOnceAndStillShowsItsPipsFaintly() {
        EnemyMob enemy = EnemyFixtures.liveMob(contextWithStraightPath(),
                withAffixes(TrickAffix.INVISIBLE.plain(), StatAffix.ARMORED.at(new AffixPower(25))));

        float cloak = bodyDrawAt(enemy, 0, 0.0).cloakProgress();

        assertThat(cloak).isEqualTo(1f);
        assertThat(pipsOf(enemy)).singleElement().satisfies(pips -> {
            assertThat(pips.affixes()).hasSize(2);
            assertThat(pips.alpha()).isBetween(0.01f, 0.99f);
        });
    }

    @Test
    void anEnemyThatWasNeverInvisibleHasNoCloakProgress() {
        GameWorld context = contextWithStraightPath();
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);

        assertThat(bodyDrawAt(enemy, 0, 0.0).cloakProgress()).isZero();
    }

    @Test
    void cloakProgressRampsUpOverTheFadeDurationAfterGainingInvisibility() {
        GameWorld context = contextWithStraightPath();
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);
        enemy.applyEffect(Effect.invisible(200, DamageSink.none()));
        enemy.doTick(1); // captures the gain at tick 1

        assertThat(bodyDrawAt(enemy, 1, 0.0).cloakProgress()).isZero();
        assertThat(bodyDrawAt(enemy, 1 + EnemyBadgeFrameBuilder.CLOAK_FADE_DURATION_TICKS / 2, 0.0).cloakProgress())
                .isCloseTo(0.5f, within(0.01f));
        assertThat(bodyDrawAt(enemy, 1 + EnemyBadgeFrameBuilder.CLOAK_FADE_DURATION_TICKS, 0.0).cloakProgress())
                .isEqualTo(1f);
    }

    @Test
    void cloakProgressRampsBackDownOverTheFadeDurationAfterInvisibilityExpires() {
        GameWorld context = contextWithStraightPath();
        EnemyMob enemy = EnemyFixtures.plainMob(context, 50, 3);
        enemy.applyEffect(Effect.invisible(3, DamageSink.none()));
        enemy.doTick(1);
        enemy.doTick(2);
        enemy.doTick(3); // the effect expires on this tick

        assertThat(bodyDrawAt(enemy, 3, 0.0).cloakProgress()).isEqualTo(1f);
        assertThat(bodyDrawAt(enemy, 3 + EnemyBadgeFrameBuilder.CLOAK_FADE_DURATION_TICKS / 2, 0.0).cloakProgress())
                .isCloseTo(0.5f, within(0.01f));
        assertThat(bodyDrawAt(enemy, 3 + EnemyBadgeFrameBuilder.CLOAK_FADE_DURATION_TICKS, 0.0).cloakProgress())
                .isZero();
    }

    /**
     * An ability can apply invisibility after this tick's transitions were observed; a frame built
     * on that tick must not see a negative progress.
     */
    @Test
    void cloakProgressIsValidOnTheExactTickAnAbilityFirstAppliesInvisibility() {
        GameWorld world = WorldFixtures.newWorldOnBoard(32, 1000, 1000);
        world.setPath(new Path(List.of(new Vec2(0, 0), new Vec2(1000, 0))));
        EnemyMob ghost = world.getEnemyCatalog().spawn("ghost", world, 0, 100, 4, Rank.GRUNT);
        world.enemies().add(ghost);

        ghost.doDamage(Damage.physical(10));
        ghost.doTick(1); // captures the hit and fires the vanish ability in the same call

        EnemyBodyDraw draw = bodyDrawAt(ghost, 1, 0.0);

        assertThat(draw.cloakProgress()).isBetween(0f, 1f);
    }

    private static float rowOfBody(GameWorld context, DefinedEnemyMob mob, Underpasses underpasses) {
        EnemyFrameBuilder builder = new EnemyFrameBuilder(0, 1.0, Optional.empty(), Set.of(), 0.0,
                new EnemyFrameBuilder.HeatSources(), EnemyFrameBuilder.AuraBreaths.none(),
                new EnemyFrameBuilder.HexMarks(), BoardReadouts.ON,
                Map.of(), BossGround.none(), underpasses, Drenching.none());
        mob.accept(builder);
        return builder.placed(List.of(), context.level().board().scale()).stream()
                .filter(placed -> placed.draw() instanceof EnemyBodyDraw).findFirst().orElseThrow().foot();
    }

    @Test
    void anEnemyUnderWhatStandsOverItsRoadIsPaintedBehindItsFrontAndABossBeforeIt() {
        GameWorld context = contextWithStraightPath();
        Path road = context.level().laneAt(0).authored();
        SceneryPiece arch = SceneryPiece.of(Landmark.at(LandmarkKind.BRIDGE, 0, 0).over(20, 20)).over(SceneryPiece.Cover.of(0, 0, 20, 20));
        Scenery scenery = Scenery.of(List.of(arch), List.of(road), 1);
        float front = scenery.draws().getLast().foot();
        float back = scenery.draws().getFirst().foot();
        DefinedEnemyMob walker = EnemyFixtures.liveMob(context, EnemyFixtures.simpleDefinition("walker"));
        DefinedEnemyMob boss = EnemyFixtures.liveMob(context, EnemyFixtures.simpleDefinition("boss"), Rank.BOSS);

        float walkerRow = rowOfBody(context, walker, scenery.underpasses());
        float bossRow = rowOfBody(context, boss, scenery.underpasses());

        assertThat(walkerRow).isStrictlyBetween(back, front);
        assertThat(bossRow).isGreaterThan(front);
        assertThat(rowOfBody(context, walker, Underpasses.none())).isLessThan(back);
    }

    @Test
    void aSelectedJammerDrawsADisruptionRingAsWideAsItsReach() {
        GameWorld context = contextWithStraightPath();
        DefinedEnemyMob jammer = EnemyFixtures.liveMob(context,
                EnemyFixtures.simpleDefinition("jammer").withDisruption(new DisruptionAura(3.125f, 0.3f, 0.6f)));
        EnemyFrameBuilder builder = new EnemyFrameBuilder(0, 0.0, Optional.of(jammer), Set.of(), 0.0,
                new EnemyFrameBuilder.HeatSources(), EnemyFrameBuilder.AuraBreaths.none(),
                new EnemyFrameBuilder.HexMarks(), BoardReadouts.ON,
                Map.of(), BossGround.none(), Underpasses.none(), Drenching.none());

        jammer.accept(builder);

        assertThat(builder.buildOverlays()).filteredOn(EnemyRingDraw.class::isInstance).map(EnemyRingDraw.class::cast)
                .filteredOn(ring -> ring.look() != MarkerLook.SELECTION)
                .singleElement()
                .satisfies(ring -> {
                    assertThat(ring.look()).isEqualTo(MarkerLook.DISRUPTION);
                    assertThat(ring.radius()).isEqualTo(3.125f * jammer.cellSize());
                });
    }

    private static EnemyMob shielded(int shieldPoints, int ticks) {
        EnemyMob enemy = EnemyFixtures.plainMob(contextWithStraightPath(), 50, 3);
        enemy.applyEffect(Effect.shield(DamageUnits.ofPoints(shieldPoints), ticks, DamageSink.none()));
        return enemy;
    }

    @Test
    void aHurtShieldedEnemyShowsBothItsShieldAndItsHealth() {
        EnemyMob enemy = shielded(100, 100);
        enemy.doDamage(Damage.magic(DamageUnits.ofPoints(1)), AttackProfile.none().asPeriodic());

        assertThat(barsOf(enemy, 0).getFirst().bars()).extracting(EnemyBarsDraw.Bar::look)
                .containsExactlyInAnyOrder(EnemyBarLook.SHIELD, EnemyBarLook.HEALTH);
    }

    @Test
    void aSliverOfShieldStillFillsALittleOfItsBar() {
        EnemyMob enemy = shielded(1, 100);

        EnemyBarsDraw.Bar shield = barsOf(enemy, 0).getFirst().bars().stream()
                .filter(bar -> bar.look() == EnemyBarLook.SHIELD).findFirst().orElseThrow();

        assertThat(EnemyBarArt.filledPixels(shield.fill(), 2)).isPositive();
    }

    private static DefinedEnemyMob bossOfTwoPhases(GameWorld world) {
        return EnemyFixtures.liveMob(world, EnemyDefinition.of("boss", "Boss", 1_000, 1, 0f, BodyArchetype.CIRCLE).withPhases(
                Phases.startingIn(BoardMood.calm()).thenAtHealth(SECOND_PHASE_AT, BoardMood.calm()).holdingItDown()));
    }

    private static DefinedEnemyMob bossHurtIntoItsLastPhase() {
        GameWorld world = contextWithStraightPath();
        DefinedEnemyMob boss = bossOfTwoPhases(world);
        boss.doDamage(Damage.physical(boss.getHealth() * 3 / 4));
        EnemyFixtures.tickEnemies(world, 1, LONG_AFTER);
        return boss;
    }

    @Test
    void aBossInItsFirstPhaseShowsANotchWhereItsNextPhaseBeginsAndOneOfTwoDotsReached() {
        EnemyMob boss = bossOfTwoPhases(contextWithStraightPath());

        EnemyBarsDraw bars = barsOf(boss, 0).getFirst();

        assertThat(bars.bars()).singleElement().satisfies(health -> {
            assertThat(health.notches()).containsExactly(SECOND_PHASE_AT);
            assertThat(health.seal()).isEmpty();
        });
        assertThat(bars.dots()).isEqualTo(new EnemyBarsDraw.PhaseDots(2, 1));
    }

    @Test
    void aBossHurtIntoItsLastPhaseShowsNoNotchAndBothDotsReached() {
        EnemyMob boss = bossHurtIntoItsLastPhase();

        EnemyBarsDraw bars = barsOf(boss, LONG_AFTER).getFirst();

        assertThat(bars.bars()).singleElement().satisfies(health -> assertThat(health.notches()).isEmpty());
        assertThat(bars.dots()).isEqualTo(new EnemyBarsDraw.PhaseDots(2, 2));
    }

    @Test
    void aBossHeldDownInItsPhaseShowsTheSealWhereNoHealTakesItPast() {
        EnemyMob boss = bossHurtIntoItsLastPhase();

        EnemyBarsDraw.Bar health = barsOf(boss, LONG_AFTER).getFirst().bars().getFirst();

        assertThat(health.seal()).map(EnemyBarsDraw.Seal::at).contains(SECOND_PHASE_AT);
    }
}
