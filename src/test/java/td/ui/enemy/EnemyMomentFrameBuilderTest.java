package td.ui.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.InvisibleTemplate;
import td.effect.ShieldTemplate;
import td.effect.SprintTemplate;
import td.enemy.Ability;
import td.enemy.AbilityAction;
import td.enemy.AbilityTerm;
import td.enemy.AbilityTrigger;
import td.enemy.ApplyEffectAction;
import td.enemy.CastTime;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.LeaveZoneAction;
import td.enemy.OnDeathTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.RadiusTarget;
import td.enemy.SelfTarget;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.DisruptionAura;
import td.ui.render.AuraBreathDraw;
import td.ui.render.CastGatherDraw;
import td.ui.render.CastReleaseDraw;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.EnemyRingDraw;
import td.ui.render.MarkerLook;
import td.world.GameWorld;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static td.ui.enemy.EnemyFrameBuilds.overlaysOf;

class EnemyMomentFrameBuilderTest {

    private static final int CAST_TICK = 3;
    private static final int INTERVAL_TICKS = 20;
    private static final int WIND_UP_TICKS = 10;
    private static final float RADIUS_CELLS = 2.5f;
    private static final Damage LETHAL = Damage.physical(1_000_000_000);

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    private static EnemyDefinition casting(String id, AbilityTrigger trigger, AbilityAction action) {
        return EnemyFixtures.simpleDefinition(id).withAbilities(List.of(new Ability(AbilityTerm.GUARD, trigger, action)));
    }

    private static EnemyDefinition windingUp(String id, AbilityAction action, int windUpTicks) {
        return EnemyFixtures.simpleDefinition(id).withAbilities(List.of(new Ability(AbilityTerm.GUARD,
                new PeriodicTrigger(INTERVAL_TICKS), action).withCast(CastTime.walking(windUpTicks))));
    }

    private static ApplyEffectAction healAround(float radiusCells) {
        return new ApplyEffectAction(new HealTemplate(1f, 20), new RadiusTarget(radiusCells));
    }

    private static <T extends EnemyOverlayDraw> List<T> drawsOf(EnemyMob enemy, int gameTime, Class<T> kind) {
        return overlaysOf(enemy, gameTime).stream().filter(kind::isInstance).map(kind::cast).toList();
    }

    @Test
    void noReleaseIsDrawnBeforeItsCastTakesEffect() {
        DefinedEnemyMob healer = EnemyFixtures.liveMob(this.world, windingUp("healer", healAround(RADIUS_CELLS),
                WIND_UP_TICKS).withBaseSpeed(0f));
        DefinedEnemyMob ally = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("ally").withBaseSpeed(0f));
        ally.doDamage(Damage.physical(ally.getHealth() / 2));
        boolean released = false;

        for (int t = 1; t <= 2 * INTERVAL_TICKS; t++) {
            EnemyFixtures.tickEnemies(this.world, t, t);
            boolean drawn = !drawsOf(healer, t, CastReleaseDraw.class).isEmpty();

            assertThat(!drawn || ally.hasEffect(EffectKind.HEAL)).as("tick %d", t).isTrue();
            released |= drawn;
        }
        assertThat(released).isTrue();
    }

    @Test
    void aHiddenCastersGatheringIsFaint() {
        DefinedEnemyMob healer = EnemyFixtures.liveMob(this.world, windingUp("healer", healAround(RADIUS_CELLS),
                10 * INTERVAL_TICKS).withBaseSpeed(0f));
        healer.applyEffect(Effect.invisible(1000, DamageSink.none()));
        int hidden = INTERVAL_TICKS + EnemyBadgeFrameBuilder.CLOAK_FADE_DURATION_TICKS;
        EnemyFixtures.tickEnemies(this.world, 0, hidden);

        List<CastGatherDraw> gathering = drawsOf(healer, hidden, CastGatherDraw.class);

        assertThat(gathering).singleElement().satisfies(
                gather -> assertThat(gather.alpha()).isStrictlyBetween(0f, 1f));
    }

    @Test
    void aCastersAuraInDaylightNeverBreathes() {
        DefinedEnemyMob warder = EnemyFixtures.liveMob(this.world, casting("warder", new PeriodicTrigger(INTERVAL_TICKS),
                new ApplyEffectAction(ShieldTemplate.untilBroken(10f), new RadiusTarget(RADIUS_CELLS))));
        DefinedEnemyMob jammer = EnemyFixtures.liveMob(this.world,
                EnemyFixtures.simpleDefinition("jammer").withDisruption(new DisruptionAura(RADIUS_CELLS, 0.3f, 0.2f)));
        boolean breathesInTheDark = this.auraShownAtSomeMoment(warder) && this.auraShownAtSomeMoment(jammer);

        this.world.daylight().add(warder.getX(), warder.getY(), 100f);

        assertThat(breathesInTheDark).isTrue();
        assertThat(this.auraShownAtSomeMoment(warder)).isFalse();
        assertThat(this.auraShownAtSomeMoment(jammer)).isFalse();
    }

    /** Whether over a whole breath's period, or while it is selected, any of {@code caster}'s auras shows. */
    private boolean auraShownAtSomeMoment(DefinedEnemyMob caster) {
        EnemyFrameBuilder chosen = new EnemyFrameBuilder(0, 0.0, Optional.of(caster), Set.of(), 0.0,
                new EnemyFrameBuilder.HeatSources(), EnemyFrameBuilder.AuraBreaths.none(),
                new EnemyFrameBuilder.EggCovers());
        caster.accept(chosen);
        boolean steady = chosen.buildOverlays().stream()
                .anyMatch(draw -> draw instanceof EnemyRingDraw ring && ring.look() != MarkerLook.SELECTION);
        boolean breathed = false;
        for (int tenth = 0; tenth < 100; tenth++) {
            breathed |= EnemyFrameBuilds.builtAt(caster, 0, tenth / 10.0).buildOverlays().stream()
                    .anyMatch(AuraBreathDraw.class::isInstance);
        }
        return steady || breathed;
    }

    @Test
    void aCastOnDeathIsDrawnWhereTheCasterWas() {
        DefinedEnemyMob martyr = EnemyFixtures.liveMob(this.world, casting("martyr", new OnDeathTrigger(),
                healAround(RADIUS_CELLS)));
        EnemyFixtures.tickEnemies(this.world, 1, 10);

        martyr.doDamage(LETHAL);
        martyr.doTick(11);

        assertThat(martyr.getX()).isPositive();
        assertThat(drawsOf(martyr, 12, CastReleaseDraw.class)).singleElement()
                .satisfies(release -> assertThat(release.centerX()).isEqualTo((float) martyr.getX()));
    }

    @Test
    void aReleaseTakesTheColourOfWhatItGave() {
        Map<EffectKind, AbilityAction> given = Map.of(
                EffectKind.SHIELD, new ApplyEffectAction(ShieldTemplate.untilBroken(10f), new RadiusTarget(RADIUS_CELLS)),
                EffectKind.SPRINTING, new ApplyEffectAction(new SprintTemplate(20), new SelfTarget()),
                EffectKind.INVISIBLE, new ApplyEffectAction(new InvisibleTemplate(20), new SelfTarget()),
                EffectKind.HASTENED, LeaveZoneAction.hasteGround(RADIUS_CELLS, 20));
        Map<EffectKind, DefinedEnemyMob> casters = new EnumMap<>(EffectKind.class);
        given.forEach((kind, action) -> casters.put(kind, EnemyFixtures.liveMob(this.world,
                casting(kind.name(), new PeriodicTrigger(CAST_TICK), action))));

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK);

        casters.forEach((kind, caster) -> assertThat(drawsOf(caster, CAST_TICK, CastReleaseDraw.class)).as(kind.name())
                .singleElement().satisfies(release -> assertThat(release.color())
                        .isEqualTo(EnemyFrameBuilder.markerLookFor(kind))));
    }

    @Test
    void theRingGrowsToTheAbilitysOwnReach() {
        float nearCells = 1.5f;
        float farCells = 3f;
        DefinedEnemyMob near = EnemyFixtures.liveMob(this.world, casting("near", new PeriodicTrigger(CAST_TICK),
                healAround(nearCells)));
        DefinedEnemyMob far = EnemyFixtures.liveMob(this.world, casting("far", new PeriodicTrigger(CAST_TICK),
                healAround(farCells)));

        EnemyFixtures.tickEnemies(this.world, 1, CAST_TICK);

        assertThat(drawsOf(near, CAST_TICK, CastReleaseDraw.class)).singleElement()
                .satisfies(release -> assertThat(release.radius()).isEqualTo(nearCells * BoardFixtures.SCALE));
        assertThat(drawsOf(far, CAST_TICK, CastReleaseDraw.class)).singleElement()
                .satisfies(release -> assertThat(release.radius()).isEqualTo(farCells * BoardFixtures.SCALE));
    }
}
