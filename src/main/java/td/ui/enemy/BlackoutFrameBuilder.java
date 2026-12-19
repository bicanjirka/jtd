package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.CastEnd;
import td.enemy.CastOutcome;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobAppearance;
import td.enemy.MobMoments.Moment;
import td.enemy.MobSignals;
import td.path.ArcLengthPath;
import td.path.PathPose;
import td.ui.paint.BoardProjection;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.paint.Noise;
import td.ui.render.BlackoutArmDraw;
import td.ui.render.BlackoutBeamDraw;
import td.ui.render.BlackoutBossDraw;
import td.ui.render.BlackoutLightDraw;
import td.ui.render.BlackoutLostArmDraw;
import td.ui.render.BlackoutPulseDraw;
import td.ui.render.BlackoutShieldDraw;
import td.ui.render.BlackoutWreckDraw;
import td.ui.render.BossDraw;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes the arms of the Blackout, each with its lamp: the next to signal blinks, rises as it is cast and flares as
 * it is sent, or drops and spits if it is broken. An arm it lost lies where it fell, its lamp lit, until the wave is
 * over. As it calls a squad a light runs down its lane to where that comes from; its mast falls as it dies.
 */
final class BlackoutFrameBuilder implements BossBody {

    private static final int SENT_TICKS = MomentLength.BEAT.ticks();
    private static final int BROKEN_TICKS = MomentLength.LONG.ticks();
    private static final int TEARS_TICKS = MomentLength.BEAT.ticks();
    private static final int CALL_TICKS = 3 * MomentLength.BEAT.ticks();
    private static final int ENTERS_TICKS = 3 * MomentLength.BEAT.ticks();
    private static final int FOLDS_TICKS = MomentLength.LONG.ticks();
    private static final int BURST_TICKS = MomentLength.SLOW.ticks();
    private static final int HIT_TICKS = MomentLength.BLINK.ticks();
    private static final double SHIELD_UP = BlackoutPoses.TOP + 0.6;
    private static final float STEADY = 0.42f;
    private static final float SHOULDER_CELLS = 0.36f;
    private static final float BLINK_RATE = 8f;
    private static final float POOL_CELLS = 2.8f;
    /** How long a call's light on its lane is, and how far apart it is lit, in cells. */
    private static final float RUN_CELLS = 4f;
    private static final float RUN_STEP_CELLS = 0.3f;
    /** Where each arm comes to lie, in cells from where its boss stood. */
    private static final float[][] LIES = {{-0.35f, 0.3f}, {-0.3f, -0.2f}, {0.4f, 0.15f}};

    /** Its arms are painted over one body, whichever are left. */
    @Override
    public int wears(DefinedEnemyMob mob) {
        return 0;
    }

    @Override
    public boolean showsShield(DefinedEnemyMob mob) {
        return true;
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        Optional<MobSignals> kept = fight.mob().appearance().mechanic(MobSignals.class);
        if (kept.isEmpty()) {
            return List.of();
        }
        MobSignals signals = kept.get();
        List<BossDraw> draws = new ArrayList<>();
        this.addLost(draws, fight, signals, at.seconds());
        this.addCall(draws, fight);
        Optional<CastWindUp> cast = fight.mob().moments().casting().windUp();
        int lamp = cast.isPresent() ? signals.turn().orElse(0) : signals.next();
        float strength = cast.isPresent() ? 0.35f + 0.5f * cast.get().fill() : 0.14f + 0.24f * blink(at.seconds());
        draws.add(new BlackoutLightDraw(lamp, at.x(), footY, POOL_CELLS * fight.mob().cellSize(), strength * at.signAlpha()));
        this.addShield(draws, fight, at, footY);
        BlackoutArmDraw arm = arm(fight, signals, at, footY, lamp);
        Optional<BlackoutBeams.Beam> beam = BlackoutBeams.sweeping(fight, signals, lamp, at.seconds());
        if (beam.isPresent()) {
            BlackoutBeamDraw thrown = beam.get().from((float) arm.handX(), (float) arm.handY(), arm.cell(), at.signAlpha());
            draws.add(thrown);
            draws.add(thrown.over());
        }
        return draws;
    }

    private void addShield(List<BossDraw> draws, BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        float broken = fight.shieldBroken();
        boolean holds = mob.hasEffect(EffectKind.SHIELD);
        if (!holds && (broken < 0f || broken >= 1f)) {
            return;
        }
        float left = holds ? 0.5f + 0.5f * mob.appearance().shield().remaining() / Math.max(1f, mob.appearance().shield().max()) : 1f - broken;
        float flash = holds ? fight.flash(Moment.SHIELD_HIT, HIT_TICKS) : 1f - broken;
        draws.add(new BlackoutShieldDraw(at.x(), footY, (float) (SHIELD_UP * BoardProjection.LIFT * mob.getBodyScale()),
                left * at.signAlpha(), Math.clamp(flash, 0f, 1f)));
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        Optional<MobSignals> kept = fight.mob().appearance().mechanic(MobSignals.class);
        if (kept.isEmpty()) {
            return List.of();
        }
        MobSignals signals = kept.get();
        int lost = signals.lost().size();
        List<BossDraw> draws = new ArrayList<>();
        for (int arm = lost; arm < lost + signals.left(); arm++) {
            draws.add(arm(fight, signals, at, footY, arm));
        }
        return draws;
    }

    private static BlackoutArmDraw arm(BossFight fight, MobSignals signals, EnemyStatusSpot at, float footY, int arm) {
        DefinedEnemyMob mob = fight.mob();
        boolean itsTurn = signals.turn().isPresent() && signals.turn().getAsInt() == arm;
        float raised = 0f;
        float lit = STEADY;
        float flare = 0f;
        float sparks = 1f;
        Optional<CastWindUp> cast = mob.moments().casting().windUp();
        Optional<CastEnd> ended = mob.moments().casting().endedWithin(fight.gameTime(), BossFight.ANY_TIME);
        if (cast.isPresent() && itsTurn) {
            raised = (float) Easing.inOut(cast.get().fill() * 1.4);
            lit = STEADY + (1f - STEADY) * cast.get().fill();
        } else if (cast.isEmpty() && itsTurn && ended.isPresent()) {
            float since = fight.gameTime() - ended.get().tick() + fight.into();
            if (ended.get().outcome() == CastOutcome.BROKEN) {
                sparks = Math.min(1f, since / BROKEN_TICKS);
                lit = since < BROKEN_TICKS && Noise.of((int) (since * 2)) > 0.6 ? 0.5f * (1f - sparks) : 0f;
                raised = -0.8f * (float) Easing.out(sparks * 3);
            } else {
                flare = Math.max(0f, 1f - since / SENT_TICKS);
                raised = (float) Easing.inOut(flare);
                lit = Math.max(STEADY, flare);
            }
        } else if (cast.isEmpty() && signals.next() == arm) {
            lit = 0.2f + 0.75f * blink(at.seconds());
        }
        boolean next = arm == signals.lost().size() && signals.left() > 1;
        float left = mob.appearance().phase().left();
        float out = (arm < BlackoutBossDraw.LAMPS / 2 ? -1f : 1f) * SHOULDER_CELLS * mob.cellSize();
        return new BlackoutArmDraw(arm, at.x() + out, shoulder(mob, footY, arm), mob.cellSize(), raised, lit, flare, sparks,
                next ? (1f - left) * (1f - left) : 0f, at.seconds(), at.signAlpha());
    }

    private static float blink(float seconds) {
        return (float) Easing.inOut(0.5 + 0.5 * Math.sin(seconds * BLINK_RATE));
    }

    /** How high on the screen the shoulder of {@code arm} is: those to the sides of the board first and last hang higher. */
    private static float shoulder(DefinedEnemyMob mob, float footY, int arm) {
        double z = arm == 0 || arm == BlackoutBossDraw.LAMPS - 1 ? BlackoutPoses.UPPER : BlackoutPoses.LOWER;
        return footY - (float) (z * BoardProjection.LIFT * mob.getBodyScale());
    }

    private void addLost(List<BossDraw> draws, BossFight fight, MobSignals signals, float seconds) {
        DefinedEnemyMob mob = fight.mob();
        List<MobSignals.LostArm> lost = signals.lost();
        float cell = mob.cellSize();
        for (int arm = 0; arm < lost.size(); arm++) {
            MobSignals.LostArm from = lost.get(arm);
            float fall = Math.clamp((fight.gameTime() + fight.into() - from.tick()) / TEARS_TICKS, 0f, 1f);
            float restX = (float) from.x() + LIES[arm][0] * cell;
            float restY = (float) from.y() + LIES[arm][1] * cell;
            float startX = (float) from.x() + Math.signum(LIES[arm][0]) * 0.4f * cell;
            float startY = shoulder(mob, (float) from.y(), arm);
            float y = startY + (restY - startY) * fall * fall - 0.5f * cell * 4 * fall * (1 - fall) * (1 - fall);
            draws.add(new BlackoutLostArmDraw(arm, startX + (restX - startX) * fall, y, fall, seconds));
        }
    }

    /** The light that calls a squad runs back down its lane, and where the lane begins answers. */
    private void addCall(List<BossDraw> draws, BossFight fight) {
        float since = fight.since(Moment.PHASE_BEGAN, CALL_TICKS + ENTERS_TICKS);
        MobAppearance seen = fight.mob().appearance();
        Optional<ArcLengthPath> course = seen.course();
        if (since < 0f || course.isEmpty()) {
            return;
        }
        float cell = fight.mob().cellSize();
        double head = seen.walked(fight.into()) * (1 - Easing.inOut(since / CALL_TICKS));
        List<BlackoutPulseDraw.Glint> glints = new ArrayList<>();
        for (float back = 0f; back < RUN_CELLS && since < CALL_TICKS; back += RUN_STEP_CELLS) {
            double along = head + back * cell;
            if (along < seen.walked(fight.into())) {
                PathPose pose = course.get().poseAt(along);
                glints.add(new BlackoutPulseDraw.Glint((float) pose.position().x(), (float) pose.position().y(),
                        (float) Math.cos(pose.facingRadians()) * RUN_STEP_CELLS * cell,
                        (float) Math.sin(pose.facingRadians()) * RUN_STEP_CELLS * cell,
                        1f - back / RUN_CELLS, glints.size() % 2 == 0));
            }
        }
        draws.add(new BlackoutPulseDraw(BlackoutBossDraw.HOST_LIGHT, glints));
        float answers = 1f - Math.abs(since - CALL_TICKS) / ENTERS_TICKS;
        PathPose gate = course.get().poseAt(0);
        draws.add(new BlackoutLightDraw(BlackoutBossDraw.HOST_LIGHT, (float) gate.position().x(), (float) gate.position().y(),
                POOL_CELLS * cell, 0.9f * Math.max(0f, answers)));
    }

    @Override
    public int collapseTicks() {
        return FOLDS_TICKS + BURST_TICKS;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        float since = fight.since(Moment.DEATH, BossFight.ANY_TIME);
        Optional<MobSignals> signals = fight.mob().appearance().mechanic(MobSignals.class);
        if (since < 0f || signals.isEmpty()) {
            return List.of();
        }
        List<BossDraw> draws = new ArrayList<>();
        this.addLost(draws, fight, signals.get(), since / TickRate.TICKS_PER_SECOND);
        float cell = fight.mob().cellSize();
        int side = Math.cos(fight.mob().appearance().headingRadians()) < 0 ? -1 : 1;
        float burst = Math.clamp((since - FOLDS_TICKS) / BURST_TICKS, 0f, 1f);
        float folded = Math.min(1f, since / FOLDS_TICKS);
        float top = shoulder(fight.mob(), footY, 0);
        BlackoutBeams.addLast(draws, x, top + (footY - 0.5f * cell - top) * folded * folded, cell, since);
        draws.add(new BlackoutWreckDraw(x, footY, side, folded, burst));
        return draws;
    }
}
