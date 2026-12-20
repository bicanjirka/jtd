package td.ui.tower;

import td.ui.render.FlameDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * How fires of different colours burn as one where they meet: the colour at a place is every fire's there by how deep in
 * its cone the place lies, through the tone the two meet in. A fire's share is nothing at its cone's own edge, so no edge
 * of one shows inside another, only the colour flowing from one to the next. Worked out on a coarse grid and painted
 * smooth, since it has no edges of its own.
 */
final class FlameBlend {

    private static final double GRID_CELLS = 0.2;
    /** Cones are probed at this many steps along and across, and count as meeting a little before they touch. */
    private static final int PROBES = 6;
    private static final double NEARLY = 1.1;
    private static final int FIRES = FlameDraw.Fire.values().length;

    private final Rectangle2D.Double area;
    private final int across;
    private final int down;
    private final float[][] shares;

    private FlameBlend(Rectangle2D.Double area, int across, int down, float[][] shares) {
        this.area = area;
        this.across = across;
        this.down = down;
        this.shares = shares;
    }

    /** Over every wedge; {@code fires} holds what each burns. */
    static FlameBlend of(List<FlameWedge> wedges, List<FlameDraw.Fire> fires) {
        Rectangle2D.Double area = null;
        for (FlameWedge w : wedges) {
            Rectangle2D.Double box = new Rectangle2D.Double(w.x() - w.to() * 1.1, w.y() - w.to() * 1.1, w.to() * 2.2, w.to() * 2.2);
            if (area == null) {
                area = box;
            } else {
                area.add(box);
            }
        }
        double step = GRID_CELLS * wedges.getFirst().cell();
        int across = Math.max(2, (int) Math.ceil(area.width / step));
        int down = Math.max(2, (int) Math.ceil(area.height / step));
        area.width = across * step;
        area.height = down * step;
        float[][] shares = new float[FIRES][];
        for (int i = 0; i < wedges.size(); i++) {
            FlameWedge w = wedges.get(i);
            int fire = fires.get(i).ordinal();
            if (shares[fire] == null) {
                shares[fire] = new float[across * down];
            }
            float[] of = shares[fire];
            for (int gy = 0; gy < down; gy++) {
                for (int gx = 0; gx < across; gx++) {
                    double dx = area.x + (gx + 0.5) * step - w.x();
                    double dy = area.y + (gy + 0.5) * step - w.y();
                    of[gy * across + gx] = Math.max(of[gy * across + gx], (float) strength(w, dx, dy));
                }
            }
        }
        return new FlameBlend(area, across, down, ofOne(shares, across * down));
    }

    /** {@code shares} with every place's adding up to one; a fire not here has none. */
    private static float[][] ofOne(float[][] shares, int places) {
        for (int i = 0; i < places; i++) {
            float sum = 0;
            for (float[] of : shares) {
                sum += of == null ? 0 : of[i];
            }
            for (float[] of : shares) {
                if (of != null) {
                    of[i] /= sum;
                }
            }
        }
        return shares;
    }

    /** How deep in {@code w} a place lies, 1 on its axis by the nozzle to nothing at its edges, never quite nothing outside. */
    private static double strength(FlameWedge w, double dx, double dy) {
        double out = Math.sqrt(dx * dx + dy * dy) / w.to();
        double off = w.offAxis(dx, dy) / w.half();
        double side = Math.clamp(1 - off / 1.02, 0, 1);
        double end = Math.clamp((1.04 - out) / 0.45, 0, 1);
        // Outside every cone the nearest still colours, so a tip past the edge keeps its fire's colour.
        double offSquare = off * off;
        double outCube = out * out * out;
        return w.weight() * (side * (2 - side) * end + 0.03 / (1 + offSquare * offSquare + outCube * outCube));
    }

    /** Whether two cones reach into each other, or nearly. */
    static boolean meet(FlameWedge a, FlameWedge b) {
        double apart = Math.hypot(a.x() - b.x(), a.y() - b.y());
        return apart < a.to() + b.to() && (reachesInto(a, b) || reachesInto(b, a));
    }

    private static boolean reachesInto(FlameWedge a, FlameWedge b) {
        for (int along = 0; along <= PROBES; along++) {
            double r = a.at((double) along / PROBES);
            for (int side = -PROBES; side <= PROBES; side += 2) {
                double angle = a.angle(r, a.half()) * side / PROBES;
                double dx = a.px(r, angle) - b.x();
                double dy = a.py(r, angle) - b.y();
                double off = b.offAxis(dx, dy);
                if (off < b.half() * NEARLY && Math.hypot(dx, dy) < b.to() * NEARLY) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Fills {@code shape}, {@code layer} of every stream that meets another, in their colours flowing together. */
    void fill(Graphics2D g2, Shape shape, FlameTones.Layer layer, float alpha) {
        int places = this.across * this.down;
        float[][] rgb = new float[3][places];
        Color[][] tones = FlameTones.meetings(layer);
        for (int a = 0; a < FIRES; a++) {
            for (int b = a; b < FIRES; b++) {
                if (this.shares[a] == null || this.shares[b] == null) {
                    continue;
                }
                Color tone = tones[a][b];
                for (int i = 0; i < places; i++) {
                    float share = this.shares[a][i] * this.shares[b][i] * (a == b ? 1 : 2);
                    rgb[0][i] += tone.getRed() * share;
                    rgb[1][i] += tone.getGreen() * share;
                    rgb[2][i] += tone.getBlue() * share;
                }
            }
        }
        int[] colours = new int[places];
        for (int i = 0; i < places; i++) {
            colours[i] = Math.round(rgb[0][i]) << 16 | Math.round(rgb[1][i]) << 8 | Math.round(rgb[2][i]);
        }
        g2.setPaint(new FlowPaint(this.area, this.across, this.down, Math.round(alpha * 255), colours));
        g2.fill(shape);
    }
}
