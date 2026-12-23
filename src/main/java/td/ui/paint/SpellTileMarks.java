package td.ui.paint;

import td.ui.paint.MarkLayers.Layer;
import td.ui.paint.MarkLayers.Tone;
import td.ui.render.SpellLook;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The table of spell tile marks: the flat symbol a spell's tile on the spell bar shows, in three tones of the spell's
 * colour, drawn as a tower's tile mark is, each one silhouette among its siblings. A spell the player never casts from
 * the bar wears its pip's mark, grown to the tile with a shade under it.
 */
public final class SpellTileMarks {

    /** How wide a pip's mark grows on the tile's grid, a pip's radius being one. */
    private static final double PIP_SCALE = 15;
    /** How far a mark's shade falls below and to the right of it. */
    private static final double SHADE_DROP = 1.4;

    private static final Map<SpellLook, List<Layer>> DRAWN = Map.ofEntries(
            Map.entry(SpellLook.LONG_SHOT, List.of(
                    layer(Tone.SHADE, -32, "M23.4 19.4H31C34 19.4 36.6 21 37.6 22.4C36.6 23.8 34 25.4 31 25.4H23.4Z"),
                    layer(Tone.LIGHT, -32, "M2.6 18.4H18.6V19.8H2.6Z M6.6 21.4H18.6V22.8H6.6Z M10.6 15.4H18.6V16.8H10.6Z"),
                    layer(Tone.BODY, -32, "M23 16.6H30.6C33.6 16.6 36.2 18.2 37.2 19.6C36.2 21 33.6 22.6 30.6 22.6H23Z"),
                    layer(Tone.LIGHT, -32, "M20.2 16.6H23V22.6H20.2Z M25 17.8H31.4C32.8 17.8 34 18.2 35 18.8H25Z"))),
            Map.entry(SpellLook.STORM_CLOUD, List.of(
                    layer(Tone.SHADE, "M12.6 27.4A6 6 0 0 1 12 15.6A8 8 0 0 1 27 13.4A7 7 0 0 1 28.6 27.4Z"),
                    layer(Tone.BODY, "M12 25.4A6 6 0 0 1 11.4 13.6A8 8 0 0 1 26.4 11.4A7 7 0 0 1 28 25.4Z"),
                    layer(Tone.LIGHT, "M21.8 20.6L15.8 29.2H19.4L17.4 35L25.2 25.8H21.2L23.8 20.6Z"))),
            Map.entry(SpellLook.EFFIGY, List.of(
                    layer(Tone.SHADE, "M9.6 18.4H31.8V23.4H25.2V33H22V27.6H19.4V33H16.2V23.4H9.6Z"),
                    layer(Tone.BODY, "O20 11.4 5 M8.6 17.4H30.8V22.4H24.2V32H21V26.6H18.4V32H15.2V22.4H8.6Z"),
                    layer(Tone.LIGHT, "M27.6 4.4L29.6 6.4L21.4 14.6L19.4 12.6Z O28.8 5.2 2.2 M17.2 19.4H20.8V21"
                            + "H17.2Z"))),
            Map.entry(SpellLook.SOUL_HUNT, List.of(
                    layer(Tone.BODY, "M8.6 33V19.4C8.6 12.6 13.4 8 19.4 8C25.4 8 30.2 12.6 30.2 19.4V33L26.6 30.2L23 33.4"
                            + "L19.4 30.2L15.8 33.4L12.2 30.2Z"),
                    layer(Tone.LIGHT, "M12 18.6C12.2 14.4 15 11.4 19 11V13C16.2 13.4 14.4 15.6 14.2 18.6Z"),
                    layer(Tone.SHADE, "M37.2 5.4C33.8 11.6 28.8 15.6 21.6 17.6L21.2 15.4C27.2 13.8 31.6 10.6 35 5Z "
                            + "M38 11.6C35 17 30.2 20.4 23.8 22L23.4 19.8C28.8 18.4 32.8 15.6 35.8 11.2Z "
                            + "M38.2 17.8C35.8 22.2 31.6 25.2 26.4 26.4L26 24.2C30.6 23 34 20.6 36 17.4Z"))),
            Map.entry(SpellLook.DRAGON_FLIGHT, List.of(
                    layer(Tone.BODY, "M20 14.6L34 8.4L31.4 24.4L28 21L25.6 27L22.6 22.6L20 27.6L17.4 22.6L14.4 27"
                            + "L12 21L8.6 24.4L6 8.4Z"),
                    layer(Tone.LIGHT, "M20 14.6L34 8.4L33.6 10.8L20 17.2Z M20 14.6L6 8.4L6.4 10.8L20 17.2Z"),
                    layer(Tone.SHADE, "M18.4 11.4H21.6L22.6 31H17.4Z O20 10.4 2.8"))),
            Map.entry(SpellLook.WHITEOUT, List.of(
                    layer(Tone.SHADE, "M21 17C26.6 17 29 21.4 28.4 26.6C27.8 31.6 24.6 35 20.6 35"
                            + "C16.6 35 13.8 31.8 13.8 27C13.8 21.6 16 17 21 17Z"),
                    layer(Tone.BODY, "M20 15.4C25.6 15.4 28 19.8 27.4 25C26.8 30 23.6 33.4 19.6 33.4"
                            + "C15.6 33.4 12.8 30.2 12.8 25.4C12.8 20 15 15.4 20 15.4Z O12.4 14.4 2.4 O16 10.4 2.5 "
                            + "O21 9 2.6 O26.2 10.2 2.4 O29.4 14.4 2.2"),
                    layer(Tone.LIGHT, "M16.4 21.6C16.8 19.6 18 18.4 19.8 18.2L20 19.8C18.8 20 18.2 20.8 18 22Z"))),
            Map.entry(SpellLook.EAGLES, List.of(
                    layer(Tone.BODY, "M7.6 36C7.6 24 10.2 13.6 18.2 9.2C22.8 6.8 28.4 7.2 31.2 10.4L29.4 19.8"
                            + "C27.4 20.6 26.2 22.2 26.2 24.8C26.2 28.8 28.2 32.2 30.8 36Z"),
                    layer(Tone.SHADE, "M28 9.6C33.4 9.2 37.4 13.4 37.2 19.6C37 23 35.6 25.6 33.4 26.8"
                            + "C33.8 23.8 33.2 21.4 31.4 20.2L27.4 20.4Z O23.6 14.6 2.8"),
                    layer(Tone.LIGHT, "O24.6 13.6 1 M11.4 32C11.6 22.6 14 16 19.2 12.4L20.4 14.2"
                            + "C16.4 17.6 14.6 23.6 14.6 32Z"))),
            Map.entry(SpellLook.ICE_SHOCKWAVE, List.of(
                    layer(Tone.BODY, "M20 12.6A7.4 7.4 0 1 1 20 27.4A7.4 7.4 0 1 1 20 12.6Z M20 14.8"
                            + "A5.2 5.2 0 1 0 20 25.2A5.2 5.2 0 1 0 20 14.8Z M20 16.6L22.4 20L20 23.4L17.6 20Z "
                            + "M28.7 24.7L36.6 24.5L29.9 20.3L28.1 22.2Z M20.7 29.7L23.5 33.1L24.2 28.8L22.2 28.1Z "
                            + "M11.6 25.2L7.8 32.2L14.8 28.4L14.1 25.9Z M11.2 15.8L6.9 16.5L10.3 19.3L11.9 17.8Z "
                            + "M19.7 10.1L15.5 3.4L15.3 11.3L17.8 11.9Z M28.1 14.5L29.6 10.4L25.5 11.9L25.9 14.1Z"),
                    layer(Tone.LIGHT, "M28.7 24.7L36.6 24.5L29.3 22.5Z M20.7 29.7L23.5 33.1L22.5 29.3Z M11.6 25.2"
                            + "L7.8 32.2L13.2 26.8Z M11.2 15.8L6.9 16.5L10.7 17.5Z M19.7 10.1L15.5 3.4L17.5 10.7Z "
                            + "M28.1 14.5L29.6 10.4L26.8 13.2Z"))),
            Map.entry(SpellLook.AIR_STRIKE, List.of(
                    layer(Tone.SHADE, "M22.4 13.4L23.6 18.4L29.2 20V21.2L23.6 20.8L23.2 25L25 26.2V27.2L22.4 26.6"
                            + "L19.8 27.2V26.2L21.6 25L21.2 20.8L15.6 21.2V20L21.2 18.4Z"),
                    layer(Tone.BODY, "M18 4.2L20.4 14L31.4 17.2V19.6L20.4 18.6L19.6 27L23.2 29.4V31.4L18 30.2"
                            + "L12.8 31.4V29.4L16.4 27L15.6 18.6L4.6 19.6V17.2L15.6 14Z"),
                    layer(Tone.LIGHT, "M17.4 7.4H18.6V26H17.4Z"))),
            Map.entry(SpellLook.MENHIR, List.of(
                    layer(Tone.SHADE, "M3.6 25.6H36.4V30.4H3.6Z"),
                    layer(Tone.BODY, "M11.8 31.4L13.4 18.6L16.6 10.2L21.4 5.6L25.4 7.4L27 13.6L28.4 31.4Z"),
                    layer(Tone.SHADE, "M21.4 5.6L25.4 7.4L27 13.6L28.4 31.4H24.2L23.6 14.6Z"),
                    layer(Tone.LIGHT, "M16.6 14.6L18.2 14L19.2 18.8L21.4 17.6L22 19L19.6 20.4L20.8 26.2L19.2 26.6"
                            + "Z"))),
            Map.entry(SpellLook.LIGHTFALL, List.of(
                    layer(Tone.SHADE, "M20 27.4C27.2 27.4 33 29.4 33 32C33 34.6 27.2 36.6 20 36.6C12.8 36.6 7 34.6 7 32"
                            + "C7 29.4 12.8 27.4 20 27.4Z"),
                    layer(Tone.BODY, "M20 25.6C27.2 25.6 33 27.6 33 30.2C33 32.8 27.2 34.8 20 34.8C12.8 34.8 7 32.8 7 30.2"
                            + "C7 27.6 12.8 25.6 20 25.6Z M10.8 2H12V9.6H10.8Z M19.8 -4.8H21V2.8H19.8Z M28.4 4.4H29.6V12H28.4Z"),
                    layer(Tone.LIGHT, "M20 27.6C24.4 27.6 27.6 28.8 27.6 30.2C27.6 31.6 24.4 32.6 20 32.6"
                            + "C15.6 32.6 12.4 31.6 12.4 30.2C12.4 28.8 15.6 27.6 20 27.6Z "
                            + "M11.4 11L12.7 14.3L16 15.6L12.7 16.9L11.4 20.2L10.1 16.9L6.8 15.6L10.1 14.3Z M20.4 4.2L21.9 8.1L25.8 9.6L21.9 11.1L20.4 15L18.9 11.1L15 9.6L18.9 8.1Z M29 13.4L30.2 16.4L33.2 17.6L30.2 18.8L29 21.8L27.8 18.8L24.8 17.6L27.8 16.4Z"))),
            Map.entry(SpellLook.MORALE, List.of(
                    layer(Tone.SHADE, "M5 24C5 19.6 11.8 16.4 20 16.4C28.2 16.4 35 19.6 35 24H30.6C30.6 21.8 26 19.6 20 19.6"
                            + "C14 19.6 9.4 21.8 9.4 24Z"),
                    layer(Tone.LIGHT, "M14.4 29H19.2V17.6H22.8L16.8 7.6L10.8 17.6H14.4Z"),
                    layer(Tone.SHADE, "M5 24C5 28.4 11.8 31.6 20 31.6C28.2 31.6 35 28.4 35 24H30.6C30.6 26.2 26 28.4 20 28.4"
                            + "C14 28.4 9.4 26.2 9.4 24Z"),
                    layer(Tone.BODY, "M26.6 11H31.4V24.4H35L29 34.4L23 24.4H26.6Z"))),
            Map.entry(SpellLook.BREACH, List.of(
                    layer(Tone.BODY, "M5.6 20.6L9.4 14.2L14.6 13.4L17.6 10.4L23.4 12.2L28.6 11.6L33.4 17.2"
                            + "L34.6 22.6L30.4 27.6L24.2 27.4L19.6 30.6L13.4 28.2L8.4 27Z"),
                    layer(Tone.SHADE, "M10.2 20.6L12.6 16.8L16.4 16.2L18.6 13.8L22.8 15.4L26.8 15L29.8 18.6"
                            + "L30.4 22.2L27.8 24.6L23.2 24.4L19.6 26.8L15 25L11.6 24Z"),
                    layer(Tone.LIGHT, "M2.4 18.4L6.4 20.2L5.8 21.6L2 19.8Z M37.6 24.8L33.8 22.6L34.6 21.4"
                            + "L38.2 23.4Z M18.4 3.6L19.4 10.4L17.8 10.6Z M22.2 36.4L21 30L22.6 29.6Z"))));

    private static final Map<SpellLook, List<Layer>> MARKS = marks();

    private SpellTileMarks() {
    }

    private static Map<SpellLook, List<Layer>> marks() {
        Map<SpellLook, List<Layer>> marks = new EnumMap<>(SpellLook.class);
        for (SpellLook look : SpellLook.values()) {
            marks.put(look, DRAWN.getOrDefault(look, fromPip(look)));
        }
        return marks;
    }

    private static List<Layer> fromPip(SpellLook look) {
        Shape pip = SpellLooks.mark(look);
        AffineTransform onTile = new AffineTransform(PIP_SCALE, 0, 0, PIP_SCALE, MarkLayers.CENTRE, MarkLayers.CENTRE);
        AffineTransform shaded = AffineTransform.getTranslateInstance(SHADE_DROP, SHADE_DROP);
        shaded.concatenate(onTile);
        return List.of(new Layer(Tone.SHADE, shaded.createTransformedShape(pip)),
                new Layer(Tone.BODY, onTile.createTransformedShape(pip)));
    }

    private static Layer layer(Tone tone, String path) {
        return MarkLayers.layer(tone, path);
    }

    private static Layer layer(Tone tone, double degrees, String path) {
        return MarkLayers.layer(tone, degrees, path);
    }

    /** {@code look}'s tile mark centred on the pen, for a tile {@code size} wide. */
    public static void paint(Graphics2D g2, SpellLook look, double size) {
        MarkLayers.paint(g2, MARKS.get(look), SpellLooks.color(look), size);
    }
}
