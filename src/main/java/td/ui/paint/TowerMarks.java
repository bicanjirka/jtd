package td.ui.paint;

import td.ui.render.TowerLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The table of tower marks: the flat symbol a tower's buy tile and its Info pane show, in three tones of the tower's
 * colour. The board picture is too fine to read at either size, so a mark is drawn for them.
 */
public final class TowerMarks {

    /** The grid a mark is drawn on: a tile's side, its key chip over the top left and its price over the bottom. */
    private static final double UNIT = 40;
    private static final double CENTRE = UNIT / 2;
    private static final float LIGHTENING = 0.6f;

    private static final Map<TowerLook, List<Layer>> SYMBOLS = Map.ofEntries(
            // A rifle under its scope.
            Map.entry(TowerLook.SNIPER, List.of(
                    layer(Tone.SHADE, -42, "M6 19V25H11L14.5 22.4H18V19Z"),
                    layer(Tone.BODY, -42, "M10 17.8H25V22.4H10Z M24 18.7H38V21.5H24Z M36.6 17.8H40V22.4H36.6Z"),
                    layer(Tone.LIGHT, -42, "M15 13.4H23.4A1.7 1.7 0 0 1 23.4 16.8H15A1.7 1.7 0 0 1 15 13.4Z"
                            + " M18 16.4H20V18H18Z"))),
            // A catapult, its arm thrown up with the stone.
            Map.entry(TowerLook.BURST, List.of(
                    layer(Tone.SHADE, "M7 25H34V29H7Z"),
                    layer(Tone.BODY, "M17 26L13.5 16.5H9.5V26Z O12 29 3.8 O29 29 3.8"),
                    layer(Tone.LIGHT, "M12.8 25L25.6 10.6L28.2 13L15.4 27.2Z O27.6 10.6 4.6"))),
            // A fat barrel braced on its plate.
            Map.entry(TowerLook.MORTAR, List.of(
                    layer(Tone.SHADE, "M7 28H34V32H7Z M28 29L22 19L25.5 18L34 29Z"),
                    layer(Tone.BODY, -58, "M14.3 14.1H30V27.1H14.3A5 5 0 0 1 9.3 22.1V19.1A5 5 0 0 1 14.3 14.1Z"),
                    layer(Tone.SHADE, -58, "M19.3 14.1H21.9V27.1H19.3Z"),
                    layer(Tone.LIGHT, -58, "M28.8 12.9H33.4V28.3H28.8Z"))),
            // A faceted spire between its missiles.
            Map.entry(TowerLook.AERIE, List.of(
                    layer(Tone.BODY, "M20 3L25.5 17L20 32L14.5 17Z M30.5 12L33.5 20L30.5 28L27.5 20Z"
                            + " M9.5 17L12 23L9.5 29L7 23Z"),
                    layer(Tone.LIGHT, "M20 3L14.5 17L20 20Z M30.5 12L27.5 20L30.5 21.6Z M9.5 17L7 23L9.5 24.4Z"),
                    layer(Tone.SHADE, "M20 20L25.5 17L20 32Z"))),
            // A flame.
            Map.entry(TowerLook.SCORCHER, List.of(
                    layer(Tone.BODY, "M22 4C24 12 32 15 31 24C30.5 31 25 32.5 20 32.5C14 32.5 9 29 9 23C9 18 12 15 14 12"
                            + "C15 16 16 17 18 18C19 13 19 9 22 4Z"),
                    layer(Tone.LIGHT, "M21 18C22 22 26 24 25 27.5C24 31 22 31.5 20 31.5C17 31.5 14.5 29.5 14.5 26"
                            + "C14.5 23 20 22 21 18Z"))),
            // A cut stone with its rune.
            Map.entry(TowerLook.OBELISK, List.of(
                    layer(Tone.SHADE, "M22.5 31V4L27 9L29 31Z M10 30H33V33H10Z"),
                    layer(Tone.BODY, "M14.5 31L16 9L22.5 4V31Z"),
                    layer(Tone.LIGHT, "M18.5 16H20.3V24H18.5Z M19.4 12.6L22 16.8H16.8Z"))),
            // A lighthouse and its beam.
            Map.entry(TowerLook.BEACON, List.of(
                    layer(Tone.SHADE, "M23 10L36.5 5V18L23 13Z"),
                    layer(Tone.BODY, "M16.2 15H23.8L26.4 32.5H13.6Z"),
                    layer(Tone.SHADE, "M15.4 20H24.6L25.3 24.4H14.7Z M14 13.8H26V16.2H14Z M15 7.5L20 2.5L25 7.5Z"),
                    layer(Tone.LIGHT, "M16.6 7.5H23.4V13.8H16.6Z"))));

    private static final Map<TowerLook, List<Layer>> MARKS = marks();

    private TowerMarks() {
    }

    private static Map<TowerLook, List<Layer>> marks() {
        Map<TowerLook, List<Layer>> marks = new EnumMap<>(TowerLook.class);
        for (TowerLook look : TowerLook.values()) {
            marks.put(look, SYMBOLS.get(towerOf(look)));
        }
        return marks;
    }

    /** The look of the tower {@code look} grew from: a fork or an identity wears its tower's symbol in its own colour. */
    private static TowerLook towerOf(TowerLook look) {
        return switch (look) {
            case SNIPER, BURST, OBELISK, BEACON, MORTAR, AERIE, SCORCHER -> look;
            case STORMCALLER, HEXER -> TowerLook.BURST;
            case RUNE_OF_STILLNESS, RUNE_OF_AGES, RUNE_OF_SHADOW -> TowerLook.OBELISK;
            case RUBY, SHADE, MOONSTONE, BLOODSTONE -> TowerLook.AERIE;
            case SOULFIRE -> TowerLook.SCORCHER;
        };
    }

    private enum Tone {
        SHADE, BODY, LIGHT;

        Color of(Color tower) {
            return switch (this) {
                case SHADE -> Tones.of(tower).shade();
                case BODY -> tower;
                case LIGHT -> Tones.toward(tower, Color.WHITE, LIGHTENING);
            };
        }
    }

    private record Layer(Tone tone, Shape shape) {
    }

    private static Layer layer(Tone tone, String path) {
        return layer(tone, 0, path);
    }

    /** {@code path} turned {@code degrees} about the tile's middle. */
    private static Layer layer(Tone tone, double degrees, String path) {
        return new Layer(tone, AffineTransform.getRotateInstance(Math.toRadians(degrees), CENTRE, CENTRE)
                .createTransformedShape(PictogramPath.parse(path)));
    }

    /** {@code look}'s mark centred on the pen, for a tile {@code size} wide. */
    public static void paint(Graphics2D g2, TowerLook look, double size) {
        Color tower = TowerLooks.color(look);
        AffineTransform pen = g2.getTransform();
        g2.scale(size / UNIT, size / UNIT);
        g2.translate(-CENTRE, -CENTRE);
        for (Layer layer : MARKS.get(look)) {
            g2.setColor(layer.tone().of(tower));
            g2.fill(layer.shape());
        }
        g2.setTransform(pen);
    }
}
