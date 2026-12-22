package td.ui.enemy;

import td.board.BoardGeometry;
import td.enemy.CrossingStation;
import td.enemy.CrossingStopRule;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobCrossingStops;
import td.path.ArcLengthPath;
import td.path.Vec2;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.ColossusDraw;
import td.ui.render.ColossusDraw.Piece;
import td.ui.render.ColossusHeatDraw;
import td.ui.render.EnemyLook;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what the Iron Colossus brings with it: a thin rim on the plate of the crossing where it would give way now,
 * white once it is emptied; as it nears a crossing where it stops, a line of heat running from it to the exit its squad
 * will run for, that exit glowing; while it stands open, its core's light laid down the lane the way its squad runs, and
 * where its squad bursts out of its door, sparks both ways; and its plates breaking off as it is emptied.
 */
final class ColossusFrameBuilder implements BossBody {

    private static final int OPEN_TICKS = MomentLength.BEAT.ticks();
    private static final int BLOW_TICKS = MomentLength.SLOW.ticks();
    /** How long its heat along a lane takes to cool once its door has shut. */
    private static final float COOL_TICKS = MomentLength.SLOW.ticks();
    private static final float RING_CELLS = 0.5f;
    private static final float RING_SHOWS = 0.8f;
    private static final float WEDGE_CELLS = 3.4f;
    /** How far before a crossing where it stops its heat begins to run. */
    private static final float WARNS_CELLS = 3f;
    private static final float HEAT_STEP_CELLS = 0.5f;
    private static final float GLOW_CELLS = 1.6f;
    private static final float BLOW_CELLS = 2.4f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        Optional<MobCrossingStops> found = mob.appearance().mechanic(MobCrossingStops.class);
        boolean emptied = mob.appearance().phase().shown() > 0;
        if (found.isEmpty()) {
            return new ColossusPoses(emptied, 0, 0).number();
        }
        MobCrossingStops stops = found.get();
        OptionalInt last = stops.lastOpened();
        int spent = last.isEmpty() ? 0 : last.getAsInt() + (stops.isOpen() ? 0 : 1);
        return new ColossusPoses(emptied, stops.isOpen() ? 1 : 0, spent).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        Optional<MobCrossingStops> found = mob.appearance().mechanic(MobCrossingStops.class);
        if (found.isEmpty()) {
            return List.of();
        }
        MobCrossingStops stops = found.get();
        float cell = mob.cellSize();
        List<BossDraw> draws = new ArrayList<>(6);
        OptionalInt ahead = stops.ahead();
        if (ahead.isPresent()) {
            CrossingStation station = stops.stations().get(ahead.getAsInt());
            float emptied = switch (stops.stand()) {
                case MobCrossingStops.Stand.Emptied _ -> 1f;
                case MobCrossingStops.Stand.Walking _, MobCrossingStops.Stand.Waiting _, MobCrossingStops.Stand.Open _,
                     MobCrossingStops.Stand.GaveWay _ -> 0f;
            };
            draws.add(new ColossusDraw(Piece.RING, (float) station.at().position().x(), (float) station.at().position().y(),
                    RING_CELLS * cell, 0f, emptied, RING_SHOWS * at.signAlpha()));
        }
        float open = open(stops, fight);
        heat(draws, stops, fight);
        OptionalInt opened = stops.lastOpened();
        if (open > 0f && opened.isPresent()) {
            CrossingStation station = stops.stations().get(opened.getAsInt());
            Optional<CrossingStopRule.StopSquad> plan = stops.planAt(opened.getAsInt());
            CrossingStopRule.From from = plan.isPresent() ? plan.get().from() : CrossingStopRule.From.END;
            float x = (float) station.at().position().x();
            float y = (float) station.at().position().y();
            float facing = (float) station.at().facingRadians();
            if (from != CrossingStopRule.From.END) {
                draws.add(new ColossusDraw(Piece.WEDGE, x, y, WEDGE_CELLS * cell, facing, open, 1f));
            }
            if (from != CrossingStopRule.From.START) {
                draws.add(new ColossusDraw(Piece.WEDGE, x, y, WEDGE_CELLS * cell, (float) (facing + Math.PI), open, 1f));
            }
            BossDebrisDraw blow = from == CrossingStopRule.From.DOOR ? fight.burst(EnemyLook.COLOSSUS, x, y, BLOW_CELLS,
                    (fight.gameTime() + fight.into() - openSince(stops)) / BLOW_TICKS) : null;
            if (blow != null) {
                draws.add(blow);
            }
        }
        return draws;
    }

    /**
     * The line of heat toward the crossing it stops at next, from a few cells before it until its door shuts there, and
     * cooling after that.
     */
    private static void heat(List<BossDraw> draws, MobCrossingStops stops, BossFight fight) {
        OptionalInt opened = stops.lastOpened();
        float cooled = (fight.gameTime() + fight.into() - stops.shutAt()) / COOL_TICKS;
        if (opened.isPresent() && !stops.isOpen() && cooled < 1f) {
            heat(draws, stops, fight.mob(), opened.getAsInt(), 1f, 1f - cooled);
        }
        switch (stops.stand()) {
            case MobCrossingStops.Stand.Walking(int next) when next < stops.stations().size() -> {
                float reach = nears(stops, next, fight.mob());
                heat(draws, stops, fight.mob(), next, reach, reach);
            }
            case MobCrossingStops.Stand.Waiting(int at) -> heat(draws, stops, fight.mob(), at, 1f, 1f);
            case MobCrossingStops.Stand.Open(int at, int _) -> heat(draws, stops, fight.mob(), at, 1f, 1f);
            // Emptied on its way there, it stops no more: what had run goes out with its old light.
            case MobCrossingStops.Stand.Emptied(int next) when next < stops.stations().size() && (opened.isEmpty() || opened.getAsInt() != next) -> {
                float reach = nears(stops, next, fight.mob());
                heat(draws, stops, fight.mob(), next, reach, reach * (1f - fight.lightChanged()));
            }
            case MobCrossingStops.Stand.Walking _, MobCrossingStops.Stand.Emptied _, MobCrossingStops.Stand.GaveWay _ -> {
            }
        }
    }

    /** How near {@code mob} has come to {@code station}: 0 where its heat begins to run, 1 there. */
    private static float nears(MobCrossingStops stops, int station, DefinedEnemyMob mob) {
        Vec2 there = stops.stations().get(station).at().position();
        float apart = (float) Math.hypot(there.x() - mob.getX(), there.y() - mob.getY());
        return Math.clamp(1f - apart / (WARNS_CELLS * mob.cellSize()), 0f, 1f);
    }

    private static void heat(List<BossDraw> draws, MobCrossingStops stops, DefinedEnemyMob mob, int station, float reach, float heat) {
        Optional<CrossingStopRule.StopSquad> plan = stops.planAt(station);
        if (reach <= 0f || heat <= 0f || plan.isEmpty()) {
            return;
        }
        CrossingStopRule.From from = plan.get().from();
        ArcLengthPath course = stops.crossingCourse(station);
        if (from != CrossingStopRule.From.END) {
            draws.add(line(course, stops.stations(), station, course.totalLength(), reach, heat, mob));
        }
        if (from != CrossingStopRule.From.START) {
            draws.add(line(course, stops.stations(), station, 0, reach, heat, mob));
        }
    }

    /**
     * The heat along {@code course} from where it crosses at {@code station} toward {@code end}, ending where the lane
     * leaves the board, where its exit glows, and broken where it crosses again.
     */
    private static ColossusHeatDraw line(ArcLengthPath course, List<CrossingStation> stations, int station, double end, float reach,
                                         float heat, DefinedEnemyMob mob) {
        CrossingStation from = stations.get(station);
        double start = from.laneDistance();
        float cell = mob.cellSize();
        BoardGeometry board = mob.appearance().board();
        double step = HEAT_STEP_CELLS * cell;
        int most = (int) Math.ceil(Math.abs(end - start) / step) + 1;
        List<Vec2> line = new ArrayList<>(most);
        double sign = Math.signum(end - start);
        while (line.size() < most) {
            double along = line.size() == most - 1 ? end : start + sign * line.size() * step;
            Vec2 point = course.poseAt(along).position();
            if (!line.isEmpty() && (point.x() < 0 || point.y() < 0 || point.x() > board.maxX() || point.y() > board.maxY())) {
                break;
            }
            line.add(point);
        }
        List<Double> broken = new ArrayList<>(stations.size());
        for (CrossingStation other : stations) {
            double on = (other.laneDistance() - start) * sign / step;
            if (other != from && other.lane() == from.lane() && on > 0) {
                broken.add(on);
            }
        }
        return new ColossusHeatDraw(line, broken, reach, heat, GLOW_CELLS * cell);
    }

    /** The tick its door last opened on, while it stands open; far in the past once it is shut. */
    private static int openSince(MobCrossingStops stops) {
        return switch (stops.stand()) {
            case MobCrossingStops.Stand.Open(int _, int since) -> since;
            case MobCrossingStops.Stand.Walking _, MobCrossingStops.Stand.Waiting _, MobCrossingStops.Stand.Emptied _,
                 MobCrossingStops.Stand.GaveWay _ -> Integer.MIN_VALUE / 2;
        };
    }

    /** How far its door stands open, opening as it stops and slamming as it shuts. */
    private static float open(MobCrossingStops stops, BossFight fight) {
        float now = fight.gameTime() + fight.into();
        return switch (stops.stand()) {
            case MobCrossingStops.Stand.Open(int _, int since) -> Math.min(1f, (now - since) / OPEN_TICKS);
            case MobCrossingStops.Stand.Walking _, MobCrossingStops.Stand.Waiting _, MobCrossingStops.Stand.Emptied _,
                 MobCrossingStops.Stand.GaveWay _ -> Math.max(0f, 1f - (now - stops.shutAt()) / OPEN_TICKS * 2f);
        };
    }
}
