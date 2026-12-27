package td.ui.paint;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.List;
import java.util.function.Function;

/**
 * How a tile's mark is drawn: flat layers on a grid a tile's side wide, each in one of three tones of the mark's colour.
 * Every table of tile marks draws with it.
 */
final class MarkLayers {

    /** The grid a mark is drawn on: a tile's side, its key chip over the top left and its tag over the bottom. */
    static final double UNIT = 40;
    static final double CENTRE = UNIT / 2;
    private static final float LIGHTENING = 0.6f;

    private MarkLayers() {
    }

    /** The three tones a mark is drawn in, of its colour. */
    enum Tone {
        SHADE, BODY, LIGHT;

        Color of(Color mark) {
            return switch (this) {
                case SHADE -> Tones.of(mark).shade();
                case BODY -> mark;
                case LIGHT -> Tones.toward(mark, Color.WHITE, LIGHTENING);
            };
        }
    }

    /** One flat shape of a mark, on the grid, in one tone. */
    record Layer(Tone tone, Shape shape) {
    }

    static Layer layer(Tone tone, String path) {
        return layer(tone, 0, path);
    }

    /** {@code path} turned {@code degrees} about the tile's middle. */
    static Layer layer(Tone tone, double degrees, String path) {
        return new Layer(tone, AffineTransform.getRotateInstance(Math.toRadians(degrees), CENTRE, CENTRE)
                .createTransformedShape(PictogramPath.parse(path)));
    }

    /** {@code layers} in the tones of {@code color}, centred on the pen, for a tile {@code size} wide. */
    static void paint(Graphics2D g2, List<Layer> layers, Color color, double size) {
        paint(g2, layers, tone -> tone.of(color), size);
    }

    /** {@code layers} all in {@code color}, as one flat shape, centred on the pen, for a tile {@code size} wide. */
    static void paintSilhouette(Graphics2D g2, List<Layer> layers, Color color, double size) {
        paint(g2, layers, _ -> color, size);
    }

    private static void paint(Graphics2D g2, List<Layer> layers, Function<Tone, Color> colors, double size) {
        AffineTransform pen = g2.getTransform();
        g2.scale(size / UNIT, size / UNIT);
        g2.translate(-CENTRE, -CENTRE);
        for (Layer layer : layers) {
            g2.setColor(colors.apply(layer.tone()));
            g2.fill(layer.shape());
        }
        g2.setTransform(pen);
    }
}
