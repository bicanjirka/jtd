package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.FlatShapes;
import td.ui.render.EffectLook;
import td.ui.render.LoadedMissile;
import td.ui.render.MissileDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

/**
 * An Aerie's missile in flight: one faceted diamond for every kind, in its kind's stone, each facet as light as it
 * turns to the light from the upper left, and its kind's tail behind it.
 */
final class MissileArt {

    /**
     * The diamond in its own length: its nose ahead, its back behind, its waist to each side, and its ridge's middle.
     */
    private static final double NOSE = 0.58;
    private static final double BACK = 0.42;
    private static final double WAIST = 0.23;
    /** How steeply a front and a back facet's light changes from one end to the other. */
    private static final double FRONT_TILT = 0.5;

    private MissileArt() {
    }

    /** A stone's tones, from its shaded facet to its brightest. */
    private record Stone(Color shade, Color body, Color light) {

        static Stone of(LoadedMissile kind) {
            return switch (kind) {
                case FROST -> FROST;
                case RUBY -> RUBY;
                case SHADE -> SHADE;
                case MOONSTONE -> MOONSTONE;
            };
        }

        private static final Stone FROST = cut(EffectLook.CRYO_SHADE, EffectLook.MISSILE, EffectLook.CRYO_BRIGHT);
        private static final Stone RUBY = cut(EffectLook.RUBY_DARK, EffectLook.RUBY_STONE, EffectLook.RUBY_LIT);
        private static final Stone SHADE = cut(EffectLook.SHADE_DARK, EffectLook.SHADE_STONE, EffectLook.SHADE_LIT);
        private static final Stone MOONSTONE = cut(EffectLook.PEARL_DARK, EffectLook.PEARL, EffectLook.PEARL_LIT);

        private static Stone cut(EffectLook shade, EffectLook body, EffectLook light) {
            return new Stone(BlastPen.color(shade), BlastPen.color(body), BlastPen.color(light));
        }

        Color facing(double light) {
            return light < 0 ? BeingPainter.mix(this.body, this.shade, -light) : BeingPainter.mix(this.body, this.light, light);
        }
    }

    static void paint(Graphics2D g2, MissileDraw missile, int scale) {
        BlastPen.round(g2, missile.x(), missile.y(), scale, pen -> {
            double length = missile.length() / scale;
            MissileTails.paint(pen, missile.kind(), new TrailShape(missile.trail(), scale, length * BACK * 0.5), length * WAIST);
            AffineTransform flat = pen.g().getTransform();
            pen.g().rotate(missile.facingRadians());
            pen.g().scale(length, length);
            diamond(pen, Stone.of(missile.kind()), missile.facingRadians());
            pen.g().setTransform(flat);
        });
    }

    /** Four facets round a ridge, the two behind laid over a whole diamond so no floor shows between them. */
    private static void diamond(BlastPen pen, Stone stone, double heading) {
        double[] nose = {NOSE, 0};
        double[] back = {-BACK, 0};
        double[] left = {0, -WAIST};
        double[] right = {0, WAIST};
        double[] ridge = {0.04, 0};
        double ahead = FlatLight.toward(Math.cos(heading), Math.sin(heading));
        double aside = FlatLight.toward(Math.sin(heading), -Math.cos(heading));
        pen.fill(FlatShapes.polygon(nose, left, back, right), stone.body, 1);
        pen.fill(FlatShapes.polygon(back, left, ridge), stone.facing(Math.clamp(0.8 * aside - FRONT_TILT * ahead - 0.1, -1, 1)), 1);
        pen.fill(FlatShapes.polygon(back, right, ridge), stone.facing(Math.clamp(-0.8 * aside - FRONT_TILT * ahead - 0.1, -1, 1)), 1);
        pen.fill(FlatShapes.polygon(nose, left, ridge), stone.facing(Math.clamp(0.8 * aside + FRONT_TILT * ahead + 0.15, -1, 1)), 1);
        pen.fill(FlatShapes.polygon(nose, right, ridge), stone.facing(Math.clamp(-0.8 * aside + FRONT_TILT * ahead + 0.15, -1, 1)), 1);
    }
}
