package td.ui.place;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;

/**
 * The city's gate over the end of the road: a high arch between two towers, aslant as all the city is, so that the way through
 * is seen. Laid from the corner of the city's cells.
 */
final class HiveGate {

    private static final CityStone.Tower TOWER = new CityStone.Tower(0.325, 1.02, 0.66);
    /** Half its length along the wall. */
    private static final double HALF = 0.52;
    /** How far from its middle a tower stands. */
    private static final double ASIDE = 0.7;
    /** How high the face is, and the crown of the arch in it. */
    private static final double HIGH = 1.02;
    private static final double CROWN = 0.82;
    /** How high the points of its portcullis hang. */
    private static final double TEETH = 0.62;
    /** How far in the gatehouse reaches. */
    private static final double DEEP = 0.5;
    /** The far side of the road, where the wall of the way through meets it. */
    private static final double ROADSIDE = 1.1;
    private static final Color VAULT = new Color(0x1C120B);
    /** Its far wall, lighter toward the lamps at its end. */
    private static final Color[] VAULTS = {new Color(0x33200F), new Color(0x523616), new Color(0x73501F)};
    /** Their light on the road under it, more of it further in, and at last they themselves. */
    private static final Color GLOW = new Color(0xB5, 0x79, 0x2C, 36);
    private static final Color LAMPS = new Color(0xB5853A);
    private static final Color PENNANT = new Color(0x8A5A24);
    private static final Color PENNANT_SHADE = new Color(0x643E1A);
    private static final Color WOOD = new Color(0x4A3826);
    private static final Color WOOD_DARK = new Color(0x33241A);
    private static final Color IRON = new Color(0x17120F);
    private static final int PLANKS = 8;
    private static final Shape ARCH = arch(0);
    private static final LaidPieces DOORS = laidDoors();

    private HiveGate() {
    }

    /** What stands behind whoever comes through: the far tower and what is seen through the arch, the lamps or its leaves. */
    static void behind(LaidPieces onto, boolean open) {
        tower(onto, -ASIDE, open);
        if (!open) {
            onto.lay(DOORS, 0, 0);
            return;
        }
        onto.layWithin(ARCH, new Rectangle2D.Double(-1, -1, 3, 1 + ROADSIDE), VAULT);
        for (int i = 0; i < VAULTS.length; i++) {
            onto.layWithin(ARCH, new Rectangle2D.Double(0.2 - HALF + i * 0.13, -1, 3, 1 + ROADSIDE), VAULTS[i]);
        }
        for (int i = 0; i < 6; i++) {
            onto.layWithin(ARCH, further(0.03 + i * 0.08), GLOW);
        }
        onto.layWithin(ARCH, further(0.54), LAMPS);
    }

    /** The way through as it is {@code in} further along the road. */
    private static Shape further(double in) {
        return AffineTransform.getTranslateInstance(in, 0).createTransformedShape(arch(0));
    }

    /** The gatehouse over the way through. */
    static void over(LaidPieces onto) {
        Area face = new Area(faced(0, 0, 0, HIGH, 1, HIGH, 1, 0));
        face.subtract(new Area(ARCH));
        onto.lay(CityPlan.east(HALF, 0, DEEP, 0, HIGH), CityStone.FACE);
        new CityHouse(HALF, 0.05, new CityHouse.Size(2 * HALF, DEEP, HIGH - 0.03, 0.36)).roofAlong(onto, HiveCity.TILES);
        onto.lay(face, CityStone.TOP);
        Area ring = new Area(arch(-0.07));
        ring.subtract(new Area(ARCH));
        onto.lay(ring, CityStone.LIT);
        // The portcullis, drawn up but for its foot.
        for (double at = 0.1; at < 0.95; at += 0.1) {
            onto.layWithin(ARCH, faced(at - 0.016, HIGH, at + 0.016, HIGH, at + 0.016, TEETH, at, TEETH - 0.05, at - 0.016, TEETH), IRON);
        }
        for (double high : new double[] {TEETH + 0.03, TEETH + 0.13}) {
            onto.layWithin(ARCH, faced(0, high, 0, high + 0.035, 1, high + 0.035, 1, high), IRON);
        }
        battlement(onto);
    }

    /** The tower on the near side of the road: whoever comes or goes is seen to pass behind it. */
    static void nearTower(LaidPieces onto, boolean open) {
        tower(onto, ASIDE, open);
    }

    /** One of the two towers beside the way through, its lamps lit while the gate is shut. */
    private static void tower(LaidPieces onto, double along, boolean open) {
        CityStone.tower(onto, TOWER, along, 0);
        double x = CityPlan.x(along, 0);
        double middle = CityPlan.y(along, 0);
        double top = middle - TOWER.tall() - TOWER.roof();
        onto.cut(CityStone.LIT, x - 0.012, top - 0.17, x + 0.012, top - 0.17, x + 0.012, top + 0.05, x - 0.012, top + 0.05);
        onto.cut(PENNANT, x + 0.012, top - 0.17, x + 0.23, top - 0.11, x + 0.012, top - 0.05);
        onto.cut(PENNANT_SHADE, x + 0.012, top - 0.11, x + 0.23, top - 0.11, x + 0.012, top - 0.05);
        for (double high : new double[] {0.42, 0.72}) {
            onto.lay(new Rectangle2D.Double(x - 0.025, middle + 0.18 - high - 0.16, 0.05, 0.15), open ? CityStone.DARK : CityStone.WINDOW);
        }
    }

    private static void battlement(LaidPieces onto) {
        onto.lay(faced(0, HIGH - 0.02, 0, HIGH + 0.07, 1, HIGH + 0.07, 1, HIGH - 0.02), CityStone.TOP);
        for (double at = 0.04; at < 0.95; at += 0.2) {
            onto.lay(faced(at, HIGH, at, HIGH + 0.15, at + 0.12, HIGH + 0.15, at + 0.12, HIGH), CityStone.LIT);
        }
        onto.lay(faced(0, HIGH - 0.09, 0, HIGH - 0.02, 1, HIGH - 0.02, 1, HIGH - 0.09), CityStone.FACE);
    }

    /**
     * Paints the leaves of the gate {@code shut} of the way from its jambs together, over the open one; {@code g} draws
     * from the corner of the city's cells.
     */
    static void shut(Graphics2D g, double shut) {
        Shape clip = g.getClip();
        for (int leaf = 0; leaf <= 1; leaf++) {
            double inner = leaf == 0 ? 0.5 * shut : 1 - 0.5 * shut;
            double still = leaf == 0 ? 0.5 * (shut - 1) : 0.5 * (1 - shut);
            double slidX = CityPlan.x(2 * HALF * still, 0) - CityPlan.x(0, 0);
            double slidY = CityPlan.y(2 * HALF * still, 0) - CityPlan.y(0, 0);
            g.setClip(clip);
            g.clip(ARCH);
            g.clip(faced(leaf, 0, leaf, HIGH, inner, HIGH, inner, 0));
            g.translate(slidX, slidY);
            DOORS.paint(g);
            g.translate(-slidX, -slidY);
        }
        g.setClip(clip);
    }

    /** What lies on the face through {@code spots}, each across the way over it, from its far end, and high over the ground. */
    private static Shape faced(double... spots) {
        double[] on = new double[spots.length / 2 * 3];
        for (int i = 0; i < spots.length / 2; i++) {
            on[3 * i] = (2 * spots[2 * i] - 1) * HALF;
            on[3 * i + 2] = spots[2 * i + 1];
        }
        return CityPlan.shape(on);
    }

    /** The way through, pointed at its crown, {@code within} narrower on every side than it is. */
    private static Shape arch(double within) {
        double half = 0.42 - within;
        double crown = CROWN - within;
        double spring = 0.4;
        return faced(0.5 - half, 0, 0.5 - half, spring, 0.5 - half * 0.86, spring + (crown - spring) * 0.5, 0.5 - half * 0.5, spring + (crown - spring) * 0.85, 0.5, crown,
                0.5 + half * 0.5, spring + (crown - spring) * 0.85, 0.5 + half * 0.86, spring + (crown - spring) * 0.5, 0.5 + half, spring, 0.5 + half, 0);
    }

    /** Both leaves of the gate, barred. */
    private static LaidPieces laidDoors() {
        LaidPieces doors = new LaidPieces();
        for (int i = 0; i < PLANKS; i++) {
            double from = 0.02 + i * 0.96 / PLANKS;
            double to = 0.02 + (i + 1) * 0.96 / PLANKS;
            doors.layWithin(ARCH, faced(from, 0, from, HIGH, to, HIGH, to, 0), i % 2 == 0 ? WOOD : WOOD_DARK);
        }
        for (double high : new double[] {0.12, 0.42}) {
            doors.layWithin(ARCH, faced(0, high, 0, high + 0.06, 1, high + 0.06, 1, high), IRON);
        }
        doors.layWithin(ARCH, faced(0.485, 0, 0.485, HIGH, 0.515, HIGH, 0.515, 0), IRON);
        return doors;
    }
}
