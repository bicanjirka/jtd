package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobAppearance;
import td.enemy.MobMoments.Moment;
import td.enemy.RunShadow;
import td.enemy.RunTrail;
import td.path.ArcLengthPath;
import td.path.PathPose;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.AffixLook;
import td.ui.render.BossDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.LastLapBurstDraw;
import td.ui.render.LastLapBurstDraw.Piece;
import td.ui.render.LastLapFallDraw;
import td.ui.render.LastLapLineDraw;
import td.ui.render.LastLapShadowDraw;
import td.ui.render.LastLapTailDraw;
import td.ui.render.RankLook;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes what the Last Lap has round it: the line it leaves where nothing held it, the scarf that grows with each
 * wound, the shadow it chases, and the line burning down to it as it falls.
 */
final class LastLapFrameBuilder implements BossBody {

    private static final double HOT_TICKS = MomentLength.LONG.ticks();
    private static final float SCARF_CELLS = 0.9f;
    private static final float SCARF_MARK_CELLS = 0.3f;
    private static final int SCARF_POINTS = 16;
    private static final double SCARF_WAVE_CELLS = 0.15;
    private static final double NECK = 0.95;
    private static final double TRAILS = 0.4;
    private static final int ECHOES = 2;
    private static final double ECHO_TICKS = MomentLength.BEAT.ticks() / 4.0;
    private static final double NEAR_CELLS = 3;
    private static final int BURST_TICKS = MomentLength.LONG.ticks();
    private static final float BURST_CELLS = 1.8f;
    private static final int FALL_TICKS = MomentLength.LINGER.ticks() + MomentLength.SLOW.ticks();
    private static final double TUMBLE_CELLS = 2.2;
    private static final double TUMBLES = 0.3;
    private static final double LIT = 0.06;
    private static final double BURNT = 0.66;

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        addLine(draws, fight);
        double stands = stands(fight);
        double hot = pace(fight) * HOT_TICKS;
        int heat = heat(fight) + 1;
        add(draws, line(fight, stands - hot, stands), heat, false);
        draws.add(tail(fight, at, footY));
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        MobAppearance seen = fight.mob().appearance();
        EnemyBodyDraw body = EnemyBodyFrameBuilder.drawn(EnemyLook.LAST_LAP, fight.mob(), at.x(), footY, seen.headingRadians(),
                fight.mob().getBodyScale(), 0f, fight.into());
        Optional<ArcLengthPath> course = seen.course();
        if (course.isPresent()) {
            addLost(draws, fight, course.get());
        }
        if (seen.errand().isAway()) {
            addLine(draws, fight);
            return draws;
        }
        if (course.isPresent()) {
            addShadow(draws, fight, at, course.get());
        }
        addBurst(draws, Piece.CAUGHT, fight, Moment.SHADOW_CAUGHT, body);
        float hurt = fight.since(Moment.TENTH_LOST, BURST_TICKS);
        if (hurt >= 0f) {
            Vec2 from = seen.stoodBack(seen.walked(1.0) - seen.walkedBefore((int) hurt));
            addBurst(draws, Piece.HURT, fight, Moment.TENTH_LOST, moved(body, from));
        }
        draws.addAll(fight.shed(at.x(), footY));
        return draws;
    }

    @Override
    public int collapseTicks() {
        return FALL_TICKS;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        float share = fight.fallen(FALL_TICKS);
        Optional<ArcLengthPath> course = fight.mob().appearance().course();
        return share < 0f || course.isEmpty() ? List.of() : fallen(fight, course.get(), share, x, footY);
    }

    private static List<BossDraw> fallen(BossFight fight, ArcLengthPath course, float share, float x, float footY) {
        MobAppearance seen = fight.mob().appearance();
        double lap = lapOf(course, seen.piece());
        double lies = Math.min(lap, seen.walkedInPiece() + TUMBLE_CELLS * fight.mob().cellSize() * Easing.out(share / TUMBLES));
        double left = 1 - Easing.clamp01((share - LIT) / (BURNT - LIT));
        List<BossDraw> draws = new ArrayList<>();
        List<Vec2> burning = new ArrayList<>();
        if (left > 0) {
            List<LastLapLineDraw.Stretch> line = new ArrayList<>(line(fight, lies - lies * left, lies));
            line.addAll(line(fight, lies, lies + (lap - lies) * left));
            add(draws, line, heat(fight), true);
            double start = course.pieceStart(seen.piece());
            burning.add(course.poseAt(start + lies - lies * left).position());
            burning.add(course.poseAt(start + lies + (lap - lies) * left).position());
        }
        PathPose pose = course.poseAt(course.heldOnPiece(seen.piece(), course.pieceStart(seen.piece()) + lies));
        EnemyBodyDraw body = EnemyBodyFrameBuilder.drawn(EnemyLook.LAST_LAP, fight.mob(), x, footY, pose.facingRadians(),
                fight.mob().getBodyScale(), 0f, 1.0);
        draws.add(new LastLapFallDraw(moved(body, pose.position()), burning, share));
        return draws;
    }

    /** The whole of its line; as it breaks into a phase, the line catches from the entrance on. */
    private static void addLine(List<BossDraw> draws, BossFight fight) {
        Optional<ArcLengthPath> course = fight.mob().appearance().course();
        double lap = course.isPresent() ? lapOf(course.get(), fight.mob().appearance().piece()) : 0.0;
        double caught = Easing.inOut(fight.turned());
        int heat = heat(fight);
        if (heat == 0 || caught >= 1) {
            add(draws, line(fight, 0, lap), heat, true);
            return;
        }
        add(draws, line(fight, caught * lap, lap), heat - 1, true);
        add(draws, line(fight, 0, caught * lap), heat, true);
        add(draws, line(fight, caught * lap - fight.mob().cellSize(), caught * lap), heat + 1, false);
    }

    private static void add(List<BossDraw> draws, List<LastLapLineDraw.Stretch> line, int heat, boolean isCut) {
        if (!line.isEmpty()) {
            draws.add(new LastLapLineDraw(line, heat, isCut));
        }
    }

    private static int heat(BossFight fight) {
        return Math.min(2, fight.mob().appearance().phase().shown());
    }

    /** How far into its lap it is drawn, in pixels. */
    private static double stands(BossFight fight) {
        MobAppearance seen = fight.mob().appearance();
        return seen.walkedInPiece() - (seen.walked(1.0) - seen.walked(fight.into()));
    }

    /** How far it has come each tick of late, in pixels. */
    private static double pace(BossFight fight) {
        MobAppearance seen = fight.mob().appearance();
        int ticks = (int) HOT_TICKS;
        return (seen.walked(1.0) - seen.walkedBefore(ticks)) / ticks;
    }

    private static double lapOf(ArcLengthPath course, int piece) {
        return course.pieceEnd(piece) - course.pieceStart(piece);
    }

    /** The stretches of its line between two distances into its lap, in pixels. */
    private static List<LastLapLineDraw.Stretch> line(BossFight fight, double from, double to) {
        Optional<ArcLengthPath> course = fight.mob().appearance().course();
        if (course.isEmpty()) {
            return List.of();
        }
        Optional<RunTrail> trail = fight.mob().appearance().mechanic(RunTrail.class);
        return trail.isPresent() ? line(fight, course.get(), trail.get(), from, to) : List.of();
    }

    private static List<LastLapLineDraw.Stretch> line(BossFight fight, ArcLengthPath course, RunTrail trail, double from, double to) {
        List<LastLapLineDraw.Stretch> lines = new ArrayList<>();
        int lap = fight.mob().appearance().piece();
        double start = course.pieceStart(lap);
        double most = Math.min(to, lapOf(course, lap));
        double cell = fight.mob().cellSize();
        double stands = stands(fight);
        for (RunTrail.Stretch stretch : trail.stretches()) {
            double begins = Math.max(from, stretch.from() * cell);
            double ends = Math.min(most, stretch.to() * cell);
            // The step it is on ends where it stands.
            if (stands > begins && ends > stands && ends - stands <= RunTrail.STEP_CELLS * cell) {
                ends = stands;
            }
            if (ends - begins > 1) {
                lines.add(new LastLapLineDraw.Stretch(
                        new ArcLengthPath.Stretch(course, start + begins, course.heldOnPiece(lap, start + ends)).points(), begins));
            }
        }
        return lines;
    }

    private static LastLapTailDraw tail(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        MobAppearance seen = mob.appearance();
        double cell = mob.cellSize();
        double late = seen.walked(1.0) - seen.walked(fight.into());
        double walked = seen.walked(fight.into());
        double length = cell * (SCARF_CELLS + SCARF_MARK_CELLS * BossFight.tenthsLost(mob));
        double scale = mob.getBodyScale();
        List<Vec2> scarf = new ArrayList<>();
        Vec2 before = new Vec2(at.x() + Math.cos(seen.headingRadians()), footY + Math.sin(seen.headingRadians()));
        for (int i = 0; i < SCARF_POINTS; i++) {
            double share = (double) i / (SCARF_POINTS - 1);
            double back = length * share;
            Vec2 on = i == 0 ? new Vec2(at.x(), footY) : seen.stoodBack(late + back);
            double apart = Math.max(1e-6, Math.hypot(on.x() - before.x(), on.y() - before.y()));
            double wave = SCARF_WAVE_CELLS * cell * Math.min(1, share * 3) * Math.sin(0.13 * back - 0.2 * walked);
            double lift = scale * (NECK + (TRAILS - NECK) * share);
            scarf.add(new Vec2(on.x() - (on.y() - before.y()) / apart * wave, on.y() + (on.x() - before.x()) / apart * wave - lift));
            before = on;
        }
        List<EnemyBodyDraw> echoes = new ArrayList<>();
        double apart = pace(fight) * ECHO_TICKS;
        for (int i = 1; i <= ECHOES && heat(fight) > 0 && apart > 1; i++) {
            Vec2 was = seen.stoodBack(late + apart * i);
            EnemyBodyDraw body = EnemyBodyFrameBuilder.drawn(EnemyLook.LAST_LAP, mob, (float) was.x(), (float) was.y(),
                    seen.headingRadians(), (float) scale, 0f, fight.into());
            echoes.add(body);
        }
        return new LastLapTailDraw(scarf, echoes, (float) scale, fight.isLast(), at.signAlpha());
    }

    private static void addShadow(List<BossDraw> draws, BossFight fight, EnemyStatusSpot at, ArcLengthPath course) {
        Optional<RunShadow> shadows = fight.mob().appearance().mechanic(RunShadow.class);
        Optional<RunShadow.Run> run = shadows.isPresent() ? shadows.get().run() : Optional.empty();
        if (run.isEmpty()) {
            return;
        }
        RunShadow.Run shadow = run.get();
        double runIn = shadow.runIn(fight.into());
        double near = 1 - Easing.clamp01((runIn - stands(fight)) / (NEAR_CELLS * fight.mob().cellSize()));
        double step = (shadow.runIn(1) - shadow.runIn(0)) * ECHO_TICKS * 2;
        List<EnemyBodyDraw> echoes = new ArrayList<>();
        for (int i = 1; i <= ECHOES; i++) {
            echoes.add(shadowAt(fight, course, runIn - i * step, runIn));
        }
        int lap = fight.mob().appearance().piece();
        draws.add(new LastLapShadowDraw(shadowAt(fight, course, runIn, runIn), echoes, (float) shadow.leftOf(lapOf(course, lap)), (float) near,
                at.seconds()));
    }

    private static EnemyBodyDraw shadowAt(BossFight fight, ArcLengthPath course, double into, double stride) {
        int lap = fight.mob().appearance().piece();
        PathPose pose = course.poseAt(course.heldOnPiece(lap, course.pieceStart(lap) + Math.max(0, into)));
        return new EnemyBodyDraw(EnemyLook.LAST_LAP, (float) pose.position().x(), (float) pose.position().y(), pose.facingRadians(),
                fight.mob().getBodyScale(), 0f, RankLook.CHAMPION, (float) stride, 0f, 0, AffixLook.NONE);
    }

    private static void addLost(List<BossDraw> draws, BossFight fight, ArcLengthPath course) {
        addBurst(draws, Piece.LOST, fight, Moment.SHADOW_LOST, shadowAt(fight, course, lapOf(course, fight.mob().appearance().piece()), 0));
    }

    private static void addBurst(List<BossDraw> draws, Piece piece, BossFight fight, Moment moment, EnemyBodyDraw body) {
        float since = fight.since(moment, BURST_TICKS);
        if (since >= 0f) {
            draws.add(new LastLapBurstDraw(piece, body, BURST_CELLS * fight.mob().cellSize(), Math.min(1f, since / BURST_TICKS), fight.isLast()));
        }
    }

    private static EnemyBodyDraw moved(EnemyBodyDraw body, Vec2 to) {
        return new EnemyBodyDraw(body.look(), (float) to.x(), (float) to.y(), body.headingRadians(), body.scale(), 0f, body.rank(),
                body.walked(), 0f, body.body(), body.affix());
    }
}
