package td.ui.paint;

import td.ui.render.MarkerLook;
import td.ui.render.SpellLook;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.EnumMap;
import java.util.Map;

/**
 * The table of spell looks, checked complete when this class loads: the colour a spell is known by and its mark, one bold
 * silhouette that is told at the size of a pip. A mark is drawn round the origin, a pip's radius being one.
 */
public final class SpellLooks {

    private record Row(Color color, Shape mark) {
    }

    private static final String DOOM_SKULL = "M12 4C16.8 4 19.4 7 19.4 10.8C19.4 13.4 18 15 16 15.8V19.6H8V15.8C6 15 4.6 13.4 "
            + "4.6 10.8C4.6 7 7.2 4 12 4Z M9 9.4A2 2 0 0 0 9 13.4A2 2 0 0 0 9 9.4Z M15 9.4A2 2 0 0 0 15 13.4A2 2 0 0 0 15 9.4Z";
    private static final String WINGS = "M2.8 9.4C6.6 6.4 9.8 7.6 12 11.2C14.2 7.6 17.4 6.4 21.2 9.4C17.6 10 15.4 12.4 14 17H10"
            + "C8.6 12.4 6.4 10 2.8 9.4Z";
    private static final String ICE_CRYSTAL = "M10.6 3.5H13.4V9.6L18.7 6.5L20.1 8.9L14.8 12L20.1 15.1L18.7 17.5L13.4 14.4"
            + "V20.5H10.6V14.4L5.3 17.5L3.9 15.1L9.2 12L3.9 8.9L5.3 6.5L10.6 9.6Z";

    private static final Map<SpellLook, Row> ROWS = checkedComplete(rows());

    private SpellLooks() {
    }

    public static Color color(SpellLook look) {
        return ROWS.get(look).color();
    }

    public static Shape mark(SpellLook look) {
        return ROWS.get(look).mark();
    }

    private static Map<SpellLook, Row> checkedComplete(Map<SpellLook, Row> rows) {
        for (SpellLook look : SpellLook.values()) {
            if (!rows.containsKey(look)) {
                throw new IllegalStateException("No row for the spell look " + look);
            }
        }
        return rows;
    }

    private static Map<SpellLook, Row> rows() {
        Map<SpellLook, Row> rows = new EnumMap<>(SpellLook.class);
        rows.put(SpellLook.UNMARKED, row(new Color(0xd8dce6), ""));
        // A head of an arrow, quick; the four ticks of a sight.
        rows.put(SpellLook.SNAP_SHOT, row(new Color(0x4fdcf5), "M6.5 5H11.5L18 12L11.5 19H6.5L13 12Z"));
        rows.put(SpellLook.LONG_SHOT, row(new Color(0xb9c8ff),
                "M10.4 3.5H13.6V9H10.4Z M10.4 15H13.6V20.5H10.4Z M3.5 10.4H9V13.6H3.5Z M15 10.4H20.5V13.6H15Z"));
        // Lightning from one to the next; a ring going out; a bolt down; a cloud.
        rows.put(SpellLook.ARC, row(new Color(0x9fd0ff),
                "O6 15.5 3.1 O18 15.5 3.1 M4.6 13.5C5.5 2.5 18.5 2.5 19.4 13.5L16.2 13.5C15 7.2 9 7.2 7.8 13.5Z"));
        rows.put(SpellLook.SHOCKWAVE, row(new Color(0x8496ff),
                "M12 4A8 8 0 0 1 12 20A8 8 0 0 1 12 4Z M12 7.4A4.6 4.6 0 0 0 12 16.6A4.6 4.6 0 0 0 12 7.4Z"));
        rows.put(SpellLook.THUNDERSTRIKE, row(new Color(0xf4ecb0), "M14.5 3L6.5 13.4H11L9 21L17.5 10.4H12.8Z"));
        rows.put(SpellLook.STORM_CLOUD, row(new Color(0x8fa3c4),
                "M7 18A4 4 0 0 1 6.6 10.2A5.4 5.4 0 0 1 16.6 8.8A4.7 4.7 0 0 1 17 18Z"));
        rows.put(SpellLook.DOOM, row(MarkerLooks.color(MarkerLook.DOOM),
                DOOM_SKULL));
        rows.put(SpellLook.BLIGHT, row(MarkerLooks.color(MarkerLook.BLIGHT),
                "M12 3.4C15.2 8 17.8 11 17.8 14.4A5.8 5.8 0 0 1 6.2 14.4C6.2 11 8.8 8 12 3.4Z"));
        rows.put(SpellLook.BACKLASH, row(MarkerLooks.color(MarkerLook.BACKLASH),
                "M10.6 19L4.8 12.8C1.6 8.4 7 3.6 10.8 7L9 11L12 13Z M13.4 19L14.2 12.4L11.4 10.4L13.2 7C17 3.6 22.4 8.4 19.2 12.8Z"));
        rows.put(SpellLook.EFFIGY, row(MarkerLooks.color(MarkerLook.EFFIGY),
                "O12 6.6 3.4 M4.4 10.6H19.6V14H15V20.4H12.8V16.6H11.2V20.4H9V14H4.4Z"));
        // Three claws; wings spread; a crystal of ice.
        rows.put(SpellLook.UNCHAINED, row(new Color(0xffb45c),
                "M8.4 4.5C9.6 10 8.4 15 4.4 19C5.2 14 5.4 9.4 8.4 4.5Z M14 3.5C15.4 10 14 16 9.4 20.5C10.6 15 10.8 9 14 3.5Z "
                        + "M19.4 4.5C20.6 10 19.4 15 15.4 19C16.2 14 16.4 9.4 19.4 4.5Z"));
        // The captives as the bar names them: a horned head, a dragon's ribbed wings, a yeti's footprint.
        rows.put(SpellLook.SOUL_HUNT, row(new Color(0xff7a4a), "M6.6 4L9.2 8.4C10.1 8 11 7.9 12 7.9C13 7.9 13.9 8 14.8 8.4"
                + "L17.4 4L17.6 10.3C18.5 11.4 19 12.7 19 14.2C19 17.6 15.8 19.8 12 19.8C8.2 19.8 5 17.6 5 14.2"
                + "C5 12.7 5.5 11.4 6.4 10.3Z"));
        rows.put(SpellLook.DRAGON_FLIGHT, row(new Color(0xffb45c), "M12 8.8L20.4 5L18.8 14.6L16.8 12.6L15.4 16.2"
                + "L13.6 13.6L12 16.6L10.4 13.6L8.6 16.2L7.2 12.6L5.2 14.6L3.6 5Z M11 6.8H13L13.6 18.6H10.4Z O12 6.2 1.7"));
        rows.put(SpellLook.WHITEOUT, row(new Color(0xd6f0ff), "M12 9.2C15.4 9.2 16.8 11.9 16.4 15C16.1 18 14.2 20 11.8 20"
                + "C9.4 20 7.7 18.1 7.7 15.2C7.7 12 9 9.2 12 9.2Z O7.4 8.6 1.4 O9.6 6.2 1.5 O12.6 5.4 1.6 O15.7 6.1 1.4"
                + " O17.6 8.6 1.3"));
        // An eagle's hooked head; shards of ice bursting out of a ring.
        rows.put(SpellLook.EAGLES, row(new Color(0xf6f0e2), "M5.4 20.4C5.4 13.6 7 7.4 12.5 5.3C15.5 4.1 18.2 4.8 19.6 6.8"
                + "L16.1 8C14.8 8.3 14.3 9.2 14.3 10.4C14.3 13.6 15.8 15.8 18.4 20.4Z M19.6 6.8C21 8.3 21.1 10.7 19.7 12.4"
                + "C19.6 10.7 18.1 9.4 16.1 9.5V8Z"));
        rows.put(SpellLook.ICE_SHOCKWAVE, row(new Color(0x96dcff), "M12 7.4A4.6 4.6 0 1 1 12 16.6A4.6 4.6 0 1 1 12 7.4Z"
                + " M12 9.4A2.6 2.6 0 1 0 12 14.6A2.6 2.6 0 1 0 12 9.4Z M18 13.5L21.2 12L18 10.5Z M13.7 17.9L16.6 20"
                + "L16.3 16.4Z M7.7 16.4L7.4 20L10.3 17.9Z M6 10.5L2.8 12L6 13.5Z M10.3 6.1L7.4 4L7.7 7.6Z M16.3 7.6"
                + "L16.6 4L13.7 6.1Z"));
        // A standing stone on the ground.
        rows.put(SpellLook.MENHIR, row(new Color(150, 146, 168),
                "M8.6 21L9.4 6.2L12 2.8L14.6 6.2L15.4 21Z"));
        // A plane seen from above, its wings across.
        rows.put(SpellLook.AIR_STRIKE, row(new Color(214, 206, 188),
                "M12 2.6L13.6 9.2L21 11.4V13L13.6 12.4L13 18L15.4 19.6V21L12 20.2L8.6 21V19.6L11 18L10.4 12.4L3 13V11.4L10.4 9.2Z"));
        // A lamp's round light coming down: the disc, the beam it falls along.
        rows.put(SpellLook.LIGHTFALL, row(new Color(255, 235, 170),
                "O12 15.6 4.8 M10.9 2.6H13.1V9.6H10.9Z"));
        // A ring on its thread.
        rows.put(SpellLook.TETHER, row(new Color(0xA05AE6), "O12 7.6 4.6 M10.9 11.6H13.1V21.2H10.9Z"));
        // A hole in the floor, a crack running out of it each way.
        rows.put(SpellLook.BREACH, row(new Color(0xA05AE6),
                "O12 12 5.2 M2.6 11.2L6.4 10.4L6.8 12.6L3 13.4Z M21.4 12.8L17.6 13.6L17.2 11.4L21 10.6Z"));
        // Missiles let go all at once, fanning out from one point.
        rows.put(SpellLook.RELEASE, row(new Color(0xdff6ff),
                "M12 2.8L14.2 8.6L12 14L9.8 8.6Z M4.2 6.2L9 9.6L10.6 15.2L5.6 12Z M19.8 6.2L18.4 12L13.4 15.2L15 9.6Z "
                        + "O12 18.4 2.4"));
        return rows;

    }

    /** A row whose mark is {@code path}, written on a pictogram's grid. */
    private static Row row(Color color, String path) {
        double half = Pictogram.UNIT / 2;
        return new Row(color, new AffineTransform(1 / half, 0, 0, 1 / half, -1, -1)
                .createTransformedShape(PictogramPath.parse(path)));
    }
}
