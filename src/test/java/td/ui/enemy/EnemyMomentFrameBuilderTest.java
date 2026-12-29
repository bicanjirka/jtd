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
import td.ui.render.BoardReadouts;
import td.ui.render.CastGatherDraw;
import td.ui.render.CastReleaseDraw;
import td.ui.render.EnemyBeltDraw;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.EnemyRimDraw;
import td.ui.render.EnemyRingDraw;
import td.ui.render.MarkerLook;
import td.ui.render.Underpasses;
import td.world.GameWorld;

import java.util.EnumMap;
import java.util.LinkedHashMap;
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
    private static final String BELT = "belt";
    private static final String STEADY_AURA = "steady aura";
    private static final String STEADY_DISRUPTION = "steady disruption";
    private static final String BOON_RIM = "boon rim";
    private static final String ALLY_LIT = "ally lit by its aura";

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
                new EnemyFrameBuilder.HexMarks(), BoardReadouts.ON,
                Map.of(), BossGround.none(), Underpasses.none(), Drenching.none());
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
                        .isEqualTo(EffectMarkerLooks.of(kind))));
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

    @Test
    void nothingAHiddenCastersCastsAurasAndBoonsDrawIsStrongerThanItsOtherSignsLetShow() {
        Map<String, Float> inView = this.strongestOfACaster(false);
        Map<String, Float> hidden = this.strongestOfACaster(true);
        float faintness = hidden.get(BELT) / inView.get(BELT);

        assertThat(faintness).isLessThan(1f);
        assertThat(inView).containsKeys(CastGatherDraw.class.getSimpleName(), CastReleaseDraw.class.getSimpleName(),
                AuraBreathDraw.class.getSimpleName(), STEADY_AURA, STEADY_DISRUPTION, BOON_RIM, ALLY_LIT);
        inView.forEach((drawn, strongest) -> assertThat(hidden.getOrDefault(drawn, 0f)).as(drawn)
                .isLessThanOrEqualTo(faintness * strongest + 1e-6f));
    }

    /**
     * The strongest each kind of draw of a caster's casts, auras and boons shows over two of its casts and a whole breath
     * of its aura, selected and not, and the strength of its belt: hidden, or in full view.
     */
    private Map<String, Float> strongestOfACaster(boolean hidden) {
        GameWorld board = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob caster = EnemyFixtures.liveMob(board, windingUp("caster", healAround(RADIUS_CELLS), WIND_UP_TICKS)
                .withDisruption(new DisruptionAura(RADIUS_CELLS, 0.3f, 0.2f)).withBaseSpeed(0f));
        DefinedEnemyMob ally = EnemyFixtures.liveMob(board, EnemyFixtures.simpleDefinition("ally").withBaseSpeed(0f));
        caster.applyEffect(Effect.sprinting(100_000, DamageSink.none()));
        caster.applyEffect(Effect.vulnerable(1, 100_000, DamageSink.none()));
        if (hidden) {
            caster.applyEffect(Effect.invisible(100_000, DamageSink.none()));
        }
        int settled = EnemyBadgeFrameBuilder.CLOAK_FADE_DURATION_TICKS + 1;
        EnemyFixtures.tickEnemies(board, 1, settled);
        Map<String, Float> strongest = new LinkedHashMap<>();
        for (int t = settled + 1; t <= settled + 2 * INTERVAL_TICKS; t++) {
            EnemyFixtures.tickEnemies(board, t, t);
            double seconds = (t - settled) * 0.1;
            for (Optional<EnemyMob> selected : List.of(Optional.<EnemyMob>empty(), Optional.<EnemyMob>of(caster))) {
                EnemyFrameBuilder.AuraBreaths breaths = EnemyFrameBuilder.AuraBreaths.of(board.enemies().getEnemies(),
                        selected, t, 0.0, seconds);
                for (DefinedEnemyMob drawn : List.of(caster, ally)) {
                    EnemyFrameBuilder frame = new EnemyFrameBuilder(t, 0.0, selected, Set.of(), seconds,
                            new EnemyFrameBuilder.HeatSources(), breaths, new EnemyFrameBuilder.HexMarks(), BoardReadouts.ON,
                Map.of(), BossGround.none(), Underpasses.none(), Drenching.none());
                    drawn.accept(frame);
                    frame.buildOverlays().forEach(draw -> record(strongest, draw, drawn == ally));
                }
            }
        }
        return strongest;
    }

    private static void record(Map<String, Float> strongest, EnemyOverlayDraw draw, boolean onTheAlly) {
        switch (draw) {
            case CastGatherDraw gather -> strongest.merge(CastGatherDraw.class.getSimpleName(), gather.alpha(), Math::max);
            case CastReleaseDraw release -> strongest.merge(CastReleaseDraw.class.getSimpleName(), release.alpha(), Math::max);
            case AuraBreathDraw breath -> strongest.merge(AuraBreathDraw.class.getSimpleName(), breath.alpha(), Math::max);
            case EnemyRingDraw ring when ring.look() == MarkerLook.DISRUPTION ->
                    strongest.merge(STEADY_DISRUPTION, ring.alpha(), Math::max);
            case EnemyRingDraw ring when ring.look() != MarkerLook.SELECTION ->
                    strongest.merge(STEADY_AURA, ring.alpha(), Math::max);
            case EnemyRimDraw rim when onTheAlly -> strongest.merge(ALLY_LIT, rim.alpha(), Math::max);
            case EnemyRimDraw rim -> strongest.merge(BOON_RIM, rim.alpha(), Math::max);
            case EnemyBeltDraw belt when !onTheAlly -> strongest.merge(BELT, belt.alpha(), Math::max);
            default -> {
            }
        }
    }
}
