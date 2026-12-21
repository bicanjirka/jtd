package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.ColorAlpha;
import td.ui.paint.EffectLooks;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;
import td.ui.render.IceWakeDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Ice Wakes: frost on the ground round frozen enemies, in the tone of their ice. A rim out to how far each chills,
 * broken as ice breaks, and clumps of rime grown in from it, which leave the enemy's own ice the one thing in the
 * middle. Wakes that overlap lie as one frost: a rim or rime that the reach of its own ice or a stronger one covers is
 * left out, so no rim crosses another and a stronger ice lies over a weaker.
 * <p>
 * The rims and rime are worked out again only when the wakes change, which a frozen enemy standing still does not do,
 * and drawn live: a kept picture of wakes that overlap would be drawn again at each freeze and thaw among them.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class IceWakeArt {

    /** How many ways the rime may lie, so that neighbours differ. */
    private static final int LIES = 3;
    private static final int CORNERS = 30;
    /** A corner of the rim lies this share of the radius inside the reach at most. */
    private static final double NOTCH = 0.05;
    /** The rim: a lit line over a wider shaded one, so that at true size it has the body of frost and not of a wire. */
    private static final float RIM_CELLS = 0.035f;
    private static final int RIM_ALPHA = 210;
    private static final float RIM_SHADE_CELLS = 0.085f;
    private static final int RIM_SHADE_ALPHA = 150;
    /** A stretch of rim shorter than this many edges is left out: it is the tip of a wake that frost all but covers. */
    private static final int LEAST_STRETCH = 3;
    /** Rime grows in clumps round the rim, a few spikes each, the clumps spread unevenly so no dial forms. */
    private static final int CLUMPS = 4;
    private static final int CLUMP_SPIKES = 3;
    private static final double CLUMP_SPREAD = 0.42;
    /** A spike reaches in from the rim between these shares of the radius, and is this wide at its root, in cells. */
    private static final double SHORTEST = 0.12;
    private static final double LONGEST = 0.34;
    private static final double SPIKE_CELLS = 0.075;
    private static final int SPIKE_ALPHA = 215;
    private static final double LIT = 0.5;
    private static final double SHADED = 0.3;

    /** The wakes last drawn, and the frost worked out for them. */
    private IceWakeDraw drawn;
    private List<Frost> frost = List.of();

    /** The frost of one ice: the stretches of its rims left showing, and the lit and shaded halves of its rime. */
    private record Frost(EffectLook ice, Path2D.Double rim, Path2D.Double lit, Path2D.Double shaded) {
    }

    void paint(Graphics2D g2, IceWakeDraw wakes) {
        if (!wakes.equals(this.drawn)) {
            this.frost = frostOf(wakes);
            this.drawn = wakes;
        }
        BasicStroke shade = new BasicStroke(Math.max(1f, RIM_SHADE_CELLS * wakes.unit()), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND);
        BasicStroke line = new BasicStroke(Math.max(1f, RIM_CELLS * wakes.unit()), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND);
        for (Frost frost : this.frost) {
            Color ice = EffectLooks.color(frost.ice());
            g2.setStroke(shade);
            g2.setColor(ColorAlpha.withAlpha(BeingPainter.mix(ice, Color.BLACK, SHADED), RIM_SHADE_ALPHA));
            g2.draw(frost.rim());
            g2.setStroke(line);
            g2.setColor(ColorAlpha.withAlpha(BeingPainter.mix(ice, Color.WHITE, LIT), RIM_ALPHA));
            g2.draw(frost.rim());
            g2.setColor(ColorAlpha.withAlpha(BeingPainter.mix(ice, Color.WHITE, LIT), SPIKE_ALPHA));
            g2.fill(frost.lit());
            g2.setColor(ColorAlpha.withAlpha(BeingPainter.mix(ice, Color.BLACK, SHADED), SPIKE_ALPHA));
            g2.fill(frost.shaded());
        }
    }

    /** The frost of each ice, the weakest first. */
    private static List<Frost> frostOf(IceWakeDraw wakes) {
        Map<EffectLook, List<IceWakeDraw.Wake>> byIce = new LinkedHashMap<>();
        for (IceWakeDraw.Wake wake : wakes.wakes()) {
            byIce.computeIfAbsent(wake.ice(), _ -> new ArrayList<>()).add(wake);
        }
        List<Frost> frost = new ArrayList<>();
        int at = 0;
        for (Map.Entry<EffectLook, List<IceWakeDraw.Wake>> ice : byIce.entrySet()) {
            // Its own ice and the stronger lie over its rim and rime; a weaker lies under them.
            List<IceWakeDraw.Wake> over = byIce.values().stream().skip(at).flatMap(List::stream).toList();
            Path2D.Double rim = new Path2D.Double();
            Path2D.Double lit = new Path2D.Double();
            Path2D.Double shaded = new Path2D.Double();
            for (IceWakeDraw.Wake wake : ice.getValue()) {
                rim(wake, over, rim);
                rime(wake, over, wakes.unit(), lit, shaded);
            }
            frost.add(new Frost(ice.getKey(), rim, lit, shaded));
            at++;
        }
        return List.copyOf(frost);
    }

    /** The stretches of {@code wake}'s rim that no wake {@code over} it covers, added to {@code rim}. */
    private static void rim(IceWakeDraw.Wake wake, List<IceWakeDraw.Wake> over, Path2D.Double rim) {
        double[][] corners = corners(wake);
        boolean[] shown = new boolean[CORNERS];
        int start = -1;
        for (int i = 0; i < CORNERS; i++) {
            double[] from = corners[i];
            double[] to = corners[(i + 1) % CORNERS];
            shown[i] = !covered(wake, over, (from[0] + to[0]) / 2, (from[1] + to[1]) / 2);
            if (!shown[i] && start < 0) {
                start = i;
            }
        }
        if (start < 0) {
            rim.append(FlatShapes.polygon(corners), false);
            return;
        }
        // From a covered edge round, so that no stretch is cut in two where the round closes.
        int length = 0;
        for (int k = 1; k <= CORNERS; k++) {
            int edge = (start + k) % CORNERS;
            if (shown[edge]) {
                length++;
                continue;
            }
            if (length >= LEAST_STRETCH) {
                int first = (edge - length + CORNERS) % CORNERS;
                rim.moveTo(corners[first][0], corners[first][1]);
                for (int e = 1; e <= length; e++) {
                    double[] to = corners[(first + e) % CORNERS];
                    rim.lineTo(to[0], to[1]);
                }
            }
            length = 0;
        }
    }

    /** One wake's rim: its corners on the reach or a little inside it, unevenly, as ice breaks. */
    private static double[][] corners(IceWakeDraw.Wake wake) {
        int lie = lieOf(wake);
        double[][] corners = new double[CORNERS][];
        for (int i = 0; i < CORNERS; i++) {
            double angle = (i + 0.4 * TowerLifeArt.hash(lie + LIES, i)) / CORNERS * 2 * Math.PI;
            double far = wake.radius() * (1 - NOTCH * TowerLifeArt.hash(lie + 2 * LIES, i));
            corners[i] = new double[] {wake.centerX() + Math.cos(angle) * far, wake.centerY() + Math.sin(angle) * far};
        }
        return corners;
    }

    /** The clumps of rime on {@code wake}'s rim, but for a spike whose root the reach of a wake {@code over} it covers. */
    private static void rime(IceWakeDraw.Wake wake, List<IceWakeDraw.Wake> over, float unit, Path2D.Double lit,
            Path2D.Double shaded) {
        int lie = lieOf(wake);
        int spikes = CLUMPS * CLUMP_SPIKES;
        double wide = SPIKE_CELLS * unit;
        double root = wake.radius() * (1 - NOTCH / 2);
        for (int i = 0; i < spikes; i++) {
            int clump = i / CLUMP_SPIKES;
            double middle = (clump + 0.6 * TowerLifeArt.hash(lie, clump)) / CLUMPS * 2 * Math.PI;
            double angle = middle + (TowerLifeArt.hash(lie, i + spikes) - 0.5) * CLUMP_SPREAD * 2;
            if (covered(wake, over, wake.centerX() + Math.cos(angle) * root, wake.centerY() + Math.sin(angle) * root)) {
                continue;
            }
            // The middle spike of a clump is its longest: rime grows out from where it took hold.
            double grown = i % CLUMP_SPIKES == 1 ? 1 : TowerLifeArt.hash(lie, i + 2 * spikes) * 0.6;
            double reach = wake.radius() * (SHORTEST + (LONGEST - SHORTEST) * grown);
            spike(wake, angle, root, root - reach, wide, lit, shaded);
        }
    }

    /** Whether the reach of another of the wakes {@code over} {@code wake} covers the point ({@code x}, {@code y}). */
    private static boolean covered(IceWakeDraw.Wake wake, List<IceWakeDraw.Wake> over, double x, double y) {
        for (IceWakeDraw.Wake other : over) {
            if (other != wake && Math.hypot(x - other.centerX(), y - other.centerY()) < other.radius() * (1 - NOTCH / 2)) {
                return true;
            }
        }
        return false;
    }

    /** One spike from {@code root} in to {@code tip} along {@code angle}, split down its ridge into a lit and a shaded half. */
    private static void spike(IceWakeDraw.Wake wake, double angle, double root, double tip, double wide,
            Path2D.Double lit, Path2D.Double shaded) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double x = wake.centerX();
        double y = wake.centerY();
        double[] from = {x + cos * root, y + sin * root};
        double[] to = {x + cos * tip, y + sin * tip};
        double[] left = {x + cos * root - sin * wide, y + sin * root + cos * wide};
        double[] right = {x + cos * root + sin * wide, y + sin * root - cos * wide};
        lit.append(FlatShapes.polygon(from, left, to), false);
        shaded.append(FlatShapes.polygon(from, right, to), false);
    }

    private static int lieOf(IceWakeDraw.Wake wake) {
        return Math.floorMod(wake.variant(), LIES);
    }
}
