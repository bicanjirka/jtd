package td.ui.board;

import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments.Moment;
import td.enemy.MobSignals;
import td.path.ArcLengthPath;
import td.path.PathPose;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BlackoutBossDraw;
import td.ui.render.BlackoutPulseDraw;
import td.ui.render.BlackoutTouchDraw;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PlacedDraw;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;

/**
 * What the Blackout does to the lanes: their own light goes out as it enters and comes back by its phases, and each of
 * its signals runs out along all of them, a front widening from where it was sent that marks every enemy it passes.
 */
final class BlackoutLanes {

    /** How much of the lanes' light is out in each phase. */
    private static final float[] OUT = {0.8f, 0.6f, 0.35f, 0f};
    private static final int EASE_TICKS = MomentLength.SLOW.ticks();
    private static final float CELLS_A_TICK = 0.75f;
    private static final int RUN_TICKS = 34;
    private static final float TAIL_CELLS = 4f;
    private static final float STEP_CELLS = 0.36f;
    private static final float LEAST_STRENGTH = 0.04f;
    /** From how brightly lit a marker flares, and how much bigger it does. */
    private static final float LEAST_FLARE = 0.08f;
    private static final float FLARE_SIZE = 1.7f;
    private static final int TOUCH_TICKS = MomentLength.LONG.ticks();

    private final LoadedLevel level;
    private final EnemyMob[] enemies;
    private final List<DefinedEnemyMob> bosses;
    private final int gameTime;
    private final float into;

    BlackoutLanes(LoadedLevel level, EnemyMob[] enemies, int gameTime, double interpolationAlpha) {
        this.level = level;
        this.enemies = enemies;
        this.bosses = Arrays.stream(enemies).map(mob -> mob.accept(EnemyMobVisitor.AS_DEFINED))
                .filter(mob -> mob.definition().archetype() == BodyArchetype.BLACKOUT).toList();
        this.gameTime = gameTime;
        this.into = (float) interpolationAlpha;
    }

    /** The markers of the lanes, as far as these are lit. */
    List<PathMarkerDraw> markers(double animationSeconds) {
        List<PathMarkerDraw> markers = new ArrayList<>();
        for (PathRuntime lane : this.level.paths()) {
            markers.addAll(PathMarkerFrameBuilder.build(lane.path(), lane.color(), this.level.board().scale(), animationSeconds));
        }
        float out = this.bosses.stream().map(this::out).max(Float::compare).orElse(0f);
        List<Front> fronts = this.fronts();
        return out <= 0f && fronts.isEmpty() ? markers : markers.stream().map(marker -> this.lit(marker, out, fronts)).toList();
    }

    /** {@code marker} flaring in the colour of the signal that passes it, or as far as its lane is lit. */
    private PathMarkerDraw lit(PathMarkerDraw marker, float out, List<Front> fronts) {
        for (Front front : fronts) {
            float passing = front.lights(marker.x(), marker.y(), this.level.board().scale());
            if (passing > LEAST_FLARE) {
                return marker.flaring(BlackoutBossDraw.colorOf(front.lamp()), marker.size() * FLARE_SIZE, Math.min(1f, passing * 1.5f));
            }
        }
        return marker.withStrength(marker.strength() * (1f - out));
    }

    private float out(DefinedEnemyMob boss) {
        int phase = Math.min(boss.appearance().phase().shown(), OUT.length - 1);
        if (boss.isDead()) {
            return boss.fate() == EnemyInspection.Fate.KILLED
                    ? OUT[phase] * (1f - (float) Easing.inOut(Math.max(0f, this.since(boss, Moment.DEATH)) / EASE_TICKS)) : 0f;
        }
        float since = this.since(boss, Moment.PHASE_BEGAN);
        if (since < 0f) {
            return 0f;
        }
        float from = phase == 0 ? 0f : OUT[phase - 1];
        float eased = (float) Easing.inOut(since / EASE_TICKS);
        // They gutter as they go out.
        boolean gutters = phase == 0 && since < EASE_TICKS && Math.sin(since * 1.9) * Math.sin(since * 0.7) < 0;
        return from + (OUT[phase] - from) * (gutters ? 0.25f * eased : eased);
    }

    private float since(DefinedEnemyMob boss, Moment moment) {
        OptionalInt since = boss.moments().ticksSince(moment, this.gameTime);
        return since.isPresent() ? since.getAsInt() + this.into : -1f;
    }

    /** The signals that run out along the lanes now. */
    private List<Front> fronts() {
        List<Front> fronts = new ArrayList<>();
        for (DefinedEnemyMob boss : this.bosses) {
            if (boss.isDead()) {
                float since = this.since(boss, Moment.DEATH);
                if (since >= 0f && since < RUN_TICKS && boss.fate() == EnemyInspection.Fate.KILLED) {
                    fronts.add(new Front(BlackoutBossDraw.HOST_LIGHT, new Vec2(boss.getX(), boss.getY()), since));
                }
            } else {
                boss.appearance().mechanic(MobSignals.class).flatMap(MobSignals::last).filter(sent -> sent.abroad() && this.gameTime - sent.tick() < RUN_TICKS)
                        .ifPresent(sent -> fronts.add(new Front(sent.arm(), sent.from(), this.gameTime - sent.tick() + this.into)));
            }
        }
        return fronts;
    }

    /** A signal of {@code lamp}, {@code since} ticks out of {@code from}. */
    private record Front(int lamp, Vec2 from, float since) {

        /** How brightly it lights the place at ({@code x}, {@code y}), 0 to 1: most at its front, less behind. */
        float lights(double x, double y, float cell) {
            double behind = (this.since * CELLS_A_TICK - Math.hypot(x - this.from.x(), y - this.from.y()) / cell) / TAIL_CELLS;
            return behind < 0 || behind > 1 ? 0f : (float) Math.pow(1 - behind, 1.5) * (1f - 0.5f * this.since / RUN_TICKS);
        }
    }

    /** The signals on their way, and where they reach enemies. */
    List<PlacedDraw> signals() {
        List<PlacedDraw> draws = new ArrayList<>();
        this.fronts().forEach(front -> draws.add(this.pulse(front)));
        this.bosses.stream().filter(boss -> !boss.isDead()).forEach(boss -> boss.appearance().mechanic(MobSignals.class)
                .flatMap(MobSignals::last).ifPresent(sent -> this.addTouches(draws, boss, sent)));
        return draws;
    }

    private void addTouches(List<PlacedDraw> draws, DefinedEnemyMob boss, MobSignals.Sent sent) {
        float since = this.gameTime - sent.tick() + this.into;
        if (since >= RUN_TICKS + TOUCH_TICKS) {
            return;
        }
        if (!sent.abroad()) {
            this.addTouch(draws, sent, boss, since);
            return;
        }
        for (EnemyMob enemy : this.enemies) {
            if (enemy.validTarget()) {
                this.addTouch(draws, sent, enemy, since);
            }
        }
    }

    private void addTouch(List<PlacedDraw> draws, MobSignals.Sent sent, EnemyMob enemy, float since) {
        float cell = this.level.board().scale();
        double away = Math.hypot(enemy.getX() - sent.from().x(), enemy.getY() - sent.from().y());
        float share = (since - (float) (away / (CELLS_A_TICK * cell))) / TOUCH_TICKS;
        if (share >= 0f && share < 1f) {
            draws.add(PlacedDraw.of(new BlackoutTouchDraw(sent.arm(), (float) enemy.getX(), (float) enemy.getY(), cell, share),
                    (float) enemy.getY()));
        }
    }

    private PlacedDraw pulse(Front front) {
        float cell = this.level.board().scale();
        double step = STEP_CELLS * cell;
        List<BlackoutPulseDraw.Glint> glints = new ArrayList<>();
        this.level.paths().forEach(lane -> ArcLengthPath.of(lane.path()).ifPresent(line -> {
            for (int stretch = 0; stretch * step < line.totalLength(); stretch++) {
                PathPose pose = line.poseAt(stretch * step);
                float lit = front.lights(pose.position().x(), pose.position().y(), cell);
                if (lit > LEAST_STRENGTH) {
                    glints.add(new BlackoutPulseDraw.Glint((float) pose.position().x(), (float) pose.position().y(),
                            (float) (Math.cos(pose.facingRadians()) * step), (float) (Math.sin(pose.facingRadians()) * step),
                            lit, stretch % 2 == 0));
                }
            }
        }));
        return PlacedDraw.of(new BlackoutPulseDraw(front.lamp(), cell, glints), (float) front.from().y());
    }
}
