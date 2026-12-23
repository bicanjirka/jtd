package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.StillPictures;
import td.ui.render.ColossusDraw;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;

/**
 * Paints the iron the Iron Colossus leaves on the board: the broken collar round the crossing where it would give way now,
 * and the lower shell it burst out of, two boots broken off above the ankle in its stride and a torn plate of its hip, in cut iron
 * with the light always from the same side, whichever way it faced.
 */
final class ColossusIronArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.COLOSSUS);
    private static final Color TOP = ForgeBeings.IRON_TOP;
    private static final Color LEFT = ForgeBeings.IRON_LEFT;
    private static final Color MIDDLE = ForgeBeings.IRON_MIDDLE;
    private static final Color RIGHT = ForgeBeings.IRON_RIGHT;
    private static final Color HOLLOW = ForgeBeings.IRON_HOLLOW;
    /** The collar's pieces: from where to where each runs, how thick it is and how far it was pushed out. */
    private static final double[][] COLLAR = {{0.2, 1.42, 0.42, 0}, {1.72, 2.5, 0.3, 0.1}, {2.86, 4.5, 0.46, 0}, {4.86, 5.86, 0.34, 0.12}};
    private static final int COOLING_TONES = 32;
    /** A boot's sole, the cap over its toes and its ankle, seen from above, its toe along the way it faced; and how high the ankle is torn off, all round. */
    private static final double[][] SOLE = {{-0.3, -0.07}, {-0.24, -0.12}, {0.1, -0.13}, {0.32, -0.19}, {0.47, -0.16}, {0.56, -0.06}, {0.56, 0.06}, {0.47, 0.16},
        {0.32, 0.19}, {0.1, 0.13}, {-0.24, 0.12}, {-0.3, 0.07}};
    private static final double[][] CAP = {{0.24, -0.15}, {0.32, -0.17}, {0.46, -0.14}, {0.535, -0.05}, {0.535, 0.05}, {0.46, 0.14}, {0.32, 0.17}, {0.24, 0.15}};
    private static final double[][] ANKLE = {{-0.27, -0.06}, {-0.21, -0.11}, {-0.09, -0.11}, {-0.03, -0.06}, {-0.03, 0.06}, {-0.09, 0.11}, {-0.21, 0.11}, {-0.27, 0.06}};
    private static final double[] TORN = {1, 0.96, 1.06, 0.82, 1, 1.05, 0.78, 0.96};
    private static final double SHIN = 0.44;
    /** How much of the height of what stands is seen. */
    private static final double SEEN = 0.8;

    private ColossusIronArt() {
    }

    /** Four broken pieces of iron, darker than the grate that slides under them and hot along their inner edge; white-hot themselves once emptied. */
    static void paintCollar(Graphics2D g2, ColossusDraw ring) {
        double r = ring.size();
        SolidPieces iron = new SolidPieces();
        Path2D.Double hot = AuraShapes.path();
        for (double[] piece : COLLAR) {
            double middle = (piece[0] + piece[1]) / 2;
            double[] at = AuraShapes.round(ring.x(), ring.y(), middle, r * piece[3]);
            double in = r * 0.8;
            double out = in + r * piece[2];
            double[][] corners = AuraShapes.arc(at[0], at[1], in, out, piece[0], piece[1]);
            // Broken aslant, not cut.
            corners[0] = AuraShapes.round(at[0], at[1], piece[0] + 0.14, out);
            corners[corners.length / 2 - 1] = AuraShapes.round(at[0], at[1], piece[1] - 0.2, out);
            iron.add(r * 0.1, corners);
            AuraShapes.add(hot, AuraShapes.arc(at[0], at[1], in - r * 0.1, in + r * 0.14, piece[0] + 0.05, piece[1] - 0.05));
        }
        iron.paint(g2, BeingPainter.mix(RIGHT, LOOK.light(true), ring.share()), HOLLOW, ring.heat());
        AuraShapes.fill(g2, LOOK.light(false), ring.heat(), hot);
    }

    /** It is kept between two tones of its cooling, which are too near to be told apart, and once it is cold. */
    static void paintShell(Graphics2D g2, ColossusDraw hot) {
        float heat = Math.round(hot.heat() * COOLING_TONES) / (float) COOLING_TONES;
        ColossusDraw shell = new ColossusDraw(hot.piece(), hot.x(), hot.y(), hot.size(), hot.facing(), hot.share(), heat);
        double w = shell.size();
        StillPictures.paint(g2, shell, () -> new Rectangle2D.Double(shell.x() - w * 1.4, shell.y() - w * 1.4, w * 2.8, w * 2.8), g -> {
            AffineTransform board = g.getTransform();
            g.translate(shell.x(), shell.y());
            draw(g, shell);
            g.setTransform(board);
        });
    }

    /** It broke off in its stride: one boot before the lane that crosses, one behind it, and neither on a lane. */
    private static void draw(Graphics2D g2, ColossusDraw shell) {
        Iron iron = new Iron(g2, shell.size(), shell.facing(), 1.3 - 0.3 * shell.share(), shell.heat());
        iron.hip();
        // The boot further up the board first, so the nearer one stands before it.
        int near = Math.cos(shell.facing()) >= 0 ? 1 : -1;
        iron.boot(-near);
        iron.boot(near);
    }

    /** What stands is cut from posts: a ground plan, in units of {@code w} along the way it faced and across, from {@code ahead} and {@code aside} of the crossing, raised. */
    private record Iron(Graphics2D g2, double w, double facing, double tall, double heat, double ahead, double aside) {

        Iron(Graphics2D g2, double w, double facing, double tall, double heat) {
            this(g2, w, facing, tall, heat, 0, 0);
        }

        /** The boot of its {@code side}, its toe the way it walked, broken off above the ankle and hollow. */
        void boot(int side) {
            // Its shin rises up the board, so the one on the viewer's side stands further off its lane.
            double nearer = Math.max(0, side * Math.cos(this.facing));
            Iron on = this.moved(side < 0 ? 0.48 : -0.74, side * (0.4 + 0.23 * nearer));
            on.fill(EnemyEffects.faded(Color.BLACK, 0.45), on.lie(-0.03, new double[][] {{-0.34, -0.15}, {0.34, -0.23}, {0.61, -0.08}, {0.61, 0.1}, {0.34, 0.24}, {-0.34, 0.17}}));
            on.post(0, level(0.06, SOLE.length), RIGHT, SOLE);
            // The one nearer the viewer last.
            boolean toeNear = Math.sin(this.facing) > 0;
            if (!toeNear) {
                on.toe();
            }
            on.shin(side);
            if (toeNear) {
                on.toe();
            }
            if (this.heat > 0) {
                double[] mouth = on.at(-0.15, 0, SHIN);
                Glows.paint(this.g2, mouth[0], mouth[1], this.w * 0.4, LOOK.light(false), 0.45 * this.heat);
            }
        }

        /** The broad cap over its toes, the lightest of it, and the instep that slopes up from it to the shin. */
        private void toe() {
            this.post(0.06, new double[] {0.32, 0.15, 0.15, 0.32}, BeingPainter.mix(TOP, LEFT, 0.5), new double[][] {{-0.08, -0.1}, {0.26, -0.15}, {0.26, 0.15}, {-0.08, 0.1}});
            this.post(0.06, level(0.15, CAP.length), TOP, CAP);
        }

        /** The shin: torn off nearly level with two notches in it, and the hollow the core came out of, hot while it cools. */
        private void shin(int side) {
            double[][] brim = new double[ANKLE.length][];
            double[][] mouth = new double[ANKLE.length][];
            for (int i = 0; i < ANKLE.length; i++) {
                double top = SHIN * TORN[side > 0 ? i : ANKLE.length - 1 - i];
                brim[i] = this.at(ANKLE[i][0], ANKLE[i][1], top);
                mouth[i] = this.at(-0.15 + (ANKLE[i][0] + 0.15) * 0.72, ANKLE[i][1] * 0.72, top - 0.02);
            }
            this.walls(ANKLE, 0.06, brim);
            this.fill(BeingPainter.mix(LEFT, LOOK.light(true), 0.6 * this.heat), brim);
            this.fill(BeingPainter.mix(HOLLOW, LOOK.light(false), this.heat), mouth);
        }

        /** The plate of its hip, torn off and fallen beside the way it came. */
        void hip() {
            Iron on = this.moved(-0.75, -0.46);
            double[][] plan = {{-0.2, -0.1}, {-0.02, -0.17}, {0.1, -0.09}, {0.05, 0}, {0.16, 0.06}, {0.09, 0.13}, {0.14, 0.2}, {-0.06, 0.24}, {-0.17, 0.12}};
            on.post(0, level(0.05, plan.length), MIDDLE, plan);
            Path2D.Double rivets = AuraShapes.path();
            for (double[] rivet : new double[][] {{-0.11, -0.05}, {0.03, -0.09}, {-0.04, 0.16}}) {
                double[] hole = on.at(rivet[0], rivet[1], 0.05);
                AuraShapes.addDisc(rivets, hole[0], hole[1], this.w * 0.024);
            }
            AuraShapes.fill(this.g2, BeingPainter.mix(HOLLOW, LOOK.light(false), this.heat), 1, rivets);
        }

        private Iron moved(double along, double across) {
            return new Iron(this.g2, this.w, this.facing, this.tall, this.heat, this.ahead + along, this.aside + across);
        }

        private double[][] lie(double up, double[][] plan) {
            double[][] lies = new double[plan.length][];
            for (int i = 0; i < plan.length; i++) {
                lies[i] = this.at(plan[i][0], plan[i][1], up);
            }
            return lies;
        }

        private static double[] level(double high, int corners) {
            double[] tops = new double[corners];
            Arrays.fill(tops, high);
            return tops;
        }

        private void post(double from, double[] tops, Color top, double[][] plan) {
            double[][] roof = new double[plan.length][];
            for (int i = 0; i < plan.length; i++) {
                roof[i] = this.at(plan[i][0], plan[i][1], tops[i]);
            }
            this.walls(plan, from, roof);
            this.fill(top, roof);
        }

        /** The walls from {@code foot} high up to {@code roof} that face the viewer, toned by the side they face. */
        private void walls(double[][] plan, double foot, double[][] roof) {
            for (int i = 0; i < plan.length; i++) {
                int next = (i + 1) % plan.length;
                double[] a = this.at(plan[i][0], plan[i][1], foot);
                double[] b = this.at(plan[next][0], plan[next][1], foot);
                double across = b[0] - a[0];
                if (across < 0) {
                    double leans = (b[1] - a[1]) / across;
                    this.fill(leans > 0.35 ? LEFT : leans > -0.35 ? MIDDLE : RIGHT, a, b, roof[next], roof[i]);
                }
            }
        }

        private void fill(Color color, double[]... corners) {
            this.g2.setColor(color);
            this.g2.fill(FlatShapes.polygon(corners));
        }

        /** The place on the board of a point of the plan, {@code up} over the ground. */
        private double[] at(double along, double across, double up) {
            double cos = Math.cos(this.facing);
            double sin = Math.sin(this.facing);
            double x = this.ahead + along;
            double y = this.aside + across;
            return new double[] {(x * cos - y * sin) * this.w, (x * sin + y * cos - up * this.tall * SEEN) * this.w};
        }
    }
}
