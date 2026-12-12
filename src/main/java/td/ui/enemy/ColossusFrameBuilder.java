package td.ui.enemy;

import td.enemy.CrossingStation;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobCrossingStops;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.ColossusDraw;
import td.ui.render.ColossusDraw.Piece;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what the Iron Colossus brings with it: a thin ring on the crossing where it would give way now, white once
 * it is emptied; while it stands open, its core's light laid down the lane that crosses there; and its plates breaking
 * off as it is emptied.
 */
final class ColossusFrameBuilder implements BossBody {

    private static final int OPEN_TICKS = MomentLength.BEAT.ticks();
    private static final float RING_CELLS = 0.62f;
    private static final float RING_SHOWS = 0.8f;
    private static final float WEDGE_CELLS = 3.4f;

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        Optional<MobCrossingStops> found = mob.appearance().mechanic(MobCrossingStops.class);
        if (found.isEmpty()) {
            return List.of();
        }
        MobCrossingStops stops = found.get();
        float cell = mob.cellSize();
        List<BossDraw> draws = new ArrayList<>(2);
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
        OptionalInt opened = stops.lastOpened();
        if (open > 0f && opened.isPresent()) {
            CrossingStation station = stops.stations().get(opened.getAsInt());
            draws.add(new ColossusDraw(Piece.WEDGE, (float) station.at().position().x(), (float) station.at().position().y(),
                    WEDGE_CELLS * cell, (float) (station.at().facingRadians() + Math.PI), open, 1f));
        }
        return draws;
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
