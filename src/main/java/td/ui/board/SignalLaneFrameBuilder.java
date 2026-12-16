package td.ui.board;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.MobMoments.Moment;
import td.enemy.MobSignals;
import td.path.PathPose;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.LampColors;
import td.ui.paint.MomentLength;
import td.ui.render.BlackoutBossDraw;
import td.ui.render.BlackoutPulseDraw;
import td.ui.render.BlackoutTouchDraw;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PlacedDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * What a mob that signals does to the lanes: their own light goes out as it enters and comes back by its phases, and
 * each of its signals runs out along all of them, a front widening from where it was sent that marks every enemy it
 * passes. On a board with no such mob it leaves the lanes as they are and builds nothing.
 */
final class SignalLaneFrameBuilder {

    /** How much of the lanes' light is out in each phase. */
    private static final float[] OUT = {0.8f, 0.6f, 0.35f, 0f};
    private static final int EASE_TICKS = MomentLength.SLOW.ticks();
    private static final float CELLS_A_TICK = 0.75f;
    private static final int RUN_TICKS = MomentLength.SLOW.ticks() + MomentLength.BEAT.ticks();
    private static final float TAIL_CELLS = 4f;
    private static final float STEP_CELLS = 0.36f;
    private static final float LEAST_STRENGTH = 0.04f;
    /** From how brightly lit a marker flares, and how much bigger it does. */
    private static final float LEAST_FLARE = 0.08f;
    private static final float FLARE_SIZE = 1.7f;
    private static final int TOUCH_TICKS = MomentLength.LONG.ticks();

    private final LaneSketch lanes;
    private final EnemyMob[] enemies;
    private final List<DefinedEnemyMob> signallers;
    private final int gameTime;
    private final float into;
    /** The signals that run out along the lanes in this frame. */
    private final List<Front> fronts;

    SignalLaneFrameBuilder(LaneSketch lanes, EnemyMob[] enemies, int gameTime, double interpolationAlpha) {
        this.lanes = lanes;
        this.enemies = enemies;
        this.signallers = signallersAmong(enemies);
        this.gameTime = gameTime;
        this.into = (float) interpolationAlpha;
        this.fronts = this.signallers.isEmpty() ? List.of() : this.fronts();
    }

    /** Those of {@code enemies} that signal; read without a stream, and with no list where none does. */
    private static List<DefinedEnemyMob> signallersAmong(EnemyMob[] enemies) {
        List<DefinedEnemyMob> found = List.of();
        for (EnemyMob enemy : enemies) {
            DefinedEnemyMob mob = enemy.accept(EnemyMobVisitor.AS_DEFINED);
            if (mob.appearance().mechanic(MobSignals.class).isPresent()) {
                if (found.isEmpty()) {
                    found = new ArrayList<>();
                }
                found.add(mob);
            }
        }
        return found;
    }

    /** {@code markers} as far as the lanes are lit, each flaring in the colour of a signal that passes it. */
    List<PathMarkerDraw> lit(List<PathMarkerDraw> markers) {
        if (this.signallers.isEmpty()) {
            return markers;
        }
        float out = 0f;
        for (DefinedEnemyMob signaller : this.signallers) {
            out = Math.max(out, this.out(signaller));
        }
        List<Front> fronts = this.fronts;
        if (out <= 0f && fronts.isEmpty()) {
            return markers;
        }
        List<PathMarkerDraw> lit = new ArrayList<>(markers.size());
        for (PathMarkerDraw marker : markers) {
            lit.add(this.lit(marker, out, fronts));
        }
        return lit;
    }

    /** {@code marker} flaring in the colour of the signal that passes it, or as far as its lane is lit. */
    private PathMarkerDraw lit(PathMarkerDraw marker, float out, List<Front> fronts) {
        for (Front front : fronts) {
            float passing = front.lights(marker.x(), marker.y(), this.cell());
            if (passing > LEAST_FLARE) {
                return marker.flaring(LampColors.of(front.lamp()), marker.size() * FLARE_SIZE, Math.min(1f, passing * 1.5f));
            }
        }
        return marker.withStrength(marker.strength() * (1f - out));
    }

    private float cell() {
        return this.lanes.level().board().scale();
    }

    private float out(DefinedEnemyMob signaller) {
        int phase = Math.min(signaller.appearance().phase().shown(), OUT.length - 1);
        if (signaller.isDead()) {
            return signaller.fate() == EnemyInspection.Fate.KILLED
                    ? OUT[phase] * (1f - (float) Easing.inOut(Math.max(0f, this.since(signaller, Moment.DEATH)) / EASE_TICKS)) : 0f;
        }
        float since = this.since(signaller, Moment.PHASE_BEGAN);
        if (since < 0f) {
            return 0f;
        }
        float from = phase == 0 ? 0f : OUT[phase - 1];
        float eased = (float) Easing.inOut(since / EASE_TICKS);
        // They gutter as they go out.
        boolean gutters = phase == 0 && since < EASE_TICKS && Math.sin(since * 1.9) * Math.sin(since * 0.7) < 0;
        return from + (OUT[phase] - from) * (gutters ? 0.25f * eased : eased);
    }

    private float since(DefinedEnemyMob signaller, Moment moment) {
        OptionalInt since = signaller.moments().ticksSince(moment, this.gameTime);
        return since.isPresent() ? since.getAsInt() + this.into : -1f;
    }

    /** The signals that run out along the lanes now. */
    private List<Front> fronts() {
        List<Front> fronts = new ArrayList<>();
        for (DefinedEnemyMob signaller : this.signallers) {
            if (signaller.isDead()) {
                float since = this.since(signaller, Moment.DEATH);
                if (since >= 0f && since < RUN_TICKS && signaller.fate() == EnemyInspection.Fate.KILLED) {
                    fronts.add(new Front(BlackoutBossDraw.HOST_LIGHT, new Vec2(signaller.getX(), signaller.getY()), since));
                }
                continue;
            }
            Optional<MobSignals.Sent> last = lastOf(signaller);
            if (last.isPresent() && last.get().abroad() && this.gameTime - last.get().tick() < RUN_TICKS) {
                MobSignals.Sent sent = last.get();
                fronts.add(new Front(sent.arm(), sent.from(), this.gameTime - sent.tick() + this.into));
            }
        }
        return fronts;
    }

    private static Optional<MobSignals.Sent> lastOf(DefinedEnemyMob signaller) {
        Optional<MobSignals> signals = signaller.appearance().mechanic(MobSignals.class);
        return signals.isPresent() ? signals.get().last() : Optional.empty();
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
        if (this.signallers.isEmpty()) {
            return List.of();
        }
        List<PlacedDraw> draws = new ArrayList<>();
        for (Front front : this.fronts) {
            draws.add(this.pulse(front));
        }
        for (DefinedEnemyMob signaller : this.signallers) {
            Optional<MobSignals.Sent> last = lastOf(signaller);
            if (!signaller.isDead() && last.isPresent()) {
                this.addTouches(draws, signaller, last.get());
            }
        }
        return draws;
    }

    private void addTouches(List<PlacedDraw> draws, DefinedEnemyMob signaller, MobSignals.Sent sent) {
        float since = this.gameTime - sent.tick() + this.into;
        if (since >= RUN_TICKS + TOUCH_TICKS) {
            return;
        }
        if (!sent.abroad()) {
            this.addTouch(draws, sent, signaller, since);
            return;
        }
        for (EnemyMob enemy : this.enemies) {
            if (enemy.validTarget()) {
                this.addTouch(draws, sent, enemy, since);
            }
        }
    }

    private void addTouch(List<PlacedDraw> draws, MobSignals.Sent sent, EnemyMob enemy, float since) {
        double away = Math.hypot(enemy.getX() - sent.from().x(), enemy.getY() - sent.from().y());
        float share = (since - (float) (away / (CELLS_A_TICK * this.cell()))) / TOUCH_TICKS;
        if (share >= 0f && share < 1f) {
            draws.add(PlacedDraw.of(new BlackoutTouchDraw(sent.arm(), (float) enemy.getX(), (float) enemy.getY(), share),
                    (float) enemy.getY()));
        }
    }

    private PlacedDraw pulse(Front front) {
        float cell = this.cell();
        double step = STEP_CELLS * cell;
        List<BlackoutPulseDraw.Glint> glints = new ArrayList<>();
        for (LaneSketch.Course course : this.lanes.courses()) {
            for (int stretch = 0; stretch * step < course.line().totalLength(); stretch++) {
                PathPose pose = course.line().poseAt(stretch * step);
                float lit = front.lights(pose.position().x(), pose.position().y(), cell);
                if (lit > LEAST_STRENGTH) {
                    glints.add(new BlackoutPulseDraw.Glint((float) pose.position().x(), (float) pose.position().y(),
                            (float) (Math.cos(pose.facingRadians()) * step), (float) (Math.sin(pose.facingRadians()) * step),
                            lit, stretch % 2 == 0));
                }
            }
        }
        return PlacedDraw.of(new BlackoutPulseDraw(front.lamp(), glints), (float) front.from().y());
    }
}
