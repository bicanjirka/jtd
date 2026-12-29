package td.ui.place;

import td.board.Landmark;
import td.path.Vec2;
import td.ui.render.BoardDark;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceScene;
import td.ui.render.SceneryDraw;

import java.awt.Graphics2D;
import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/**
 * A hive and a village with a forest between them, and the roads that lead from the one to the other. One of the two
 * sides lives at a time: the village while the hive is besieged, the hive once it swarms, and the village again when all
 * is over.
 */
final class HivePlace implements Place, SceneryPlace {

    private final LaidPieces relief = new LaidPieces();
    private final HiveLights lights;
    private final HiveScenery scenery;
    private final HiveLife life;
    private final List<RiverRun> river;
    private final Vec2 gate;

    HivePlace(Site site) {
        HiveMap map = new HiveMap(site);
        boolean swarms = map.swarms();
        new HiveLand(map, swarms).lay(this.relief);
        new HiveWood(map).lay(this.relief);
        HiveStrips strips = new HiveStrips(map);
        HiveComb comb = new HiveComb(map, swarms);
        HiveRiver river = new HiveRiver(map, comb.edge());
        river.lay(this.relief);
        comb.lay(this.relief, river.cliff());
        new HiveVillage(map, swarms).lay(this.relief);
        new VillageTraces(map, swarms).lay(this.relief);
        new WoodTraces(map).lay(this.relief);
        LandTraces land = new LandTraces(map, swarms);
        land.lay(this.relief);
        strips.lay(this.relief);
        river.cross(this.relief);
        comb.seal(this.relief);
        this.scenery = new HiveScenery(map);
        this.scenery.cast(this.relief);
        this.lights = new HiveLights(map);
        this.river = river.runs();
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
            this.river.forEach(run -> run.paint(g, place.seconds(), place.life()));
            this.life.paintGround(g, place);
        }
    }

    @Override
    public Optional<SceneryPlace> scenery() {
        return Optional.of(this);
    }

    @Override
    public void paintLight(Graphics2D g, PlaceDraw place, ToDoubleFunction<Landmark> shown) {
        this.lights.paintChanging(g, place, shown);
    }

    @Override
    public void paintStanding(Graphics2D g, SceneryDraw piece, Moment moment) {
        this.lively(g, piece, moment, () -> this.scenery.paint(g, piece, moment, 1));
    }

    /** Paints {@code standing}, what {@code piece} looks like, with what lives behind it and on it. */
    private void lively(Graphics2D g, SceneryDraw piece, Moment moment, Runnable standing) {
        boolean lives = moment.place().life() > 0 && piece.part() == SceneryDraw.Part.FRONT;
        if (lives) {
            this.life.paintBehind(g, piece.piece().landmark(), moment.place());
        }
        standing.run();
        if (lives) {
            this.life.paintOn(g, piece.piece().landmark(), moment.place());
        }
    }

    @Override
    public void paintTurning(Graphics2D g, SceneryDraw piece, SceneryPlace before, double turned, Moment moment) {
        HiveScenery last = switch (before) {
            case HivePlace hive -> hive.scenery;
        };
        HiveTurn.Looks looks = new HiveTurn.Looks(shown -> last.paint(g, piece, moment, shown), shown -> this.scenery.paint(g, piece, moment, shown));
        Optional<PlaceScene> scene = moment.place().scene().filter(told -> told.turnsRoads(moment.place().stage()));
        this.lively(g, piece, moment, () -> scene.ifPresentOrElse(told -> HiveTurn.paint(g, piece, told.seconds(), turned, looks),
                () -> HiveTurn.blend(turned, looks)));
    }

    /** From the city's gate, by which life leaves the village and comes back to it; a road that opens changes it from the middle. */
    @Override
    public Vec2 spreadsFrom(Site site) {
        return TurnTimes.isTurned(site.stage()) ? this.gate : Place.super.spreadsFrom(site);
    }
}
