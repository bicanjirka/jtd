package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.render.EffectLook;
import td.ui.render.FlightTrail;
import td.ui.render.LoadedShell;
import td.ui.render.ShellDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;

/**
 * A Mortar's shell in flight: flat metal lit from the upper left, told by its outline and its band of colour, its tail
 * behind it and its shadow on the ground under it.
 */
final class ShellArt {

    /** How much nearer the eye, and so larger, a shell is for each cell it is up. */
    private static final double NEARER = 0.07;
    /** How far behind its middle a shell's tail comes out from under it, in half its length. */
    private static final double TAIL_BEGINS = 0.75;
    private static final double CARRIED_TAIL = 1.05;
    /** A shell that carries a payload is dipped in it from here to here along it, in half lengths. */
    private static final double DIPPED_FROM = -0.9;
    private static final double DIPPED_TO = -0.25;
    private static final int ROUNDED = 3;
    private static final double SHADOW_WIDTH = 0.62;
    /** How much of a shell's width its gloss takes: a streak on metal, a whole facet on ice. */
    private static final double STREAK = 0.17;
    private static final double FACET = 0.4;
    /** A Nuke's tail drum: where it lies behind the bomb, and how much narrower it is. */
    private static final double[][] DRUM = {{-1.34, 0.76}, {-0.98, 0.76}};

    private ShellArt() {
    }

    /**
     * How a kind is cast: half its length and half its width in cells, and its parts from tail to nose, the last of
     * them its body. The bands lie on the body.
     */
    private record Cast(double length, double round, ShellBody.Part body, List<ShellBody.Part> bands) {

        private static final double[][] OGIVE = smooth(new double[][] {{-1, 0.72}, {-0.86, 0.9}, {-0.6, 1}, {0.05, 1}, {0.35, 0.9},
            {0.62, 0.66}, {0.84, 0.36}, {1, 0}});
        private static final double[][] BOMB = smooth(new double[][] {{-1, 0.3}, {-0.72, 0.5}, {-0.4, 0.86}, {-0.1, 1}, {0.3, 1},
            {0.6, 0.84}, {0.82, 0.54}, {0.95, 0.24}, {1, 0}});
        private static final double[][] EGG = smooth(new double[][] {{-0.95, 0.36}, {-0.7, 0.56}, {-0.4, 0.84}, {-0.08, 0.99},
            {0.25, 1}, {0.55, 0.88}, {0.78, 0.64}, {0.93, 0.34}, {1, 0}});
        private static final double[][] CAN = smooth(new double[][] {{-1, 0}, {-0.97, 0.5}, {-0.86, 0.84}, {-0.7, 1}, {0.7, 1},
            {0.86, 0.84}, {0.97, 0.5}, {1, 0}});
        private static final double[][] FACETED = {{-1, 0.5}, {-0.6, 1}, {0.15, 1}, {1, 0}};
        private static final double[][] CASK = smooth(new double[][] {{-1, 0}, {-0.98, 0.64}, {-0.6, 0.88}, {-0.2, 1}, {0.2, 1},
            {0.6, 0.88}, {0.96, 0.66}, {1, 0}});

        private static final Cast NORMAL = cast(0.19, 0.088, OGIVE, iron(EffectLook.SHELL_IRON))
                .band(EffectLook.SHELL_BAND, -0.62, -0.34);
        private static final Cast HEAVY = cast(0.27, 0.15, BOMB, iron(EffectLook.HEAVY_IRON))
                .band(EffectLook.HEAVY_BAND, -0.12, 0.18);
        private static final Cast NUKE = cast(0.36, 0.21, EGG, tones(EffectLook.NUKE_CASE_DARK, EffectLook.NUKE_CASE,
                EffectLook.NUKE_CASE_LIT)).band(EffectLook.NUKE_BAND, 0.28, 0.5);
        private static final Cast NAPALM = cast(0.21, 0.115, CAN, tones(EffectLook.BLAST_COOLED, EffectLook.NAPALM_CASE,
                EffectLook.BLAST_FIRE)).band(EffectLook.BLAST_FIRE_HOT, -0.16, 0.16);
        private static final Cast TAR = cast(0.21, 0.145, CASK, tones(EffectLook.TAR_DEEP, EffectLook.TAR_CASK, EffectLook.TAR_RING))
                .band(EffectLook.TAR_HOOP, -0.74, -0.5).band(EffectLook.TAR_HOOP, 0.5, 0.74);
        private static final Cast CRYO = cast(0.25, 0.115, FACETED, new ShellBody.Tones(BlastPen.color(
                EffectLook.CRYO_SHADE), BlastPen.color(EffectLook.CRYO_ICE), BlastPen.color(EffectLook.CRYO_BRIGHT), FACET));
        private static final Cast FLARE = cast(0.17, 0.085, OGIVE, iron(EffectLook.FLARE_CASE));

        static Cast of(LoadedShell kind) {
            return switch (kind) {
                case NORMAL -> NORMAL;
                case HEAVY -> HEAVY;
                case NUKE -> NUKE;
                case NAPALM -> NAPALM;
                case TAR -> TAR;
                case CRYO -> CRYO;
                case FLARE -> FLARE;
            };
        }

        private static Cast cast(double length, double round, double[][] outline, ShellBody.Tones tones) {
            return new Cast(length, round, new ShellBody.Part(outline, outline[0][0], outline[outline.length - 1][0], tones), List.of());
        }

        /** With one more band round it, nearer its nose than those it has. */
        private Cast band(EffectLook look, double from, double to) {
            List<ShellBody.Part> more = new ArrayList<>(this.bands);
            more.add(this.ring(BlastPen.color(look), from, to));
            return new Cast(this.length, this.round, this.body, List.copyOf(more));
        }

        /** Dipped in {@code payload}, in place of its own band if that lies there. */
        Cast dippedIn(LoadedShell payload) {
            List<ShellBody.Part> kept = new ArrayList<>();
            kept.add(this.ring(BlastPen.color(dipOf(payload)), DIPPED_FROM, DIPPED_TO));
            this.bands.stream().filter(band -> band.from() > DIPPED_TO).forEach(kept::add);
            return new Cast(this.length, this.round, this.body, kept);
        }

        private ShellBody.Part ring(Color color, double from, double to) {
            return new ShellBody.Part(this.body.outline(), from, to, this.body.tones().band(color));
        }

        private static EffectLook dipOf(LoadedShell payload) {
            return switch (payload) {
                case NAPALM -> EffectLook.BLAST_FIRE;
                case TAR -> EffectLook.TAR_LIT;
                case CRYO -> EffectLook.CRYO_ICE;
                case NORMAL, HEAVY, NUKE, FLARE -> EffectLook.SHELL_BAND;
            };
        }

        /** {@code outline} rounded off between its points, {@link #ROUNDED} steps to each. */
        private static double[][] smooth(double[][] outline) {
            double[][] round = new double[(outline.length - 1) * ROUNDED + 1][];
            for (int i = 0; i < outline.length - 1; i++) {
                double[] a = outline[Math.max(0, i - 1)];
                double[] b = outline[i];
                double[] c = outline[i + 1];
                double[] d = outline[Math.min(outline.length - 1, i + 2)];
                for (int step = 0; step < ROUNDED; step++) {
                    double t = (double) step / ROUNDED;
                    round[i * ROUNDED + step] = new double[] {b[0] + (c[0] - b[0]) * t, 0.5 * (2 * b[1] + (c[1] - a[1]) * t
                            + (2 * a[1] - 5 * b[1] + 4 * c[1] - d[1]) * t * t + (3 * b[1] - a[1] - 3 * c[1] + d[1]) * t * t * t)};
                }
            }
            round[round.length - 1] = outline[outline.length - 1];
            return round;
        }

        /** Metal of one tone, its shade and light mixed from it. */
        private static ShellBody.Tones iron(EffectLook look) {
            Color body = BlastPen.color(look);
            return new ShellBody.Tones(BeingPainter.mix(body, BlastPen.color(EffectLook.SHELL_SHADE), 0.62), body,
                    BeingPainter.mix(body, BlastPen.color(EffectLook.SHELL_SHINE), 0.55), STREAK);
        }

        private static ShellBody.Tones tones(EffectLook shade, EffectLook body, EffectLook light) {
            return new ShellBody.Tones(BlastPen.color(shade), BlastPen.color(body), BlastPen.color(light), STREAK);
        }
    }

    static void paint(Graphics2D g2, ShellDraw shell, int scale) {
        Cast whole = Cast.of(shell.kind());
        double half = (whole.length + whole.round) * SHADOW_WIDTH * shell.size() * shell.shadow() * scale;
        LobShadow.paint(g2, shell.x(), shell.y(), half, shell.shade());
        double near = shell.size() * (1 + NEARER * shell.lift() / scale);
        FlightTrail.Point head = shell.trail().points().getFirst();
        BlastPen.round(g2, head.x(), head.y(), scale, pen -> {
            TrailShape way = new TrailShape(shell.trail(), scale, whole.length * near * TAIL_BEGINS * shell.aim().seen());
            if (shell.kind() == LoadedShell.FLARE) {
                ShellTails.starlight(pen, shell.trail().laid());
            }
            // A payload's tail takes the place of a plain shell's embers, and runs inside a Heavy's fire.
            if (shell.kind() != LoadedShell.NORMAL || shell.carried().isEmpty()) {
                ShellTails.paint(pen, shell.kind(), way, whole.round * near);
            }
            shell.carried().ifPresent(payload -> ShellTails.paint(pen, payload, way, whole.round * near * CARRIED_TAIL));
            AffineTransform flat = pen.g().getTransform();
            pen.g().rotate(shell.aim().heading());
            body(new ShellBody(pen, whole.length * near, whole.round * near, shell.aim()), shell.kind(),
                    shell.carried().map(whole::dippedIn).orElse(whole));
            pen.g().setTransform(flat);
        });
    }

    private static void body(ShellBody body, LoadedShell kind, Cast cast) {
        ShellBody.Tones tones = cast.body.tones();
        List<ShellBody.Part> parts = new ArrayList<>(cast.body.banded(cast.bands));
        if (kind == LoadedShell.HEAVY) {
            body.fins(tones, new double[] {-0.5, -1.22}, 0.95, 0.16);
        } else if (kind == LoadedShell.NUKE) {
            body.fins(tones, new double[] {-0.5, -1.2}, 1, 0);
            parts.addFirst(new ShellBody.Part(DRUM, DRUM[0][0], DRUM[1][0], tones));
        }
        body.paint(parts);
    }
}
