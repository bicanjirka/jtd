package td.ui.place;

import td.ui.render.BoardDark;
import td.ui.render.PlaceDraw;

import java.awt.Graphics2D;

/**
 * A hive and a village with a forest between them, and the roads that lead from the one to the other. One of the two
 * sides lives at a time: the village while the hive is besieged, the hive once it swarms, and the village again when all
 * is over.
 */
final class HivePlace implements Place {

    private final LaidPieces relief = new LaidPieces();
    private final HiveLights lights;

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
        this.lights = new HiveLights(map);
    }

    @Override
    public void paintRelief(Graphics2D g) {
        this.relief.paint(g);
        this.lights.paint(g);
    }

    @Override
    public void paintLife(Graphics2D g, PlaceDraw place, BoardDark dark) {
        // Nothing stirs on it yet.
    }
}
