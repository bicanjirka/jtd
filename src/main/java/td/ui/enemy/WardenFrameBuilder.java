package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobAttendance;
import td.enemy.MobMoments.Moment;
import td.enemy.MobSeal;
import td.path.Vec2;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.EnemyLook;
import td.ui.render.WardenAmberDraw;
import td.ui.render.WardenCombDraw;
import td.ui.render.WardenCordDraw;
import td.ui.render.WardenDropDraw;
import td.ui.render.WardenFlightDraw;
import td.ui.render.WardenThreadDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what the Warden brings with her: a thread of wax to each attendant that walks in step behind her; round each seal
 * a ring of comb that fills with amber as its clock, a cord of beads from each feeder tied to it and red cells for what
 * they fed, and the shards of its shell as it breaks; husks where she lay once she is
 * out; drops of amber behind her frenzy; and, as she is killed, amber closing over her for good.
 */
final class WardenFrameBuilder implements BossBody {

    /** Red cells a whole feed turns. */
    private static final int CELLS_A_FEED = 3;
    /** How long a bead takes to run to the next one's place. */
    private static final int BEAD_TICKS = MomentLength.LONG.ticks();
    private static final int WHIP_TICKS = MomentLength.BEAT.ticks();
    private static final int BURST_TICKS = MomentLength.LONG.ticks();
    private static final int DRAIN_TICKS = MomentLength.SLOW.ticks();
    private static final int CLOSE_TICKS = MomentLength.SLOW.ticks();
    private static final float BURST_CELLS = 2f;
    private static final float COMB_CELLS = 0.36f;
    private static final float BLOCK_CELLS = 1.2f;
    /** Where a cord meets the shell, above the spot she lies on. */
    private static final float CORD_HIGH_CELLS = 0.3f;
    private static final float THREAD_ALPHA = 0.45f;
    /** How far the first two cords bow out, in cells, and how much further each pair after them. */
    private static final float BOW_CELLS = 2.6f;
    private static final float BOW_STEP_CELLS = 0.4f;
    /** How a husk ring shows once drained, beside a live one. */
    private static final float HUSK_ALPHA = 0.7f;
    private static final int DROPS = 9;
    private static final float DROP_EVERY_CELLS = 0.6f;
    private static final float DROP_CELLS = 0.22f;
    /** How far behind a flying attendant its streak shows at most. */
    private static final float STREAK_CELLS = 2.5f;
    /** How far a flying attendant goes for one beat of its wings. */
    private static final float BEAT_CELLS = 0.5f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return WardenPoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        // Read once: each read goes through every enemy on the board.
        List<DefinedEnemyMob> called = mob.appearance().calledBodies();
        addThreads(draws, fight, called, at.signAlpha());
        addFlights(draws, fight, called, at.signAlpha());
        Optional<MobSeal> seal = mob.appearance().mechanic(MobSeal.class);
        if (seal.isEmpty()) {
            return draws;
        }
        for (MobSeal.Egg egg : seal.get().eggs()) {
            this.addEgg(draws, fight, seal.get(), egg, at.signAlpha(), 0f);
        }
        if (mob.appearance().phase().isLast() && !seal.get().eggs().isEmpty()) {
            addDrops(draws, fight, seal.get().eggs().getLast().at(), at.x(), footY);
        }
        return draws;
    }

    /** A thread of wax from her to each of her attendants that has come up to its slot and walks in step. */
    private static void addThreads(List<BossDraw> draws, BossFight fight, List<DefinedEnemyMob> called, float alpha) {
        DefinedEnemyMob mob = fight.mob();
        Optional<MobAttendance> attendance = mob.appearance().mechanic(MobAttendance.class);
        if (attendance.isEmpty() || attendance.get().inStep().isEmpty()) {
            return;
        }
        List<Long> inStep = attendance.get().inStep();
        float x = between(mob.appearance().prevX(), mob.getX(), fight.into());
        float y = between(mob.appearance().prevY(), mob.getY(), fight.into());
        for (DefinedEnemyMob body : called) {
            if (body.validTarget() && holds(inStep, body.id())) {
                draws.add(new WardenThreadDraw(x, y, between(body.appearance().prevX(), body.getX(), fight.into()),
                        between(body.appearance().prevY(), body.getY(), fight.into()), THREAD_ALPHA * alpha));
            }
        }
    }

    /** Whether {@code ids} holds {@code id}, which {@link List#contains} would box for every body on every frame. */
    private static boolean holds(List<Long> ids, long id) {
        for (int i = 0; i < ids.size(); i++) {
            if (ids.get(i) == id) {
                return true;
            }
        }
        return false;
    }

    /** A streak behind each of her attendants flying to her, back towards where it took off, and its wings. */
    private static void addFlights(List<BossDraw> draws, BossFight fight, List<DefinedEnemyMob> called, float alpha) {
        float cell = fight.mob().cellSize();
        for (DefinedEnemyMob body : called) {
            Optional<Vec2> tookOff = body.isDead() ? Optional.empty() : body.appearance().tookOffAt();
            if (tookOff.isEmpty()) {
                continue;
            }
            float x = between(body.appearance().prevX(), body.getX(), fight.into());
            float y = between(body.appearance().prevY(), body.getY(), fight.into());
            double dx = tookOff.get().x() - x;
            double dy = tookOff.get().y() - y;
            double flown = Math.hypot(dx, dy);
            double shown = Math.min(1.0, STREAK_CELLS * cell / Math.max(flown, 1.0));
            double beats = flown / (BEAT_CELLS * cell);
            draws.add(new WardenFlightDraw((float) (x + dx * shown), (float) (y + dy * shown), x, y, cell,
                    (float) (beats - Math.floor(beats)), alpha));
        }
    }

    private static float between(double before, double now, float into) {
        return (float) (before + (now - before) * into);
    }

    /**
     * The ring round one seal, the cords of the feeders tied to it and the shards of its shell as it broke; drained at
     * least {@code drained} of the way to husks.
     */
    private void addEgg(List<BossDraw> draws, BossFight fight, MobSeal seal, MobSeal.Egg egg, float alpha, float drained) {
        float now = fight.gameTime() + fight.into();
        float cell = fight.mob().cellSize();
        float x = (float) egg.at().x();
        float y = (float) egg.at().y();
        float until = egg.brokenAt().isPresent() ? egg.brokenAt().getAsInt() : now;
        float filled = Math.clamp((until - egg.sealedAt()) / seal.term(), 0f, 1f);
        float husk = Math.max(drained, egg.hatchedAt().isPresent() ? Math.min(1f, (now - egg.hatchedAt().getAsInt()) / DRAIN_TICKS) : 0f);
        float fed = 0f;
        for (int i = 0; i < egg.ties().size(); i++) {
            MobSeal.Tie tie = egg.ties().get(i);
            float end = tie.cutAt().isPresent() ? tie.cutAt().getAsInt() : egg.hatchedAt().isPresent() ? egg.hatchedAt().getAsInt() : now;
            fed += Math.clamp((end - tie.tick()) / seal.term(), 0f, 1f);
            if (egg.hatchedAt().isEmpty() || tie.cutAt().isPresent()) {
                addCord(draws, tie, x, y - CORD_HIGH_CELLS * cell, (i % 2 == 0 ? 1 : -1) * (BOW_CELLS + BOW_STEP_CELLS * (i / 2)) * cell, now, alpha);
            }
        }
        draws.add(new WardenCombDraw(x, y, COMB_CELLS * cell, filled, CELLS_A_FEED * fed, egg.brokenAt().isPresent(), husk,
                alpha * (1f - (1f - HUSK_ALPHA) * husk)));
        if (egg.brokenAt().isPresent()) {
            BossDebrisDraw burst = fight.burst(EnemyLook.WARDEN, x, y, BURST_CELLS, (now - egg.brokenAt().getAsInt()) / BURST_TICKS);
            if (burst != null) {
                draws.add(burst);
            }
        }
    }

    /** A tied feeder's cord, its beads running to the shell; a cut one whipping back, for a moment, then gone. */
    private static void addCord(List<BossDraw> draws, MobSeal.Tie tie, float x, float y, float bow, float now, float alpha) {
        float cut = 0f;
        if (tie.cutAt().isPresent()) {
            cut = (now - tie.cutAt().getAsInt()) / WHIP_TICKS;
            if (cut >= 1f) {
                return;
            }
        }
        float flow = (now - tie.tick()) / BEAD_TICKS;
        draws.add(new WardenCordDraw((float) tie.at().x(), (float) tie.at().y(), x, y, bow, flow - (float) Math.floor(flow), Math.max(0f, cut),
                alpha));
    }

    /**
     * The drops she sheds every so far along the lane behind her, the newest brightest, none further back than where she
     * came out of {@code hatched}: as far as that lies from her in a straight line.
     */
    private static void addDrops(List<BossDraw> draws, BossFight fight, Vec2 hatched, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        double every = DROP_EVERY_CELLS * mob.cellSize();
        double walked = mob.appearance().walked(fight.into());
        double since = Math.hypot(x - hatched.x(), footY - hatched.y());
        double last = Math.floor(walked / every) * every;
        for (int i = 0; i < DROPS; i++) {
            double back = walked - (last - i * every);
            if (back > since) {
                return;
            }
            Vec2 drop = mob.appearance().stoodBack(back);
            draws.add(new WardenDropDraw((float) drop.x(), (float) drop.y(), DROP_CELLS * mob.cellSize(), 1f - (float) i / DROPS));
        }
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        return fight.shed(at.x(), footY);
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        OptionalInt since = mob.moments().ticksSince(Moment.DEATH, fight.gameTime());
        float closed = since.isPresent() ? Math.min(1f, (since.getAsInt() + fight.into()) / CLOSE_TICKS) : 0f;
        Optional<MobSeal> seal = mob.appearance().mechanic(MobSeal.class);
        if (seal.isPresent()) {
            for (MobSeal.Egg egg : seal.get().eggs()) {
                this.addEgg(draws, fight, seal.get(), egg, 1f, closed);
            }
        }
        if (since.isPresent()) {
            draws.add(new WardenAmberDraw(x, footY, BLOCK_CELLS * mob.cellSize(), closed, 1f));
        }
        return draws;
    }
}
