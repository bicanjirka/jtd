package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.Noise;
import td.ui.paint.Stamps;
import td.ui.render.PlaceDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.Consumer;

/**
 * An evening in the village while the hive lies dead: light falls out of its windows, a door opens now and then, a fish comes
 * up in the pond, a lamp burns in the city's gate, and a few bees are at the kept hive.
 */
final class VillageLife implements HiveLife {

    private static final Color LIGHT = new Color(0xDFA24A);
    private static final Color WATER_LIT = new Color(0x4C6E70);
    private static final BasicStroke RING = new BasicStroke(0.035f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    /** In cells from the middle of a house's foot: its window and its door, and how far its light may fall before it. */
    private static final double[] WINDOW = {-0.25, -0.09};
    private static final double[] DOOR = {0.09, 0.22};
    private static final double SILL = -0.08;
    private static final double FALLS = 0.62;
    private static final double LEAST_FALL = 0.3;
    /** How near a road's middle light from a house may come. */
    private static final double CLEAR = 0.38;
    private static final double WINDOW_LIGHT = 0.3;
    private static final double DOOR_LIGHT = 0.6;
    private static final double GATE_LIGHT = 0.7;
    /** The parts of a circle a ripple shows, each from where and how far round, in degrees: never the whole of it. */
    private static final int[][] ARCS = {{200, 120}, {345, 70}, {80, 60}};

    private final HiveMap map;
    private final List<Landmark> houses;
    private final List<Landmark> ponds;
    private final KeptBees bees;

    /** The light that falls out of an opening from {@code left} to {@code right} of a house, {@code far} over the ground. */
    private record Fall(double left, double right, double far) {
    }

    private record GateLight(HiveRoads.Road road) {
    }

    VillageLife(HiveMap map) {
        this.map = map;
        this.houses = map.all(LandmarkKind.HOUSE);
        this.ponds = map.all(LandmarkKind.POND);
        this.bees = map.stage().act() == 0 ? KeptBees.calm() : KeptBees.none();
    }

    @Override
    public void paintGround(Graphics2D g, PlaceDraw place) {
        double seconds = place.seconds();
        int stretch = HiveTimes.stretch(seconds);
        double since = HiveTimes.since(seconds);
        if (this.map.stage().act() == 0) {
            HiveRoads.Road road = this.map.roads().main();
            Vec2 gate = road.line().getFirst();
            stamp(g, new GateLight(road), gate, place.life() * GATE_LIGHT * HiveTimes.flicker(seconds),
                    new Rectangle2D.Double(-3.5, -0.6, 4, 1.2), kept -> {
                        kept.translate(-gate.x(), -gate.y());
                        HiveLights.spill(kept, road);
                    });
        }
        for (Landmark house : this.houses) {
            this.fall(g, house, WINDOW, place.life() * WINDOW_LIGHT * HiveTimes.window(seedOf(house), seconds));
            if (this.isOpening(house, stretch)) {
                this.fall(g, house, DOOR, place.loudness() * DOOR_LIGHT * HiveTimes.door(since));
            }
        }
        if (HiveTimes.isFish(stretch) && !this.ponds.isEmpty()) {
            ripple(g, this.ponds.getFirst(), stretch, since, place.loudness());
        }
    }

    @Override
    public void paintBehind(Graphics2D g, Landmark at, PlaceDraw place) {
        if (at.kind() == LandmarkKind.VILLAGE_HIVE) {
            this.bees.paintBehind(g, at, place.seconds(), place.life());
        }
    }

    @Override
    public void paintOn(Graphics2D g, Landmark at, PlaceDraw place) {
        if (at.kind() == LandmarkKind.VILLAGE_HIVE) {
            this.bees.paintBefore(g, at, place.seconds(), place.life());
        } else if (at.kind() == LandmarkKind.HOUSE && this.isOpening(at, HiveTimes.stretch(place.seconds()))) {
            double open = HiveTimes.door(HiveTimes.since(place.seconds())) * place.loudness();
            if (open > 0) {
                Vec2 foot = HiveMap.foot(at);
                g.setColor(HiveHouses.WINDOW);
                g.fill(new Rectangle2D.Double(foot.x() + DOOR[0], foot.y() + SILL - 0.19, (DOOR[1] - DOOR[0]) * open, 0.19));
            }
        }
    }

    private boolean isOpening(Landmark house, int stretch) {
        return !HiveTimes.isFish(stretch) && this.houses.get(HiveTimes.chosen(stretch, this.houses.size())).equals(house);
    }

    private static int seedOf(Landmark house) {
        return house.x() * 5 + house.y();
    }

    /** Light on the ground before {@code house}, out of its {@code opening}. */
    private void fall(Graphics2D g, Landmark house, double[] opening, double strength) {
        Vec2 foot = HiveMap.foot(house);
        double far = Math.clamp(this.map.gap(foot.x(), foot.y()) - CLEAR, LEAST_FALL, FALLS);
        Fall look = new Fall(opening[0], opening[1], far);
        stamp(g, look, new Vec2(foot.x(), foot.y() + SILL), strength, new Rectangle2D.Double(-0.7, 0, 1.4, far), kept -> {
            kept.setPaint(new GradientPaint(0, 0, LIGHT, 0, (float) far, ColorAlpha.faded(LIGHT, 0)));
            // It widens as it falls, and leans with the light of the level, to the right.
            kept.fill(LaidPieces.outline(look.left(), 0, look.right(), 0, look.right() + far * 0.42, far, look.left() - far * 0.22, far));
        });
    }

    private static void stamp(Graphics2D g, Object look, Vec2 at, double strength, Rectangle2D box, Consumer<Graphics2D> drawing) {
        if (strength < 0.01) {
            return;
        }
        Composite before = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive((float) Math.min(1, strength)));
        Stamps.paint(g, look, (float) at.x(), (float) at.y(), () -> box, drawing);
        g.setComposite(before);
    }

    /** Where a fish came up: two rings, one after the other, of which only parts catch the light. */
    private static void ripple(Graphics2D g, Landmark pond, int seed, double since, double life) {
        Vec2 middle = HiveMap.middle(pond);
        double x = middle.x() + (Noise.of(seed, 851) - 0.5) * 0.36 * pond.wide();
        double y = middle.y() + (Noise.of(seed, 852) - 0.6) * 0.3 * pond.tall();
        g.setStroke(RING);
        for (int ring = 0; ring < 2; ring++) {
            double way = (since - 0.75 * ring) / HiveTimes.RIPPLE;
            if (way <= 0 || way >= 1) {
                continue;
            }
            double out = 0.05 + 0.4 * Easing.out(way);
            g.setColor(ColorAlpha.faded(WATER_LIT, life * 0.85 * (1 - way) * Math.min(1, way * 8)));
            for (int[] arc : ARCS) {
                g.draw(new Arc2D.Double(x - out, y - out * 0.55, 2 * out, 1.1 * out, arc[0] + 40 * ring, arc[1], Arc2D.OPEN));
            }
        }
    }
}
