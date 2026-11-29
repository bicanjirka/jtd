package td.ui;

import td.ui.render.Palette;
import td.ui.render.ShellTrail;
import td.ui.render.TrailLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.util.List;

/**
 * A shell's tail in flight, a Mortar's or a spell's: a soft glow round a hot streak that thins and cools toward its end,
 * and what each kind sheds as it goes. Every piece is a function of the tail's points and seed; nothing is stored.
 */
final class ShellTrailArt {

    private static final Color NAPALM_GLOW = new Color(0xff5a1e);
    private static final Color TAR_TRAIL_GLOW = new Color(0x9a7ad0);
    private static final Color CRYO_GLOW = new Color(0xaae6ff);
    private static final Color FLARE_GLOW = new Color(0xfff2a8);
    private static final Color FLARE_SPARK = new Color(0xffb43a);
    private static final Color TRAIL_SMOKE = new Color(0x8a8480);
    private static final Color FLARE_SMOKE = new Color(0xd8d4c8);

    private ShellTrailArt() {
    }

    /** A tail's glow, its streak and the streak's hottest colour, at its head. */
    private record TrailTones(Color glow, Color body, Color hot) {
    }

    private static TrailTones tonesOf(TrailLook look) {
        return switch (look) {
            case NAPALM -> new TrailTones(NAPALM_GLOW, ParticleArt.ORANGE_FIRE, ParticleArt.YELLOW_FIRE);
            case TAR -> new TrailTones(TAR_TRAIL_GLOW, ParticleArt.TAR.body(), ParticleArt.TAR.highlight());
            case CRYO -> new TrailTones(CRYO_GLOW, CRYO_GLOW, Color.WHITE);
            case FLARE -> new TrailTones(FLARE_GLOW, FLARE_GLOW, new Color(0xfffbe0));
            case NUKE -> new TrailTones(NukeBlastArt.NUKE_GLOW, new Color(0xe8f4b0), ParticleArt.WHITE_HOT);
            case STORM -> new TrailTones(SpellArt.STORM_GLOW, SpellArt.STORM_BODY, Color.WHITE);
            case ARCANE -> new TrailTones(SpellArt.ARCANE_GLOW, SpellArt.ARCANE_BODY, SpellArt.ARCANE_HOT);
            case DOOM -> hexTones(Palette.STATUS_MARKER_DOOM);
            case BLIGHT -> hexTones(Palette.STATUS_MARKER_BLIGHT);
            case BACKLASH -> hexTones(Palette.STATUS_MARKER_BACKLASH);
        };
    }

    /** A curse's tail: its hex's colour, white at its head. */
    private static TrailTones hexTones(Palette hex) {
        Color color = Java2DFrameRenderer.colorFor(hex);
        return new TrailTones(color, ParticleArt.mix(color, Color.WHITE, 0.3), ParticleArt.mix(color, Color.WHITE,
                0.8));
    }

    /**
     * A shell's tail, head radius {@code radius}: a soft glow round a hot streak that thins and cools toward its end,
     * with what each kind sheds: smoke off a burning or a tarry shell, frost off a freezing one, sparks and smoke off a
     * flare.
     */
    static void trail(Graphics2D g2, ShellTrail trail, double radius) {
        List<ShellTrail.Point> points = trail.points();
        int n = points.size();
        if (n < 2) {
            return;
        }
        double r = radius * trail.width();
        TrailTones tones = tonesOf(trail.look());
        int seed = trail.seed();
        for (int i = n - 1; i >= 1; i--) {
            double s = (double) i / (n - 1);
            ShellTrail.Point point = points.get(i);
            switch (trail.look()) {
                case NAPALM -> smoke(g2, point, r, s, 0.3, TRAIL_SMOKE, 0.5);
                case TAR -> smoke(g2, point, r, s, 0.2, BlastArt.TAR_SMOKE, 0.55);
                case CRYO -> smoke(g2, point, r, s, 0.3, Color.WHITE, 0.25);
                case FLARE -> smoke(g2, point, r, s, 0.4, FLARE_SMOKE, 0.35);
                case NUKE, STORM, ARCANE, DOOM, BLIGHT, BACKLASH -> {
                }
            }
        }
        Stroke stroke = g2.getStroke();
        for (int i = n - 2; i >= 0; i--) {
            double s = (double) i / (n - 1);
            segment(g2, points.get(i), points.get(i + 1), r * (3.6 - 2.4 * s), tones.glow(), 0.22 * (1 - s));
        }
        for (int i = n - 2; i >= 0; i--) {
            double s = (double) i / (n - 1);
            double flicker = trail.look() == TrailLook.NAPALM ? 0.8 + 0.4 * ParticleArt.hash(seed, i) : 1;
            segment(g2, points.get(i), points.get(i + 1), r * (1.6 - 1.3 * s) * flicker,
                    ParticleArt.mix(tones.hot(), tones.body(), s * 1.4), 0.95 * Math.pow(1 - s, 0.6));
        }
        g2.setStroke(stroke);
        for (int k = 0; k < 4; k++) {
            int i = 1 + (int) (ParticleArt.hash(seed, k) * (n - 2));
            ShellTrail.Point point = points.get(i);
            double s = (double) i / (n - 1);
            double dx = (ParticleArt.hash(seed, 10 + k) - 0.5) * r * 2;
            double fall = r * (0.6 + 1.8 * s);
            switch (trail.look()) {
                case CRYO -> ParticleArt.glint(g2, point.x() + dx,
                        point.y() + (ParticleArt.hash(seed, 20 + k) - 0.5) * r * 2, r * 0.8 * (1 - s), Color.WHITE,
                        1 - s);
                case FLARE -> ParticleArt.flat(g2, point.x() + dx, point.y() + fall, r * 0.24, FLARE_SPARK, 1 - s);
                case TAR -> ParticleArt.glob(g2, point.x() + dx * 0.5, point.y() + fall, r * 0.28, 1 - s);
                case NAPALM -> ParticleArt.flat(g2, point.x() + dx, point.y() + fall * 0.6, r * 0.2,
                        ParticleArt.YELLOW_FIRE, 1 - s);
                case STORM -> ParticleArt.glint(g2, point.x() + dx * 1.4,
                        point.y() + (ParticleArt.hash(seed, 20 + k) - 0.5) * r * 2.8, r * 0.9 * (1 - s), tones.body(),
                        1 - s);
                case ARCANE, DOOM, BACKLASH -> ParticleArt.glint(g2, point.x() + dx, point.y() - fall * 0.5,
                        r * 0.7 * (1 - s), tones.hot(), 1 - s);
                case BLIGHT -> ParticleArt.flat(g2, point.x() + dx * 0.5, point.y() + fall, r * 0.26, tones.body(),
                        1 - s);
                case NUKE -> {
                }
            }
        }
    }

    /** One piece of a tail between two of its points, {@code width} across, round at both ends. */
    private static void segment(Graphics2D g2, ShellTrail.Point from, ShellTrail.Point to, double width, Color color,
                                double alpha) {
        if (width <= 0.2 || alpha <= 0) {
            return;
        }
        g2.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ParticleArt.faded(color, alpha));
        g2.draw(new Line2D.Double(from.x(), from.y(), to.x(), to.y()));
    }

    /** Smoke shed off a tail behind its first {@code from} of it, rising and spreading as it goes. */
    private static void smoke(Graphics2D g2, ShellTrail.Point point, double r, double s, double from, Color color,
                              double alpha) {
        if (s > from) {
            ParticleArt.flat(g2, point.x(), point.y() - r * 1.2 * s, r * (0.5 + 1.1 * s), color, alpha * (1 - s));
        }
    }
}
