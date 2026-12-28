package td.ui.place;

import td.path.Vec2;
import td.ui.render.BoardDark;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceScene;
import td.ui.render.SceneryDraw;

import java.awt.Graphics2D;
import java.util.Optional;

/**
 * A hive and a village with a forest between them, and the roads that lead from the one to the other. One of the two
 * sides lives at a time: the village while the hive is besieged, the hive once it swarms, and the village again when all
 * is over.
 */
final class HivePlace implements Place {

    private final LaidPieces relief = new LaidPieces();
    private final HiveLights lights;
    private final HiveScenery scenery;
    private final HiveLife life;
    private final Vec2 gate;

    HivePlace(Site site) {
        HiveMap map = new HiveMap(site);
        boolean swarms = map.swarms();
        new HiveLand(map, swarms).lay(this.relief);
        new HiveWood(map).lay(this.relief);
        HiveComb comb = new HiveComb(map, swarms);
        comb.lay(this.relief);
        new HiveVillage(map, swarms).lay(this.relief);
        new HiveStrips(map).lay(this.relief);
        comb.seal(this.relief);
        this.scenery = new HiveScenery(map);
        this.scenery.cast(this.relief);
        this.lights = new HiveLights(map);
        this.life = swarms ? new BroodLife(map, comb.hollows()) : new VillageLife(map);
        this.gate = map.roads().main().line().getFirst();
    }

    @Override
    public void paintRelief(Graphics2D g) {
        this.relief.paint(g);
        this.lights.paint(g);
    }

    @Override
    public void paintLife(Graphics2D g, PlaceDraw place, BoardDark dark) {
        if (place.life() > 0) {
            this.life.paintGround(g, place);
        }
    }

    @Override
    public void paintStanding(Graphics2D g, SceneryDraw piece, PlacePainter.Seen seen) {
        this.lively(g, piece, seen, () -> this.scenery.paint(g, piece, seen.dark().cover(), 1));
    }

    /** Paints {@code standing}, what {@code piece} looks like, with what lives behind it and on it. */
    private void lively(Graphics2D g, SceneryDraw piece, PlacePainter.Seen seen, Runnable standing) {
        boolean lives = seen.place().life() > 0 && piece.part() == SceneryDraw.Part.FRONT;
        if (lives) {
            this.life.paintBehind(g, piece.piece().landmark(), seen.place());
        }
        standing.run();
        if (lives) {
            this.life.paintOn(g, piece.piece().landmark(), seen.place());
        }
    }

    @Override
    public void paintTurning(Graphics2D g, SceneryDraw piece, Place before, double turned, PlacePainter.Seen seen) {
        HiveScenery last = switch (before) {
            case HivePlace hive -> hive.scenery;
            case StormPlace _, HourPlace _, RiftPlace _ -> throw new IllegalArgumentException("Nothing of another level turns into the hive's");
        };
        float dark = seen.dark().cover();
        HiveTurn.Looks looks = new HiveTurn.Looks(shown -> last.paint(g, piece, dark, shown), shown -> this.scenery.paint(g, piece, dark, shown));
        Optional<PlaceScene> scene = seen.place().scene().filter(told -> told.turnsRoads(seen.place().stage()));
        this.lively(g, piece, seen, () -> scene.ifPresentOrElse(told -> HiveTurn.paint(g, piece, told.seconds(), turned, looks),
                () -> HiveTurn.blend(turned, looks)));
    }

    /** From the city's gate, by which life leaves the village and comes back to it; a road that opens changes it from the middle. */
    @Override
    public Vec2 spreadsFrom(Site site) {
        return TurnTimes.isTurned(site.stage()) ? this.gate : Place.super.spreadsFrom(site);
    }
}
