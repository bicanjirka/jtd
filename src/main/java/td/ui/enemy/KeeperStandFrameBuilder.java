package td.ui.enemy;

import td.enemy.BoundTarget;
import td.enemy.CastFamily;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobHorde;
import td.enemy.MobStand;
import td.enemy.RadiusTarget;
import td.enemy.RewindAction;
import td.enemy.SelfTarget;
import td.path.Point;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.SandBurstDraw;
import td.ui.render.StandRingDraw;
import td.ui.render.StandScorchDraw;
import td.ui.render.StasisDialDraw;
import td.ui.render.TimeTailDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes the Keeper's stand: a ring of sand closing on the place it is bound for; while it stands a dial of hours
 * round it that lights toward the next wave of its horde, sand bursting up where each wave comes in, and a thread from
 * every Timekeeper near it that winds up a rewind on it; the place scorched pale once it walks on or falls; and as it
 * falls, its sand running out of it into the nearest place it might have stood.
 */
final class KeeperStandFrameBuilder {

    /** In cells: how wide the ring is far off and once there, and how near it starts to close. */
    private static final float RING_FAR_CELLS = 0.95f;
    private static final float RING_THERE_CELLS = 0.4f;
    private static final float RING_CLOSES_CELLS = 6f;
    private static final float DIAL_CELLS = 1.2f;
    private static final int DIAL_TICKS = 12;
    private static final float MOUTH_CELLS = 1.0f;
    private static final float SCORCH_CELLS = 0.9f;
    private static final float THREAD_CELLS = 0.05f;
    private static final int MOST_THREADS = 8;
    /** How long a wave's flare and burst run, and how long its sand runs out of it as it falls. */
    private static final int WAVE_TICKS = MomentLength.SLOW.ticks();
    private static final int RUN_TICKS = 2 * MomentLength.SLOW.ticks();
    /** Where in its run out its sand reaches the place and bursts there. */
    private static final float RUN_ARRIVES = 0.7f;

    private KeeperStandFrameBuilder() {
    }

    /** Adds to {@code under} what of its stand lies under the Keeper, whose foot is at {@code footY}. */
    static void addUnder(BossFight fight, EnemyStatusSpot at, float footY, List<BossDraw> under) {
        DefinedEnemyMob keeper = fight.mob();
        Optional<MobStand> found = keeper.appearance().mechanic(MobStand.class);
        if (found.isEmpty()) {
            return;
        }
        MobStand stand = found.get();
        float cell = keeper.cellSize();
        switch (stand.stand()) {
            case MobStand.Stand.Walking _ -> {
            }
            case MobStand.Stand.Bound bound -> {
                Vec2 place = stand.places().get(bound.place()).centre(Math.round(cell));
                float near = 1f - Math.min(1f, (float) Math.hypot(place.x() - keeper.getX(), place.y() - keeper.getY())
                        / (RING_CLOSES_CELLS * cell));
                under.add(new StandRingDraw((float) place.x(), (float) place.y(),
                        cell * (RING_FAR_CELLS + (RING_THERE_CELLS - RING_FAR_CELLS) * (float) Easing.inOut(near)), near,
                        at.seconds(), at.signAlpha()));
            }
            case MobStand.Stand.Standing _ -> {
                addHorde(fight, at, footY, under);
                addThreads(keeper, at, under);
            }
            case MobStand.Stand.Done done -> addScorch(stand, done.stood(), cell, at.signAlpha(), under);
        }
    }

    /** The dial round it, lit toward the next wave, and the sand where the last one came in, while that runs. */
    private static void addHorde(BossFight fight, EnemyStatusSpot at, float footY, List<BossDraw> under) {
        DefinedEnemyMob keeper = fight.mob();
        Optional<MobHorde> found = keeper.appearance().mechanic(MobHorde.class);
        if (found.isEmpty()) {
            return;
        }
        MobHorde horde = found.get();
        float since = horde.brought() == 0 ? WAVE_TICKS : fight.gameTime() - horde.broughtAt() + fight.into();
        float burst = Math.min(1f, Math.max(0f, since / WAVE_TICKS));
        float cell = keeper.cellSize();
        under.add(new StasisDialDraw(at.x(), footY, DIAL_CELLS * cell, DIAL_TICKS, horde.towardNext(), burst, at.signAlpha()));
        if (burst < 1f) {
            for (Vec2 mouth : horde.mouths()) {
                under.add(new SandBurstDraw((float) mouth.x(), (float) mouth.y(), MOUTH_CELLS * cell, burst, at.signAlpha()));
            }
        }
    }

    /** A thread from each Timekeeper within reach of it that winds up a rewind, which would turn its health back. */
    private static void addThreads(DefinedEnemyMob keeper, EnemyStatusSpot at, List<BossDraw> under) {
        int threads = 0;
        for (DefinedEnemyMob other : keeper.appearance().allOnBoard()) {
            if (threads >= MOST_THREADS) {
                return;
            }
            Optional<CastWindUp> windUp = other.moments().casting().windUp();
            if (other == keeper || windUp.isEmpty() || windUp.get().family() != CastFamily.REWIND) {
                continue;
            }
            Optional<RewindAction> rewind = other.definition().action(RewindAction.class);
            float reach = rewind.isEmpty() ? 0f : switch (rewind.get().target()) {
                case RadiusTarget radius -> radius.radiusCells() * keeper.cellSize();
                case SelfTarget _, BoundTarget _ -> 0f;
            };
            if (Math.hypot(other.getX() - keeper.getX(), other.getY() - keeper.getY()) < reach) {
                under.add(new TimeTailDraw(List.of(new Vec2(keeper.getX(), keeper.getY()), new Vec2(other.getX(), other.getY())),
                        THREAD_CELLS * keeper.cellSize(), (float) Easing.inOut(windUp.get().fill()), at.signAlpha()));
                threads++;
            }
        }
    }

    private static void addScorch(MobStand stand, OptionalInt stood, float cell, float alpha, List<BossDraw> under) {
        if (stood.isPresent()) {
            Vec2 place = stand.places().get(stood.getAsInt()).centre(Math.round(cell));
            under.add(new StandScorchDraw((float) place.x(), (float) place.y(), SCORCH_CELLS * cell, alpha));
        }
    }

    /** What it leaves as it falls: the place it stood scorched, and its sand running out into the nearest place. */
    static List<BossDraw> fallen(BossFight fight, float x, float footY) {
        DefinedEnemyMob keeper = fight.mob();
        Optional<MobStand> found = keeper.appearance().mechanic(MobStand.class);
        if (found.isEmpty() || found.get().places().isEmpty()) {
            return List.of();
        }
        MobStand stand = found.get();
        float cell = keeper.cellSize();
        List<BossDraw> fallen = new ArrayList<>();
        OptionalInt stood = switch (stand.stand()) {
            case MobStand.Stand.Standing standing -> standing.place();
            case MobStand.Stand.Done done -> done.stood();
            case MobStand.Stand.Walking _, MobStand.Stand.Bound _ -> OptionalInt.empty();
        };
        addScorch(stand, stood, cell, 1f, fallen);
        float run = fight.fallen(RUN_TICKS);
        if (run < 0f) {
            return fallen;
        }
        Vec2 place = nearest(stand.places(), x, footY, Math.round(cell));
        float reached = (float) Easing.inOut(Math.min(1f, run / RUN_ARRIVES));
        Vec2 head = new Vec2(x + (place.x() - x) * reached, footY + (place.y() - footY) * reached);
        fallen.add(new TimeTailDraw(List.of(new Vec2(x, footY), head), THREAD_CELLS * 2 * cell, 1f - run, 1f - run * run));
        if (run >= RUN_ARRIVES) {
            fallen.add(new SandBurstDraw((float) place.x(), (float) place.y(), MOUTH_CELLS * cell, (run - RUN_ARRIVES) / (1f - RUN_ARRIVES), 1f));
        }
        return fallen;
    }

    private static Vec2 nearest(List<Point> places, float x, float y, int scale) {
        Vec2 nearest = places.getFirst().centre(scale);
        for (Point place : places) {
            Vec2 at = place.centre(scale);
            if (Math.hypot(at.x() - x, at.y() - y) < Math.hypot(nearest.x() - x, nearest.y() - y)) {
                nearest = at;
            }
        }
        return nearest;
    }
}
