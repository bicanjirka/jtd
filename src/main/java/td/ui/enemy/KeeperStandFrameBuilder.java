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
import td.ui.render.SandBurstDraw.Place;
import td.ui.render.SandHumpsDraw;
import td.ui.render.SandPoolDraw;
import td.ui.render.SandRiseDraw;
import td.ui.render.StandScorchDraw;
import td.ui.render.TimeTailDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes the Keeper's stand: while it stands how near the next wave of its horde is, sand bursting up where each wave comes in, and a stream from every enemy near it that winds up a rewind on it;
 * the place scorched pale once it walks on or falls, sand bursting up once more where the wave that parts as it walks
 * again comes in; and as it falls, its sand running out of it into the nearest place it might have stood.
 */
final class KeeperStandFrameBuilder {

    private static final float MOUTH_CELLS = 1.0f;
    private static final float SCORCH_CELLS = 0.9f;
    private static final float STREAM_CELLS = 0.1f;
    private static final int MOST_STREAMS = 8;
    /** How long a wave's flare and burst run, and how long its sand runs out of it as it falls. */
    private static final int WAVE_TICKS = MomentLength.SLOW.ticks();
    private static final int RUN_TICKS = 2 * MomentLength.SLOW.ticks();
    /** Where in its run out its sand reaches the place and bursts there. */
    private static final float RUN_ARRIVES = 0.7f;

    private KeeperStandFrameBuilder() {
    }

    /** Adds to {@code under} what of its stand lies round the Keeper, among those {@code onBoard}. */
    static void addUnder(BossFight fight, List<DefinedEnemyMob> onBoard, EnemyStatusSpot at, List<BossDraw> under) {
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
            case MobStand.Stand.Standing _ -> {
                addBursts(fight, at, under);
                addStreams(keeper, onBoard, at, under);
            }
            case MobStand.Stand.Done done -> {
                addScorch(stand, done.stood(), cell, at.signAlpha(), under);
                addBursts(fight, at, under);
            }
        }
    }

    /** How far the next wave of its horde has come, 0 to 1. */
    static float towardNext(DefinedEnemyMob keeper) {
        Optional<MobHorde> horde = keeper.appearance().mechanic(MobHorde.class);
        return horde.isEmpty() ? 0f : horde.get().towardNext();
    }

    /** How strongly the last wave's coming still flares, 1 as it comes to 0. */
    static float flare(BossFight fight) {
        Optional<MobHorde> horde = fight.mob().appearance().mechanic(MobHorde.class);
        return horde.isEmpty() ? 0f : 1f - burst(fight, horde.get());
    }

    /** How far the last wave's flare has run, 0 to 1; 1 before the first. */
    private static float burst(BossFight fight, MobHorde horde) {
        float since = horde.brought() == 0 ? WAVE_TICKS : fight.gameTime() - horde.broughtAt() + fight.into();
        return Math.min(1f, Math.max(0f, since / WAVE_TICKS));
    }

    /** Adds {@code burst} and the pool it breaks up out of, which sinks as it ends. */
    static void addBurst(List<BossDraw> draws, SandBurstDraw burst) {
        double lies = Easing.out(burst.share() * 2.5) * (1 - Easing.inOut(0.7, 1, burst.share()));
        draws.add(new SandPoolDraw(burst.x(), burst.y(), 0.62f * burst.reach() * (float) lies, burst.alpha()));
        draws.add(new SandHumpsDraw(burst));
        draws.add(burst);
    }

    /** Adds {@code rise} and the pool it draws up. */
    static void addRise(List<BossDraw> draws, SandRiseDraw rise) {
        double lies = Easing.out(rise.share() * 6) * (1 - Easing.inOut(0.1, 0.85, rise.share()));
        draws.add(new SandPoolDraw(rise.x(), rise.y(), 0.55f * rise.reach() * (float) lies, rise.alpha()));
        draws.add(rise);
    }

    /** Sand bursting up where the last wave came in, the one that parts as it walks again too, while that runs. */
    private static void addBursts(BossFight fight, EnemyStatusSpot at, List<BossDraw> under) {
        Optional<MobHorde> found = fight.mob().appearance().mechanic(MobHorde.class);
        if (found.isEmpty()) {
            return;
        }
        float burst = burst(fight, found.get());
        if (burst < 1f) {
            for (Vec2 mouth : found.get().mouths()) {
                addBurst(under, new SandBurstDraw((float) mouth.x(), (float) mouth.y(), MOUTH_CELLS * fight.mob().cellSize(), burst, Place.ROUND,
                        at.signAlpha()));
            }
        }
    }

    /** A stream from each enemy within reach of it that winds up a rewind, which would turn its health back. */
    private static void addStreams(DefinedEnemyMob keeper, List<DefinedEnemyMob> onBoard, EnemyStatusSpot at, List<BossDraw> under) {
        int streams = 0;
        for (DefinedEnemyMob other : onBoard) {
            if (streams >= MOST_STREAMS) {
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
                        STREAM_CELLS * keeper.cellSize(), (float) Easing.inOut(windUp.get().fill()), at.signAlpha()));
                streams++;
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
            case MobStand.Stand.Walking _ -> OptionalInt.empty();
        };
        addScorch(stand, stood, cell, 1f, fallen);
        float run = fight.fallen(RUN_TICKS);
        if (run < 0f) {
            return fallen;
        }
        Vec2 place = nearest(stand.places(), x, footY, Math.round(cell));
        float reached = (float) Easing.inOut(Math.min(1f, run / RUN_ARRIVES));
        Vec2 head = new Vec2(x + (place.x() - x) * reached, footY + (place.y() - footY) * reached);
        fallen.add(new TimeTailDraw(List.of(new Vec2(x, footY), head), STREAM_CELLS * 2 * cell * (1f - run * run), 1f - run, 1f));
        if (run >= RUN_ARRIVES) {
            addBurst(fallen, new SandBurstDraw((float) place.x(), (float) place.y(), MOUTH_CELLS * cell, (run - RUN_ARRIVES) / (1f - RUN_ARRIVES),
                    Place.BEHIND, 1f));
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
