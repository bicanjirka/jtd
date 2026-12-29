package td.ui.paint;

import td.ui.render.EffectLook;
import td.ui.render.MarkerLook;
import td.ui.render.SpellLook;

import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.util.EnumMap;
import java.util.Map;

/**
 * The table of spell looks, checked complete when this class loads: the colour a spell is known by and its mark, one bold
 * silhouette that is told at the size of a pip. It is the one telling shape of what the player learns the spell by: its tile
 * on the spell bar ({@link SpellTileMarks}), or the pictogram of its node where it casts itself and has no tile. A mark is
 * drawn round the origin, a pip's radius being one.
 */
public final class SpellLooks {

    private record Row(Color color, Shape mark) {
    }

    /** The marks the terms of these spells are drawn with too. */
    static final String SOUL_HUNT = "M5 21V10A7 7.4 0 0 1 18.4 7L12.4 10.8L13.4 12.6L19 9.2V11.8L14.4 14.6L15.4 16.4L19 "
            + "14.2V21L15.6 17L12 21L8.4 17Z";
    static final String DRAGON_FLIGHT = "M12 11L20.6 5L19.4 15.4L16.8 13L15.2 16.6L12 14L8.8 16.6L7.2 13L4.6 15.4L3.4 5Z M10.8 "
            + "6.4H13.2L13.6 20.4H10.4Z O12 5.6 2";
    static final String WHITEOUT = "M12.2 10C15.8 10 17 12.8 16.6 16C16.2 19 14.4 21.4 12 21.4C9.6 21.4 7.8 19.2 7.6 16C7.4 "
            + "12.8 8.8 10 12.2 10Z O5.6 9.6 1.9 O8.8 5.6 2 O13.4 4.3 2.1 O17.8 6.8 2";
    static final String MORALE = "M7.4 3L12 10H9.2V19H5.6V10H2.8Z M16.6 21L12 14H14.8V5H18.4V14H21.2Z";
    static final String BREACH = "M21 12.3L22 15.9L19.4 17.8L17.1 16.2L17.8 14.2L17.5 12.9Z M18.7 18.4L17 20.1L12.2 "
            + "20.6L12.1 17.4L13.8 17.4L16.7 16.6Z M11.2 20.6L6.3 20.5L4.7 17.8L7 16.2L9.4 17.2L11.5 17.3Z M4.1 "
            + "17.2L2 14L3 12.1L6.5 12.7L6.3 14.6L6.6 15.8Z M3.3 11.3L3.4 8.7L7.8 7.4L9.2 9.8L7.9 10.8L6.7 12.3Z "
            + "M8.7 7.1L13.2 6.2L15.9 7.3L14.3 10.2L11.7 9.6L9.8 9.7Z M16.8 7.6L19.8 8.1L20.8 11.5L17.4 12.5L16.9 "
            + "11.4L14.9 10.4Z M8.8 12.8L12.6 11L14.6 14L10.8 16Z";
    static final String LONG_SHOT = "M6.6 10.5L10.6 7.9C14 5.8 18 5.7 20.5 6.7C20.3 9.4 18.5 12.9 15.1 15L11 17.6Z "
            + "M2 13.3L4.7 11.6L9.1 18.7L6.4 20.4Z";
    static final String EAGLES = "M5.4 20.4C5.4 13.6 7 7.4 12.5 5.3C15.5 4.1 18.2 4.8 19.6 6.8L16.1 8C14.8 8.3 14.3 "
            + "9.2 14.3 10.4C14.3 13.6 15.8 15.8 18.4 20.4Z M19.6 6.8C21 8.3 21.1 10.7 19.7 12.4C19.6 10.7 18.1 9.4 "
            + "16.1 9.5V8Z";
    static final String ICE_SHOCKWAVE = "M22.4 9.2L15.7 8.3L14.8 1.6L10.7 7L4.4 4.4L7 10.7L1.6 14.8L8.3 15.7L9.2 "
            + "22.4L13.3 17L19.6 19.6L17 13.3Z M12 9A3 3 0 0 1 12 15A3 3 0 0 1 12 9Z";
    static final String LIGHTFALL = "M12 0.8L14.6 8L20.6 10.8L14.6 13.4L12 18L9.4 13.4L3.4 10.8L9.4 8Z M8 "
            + "19H16C17.8 19 18.6 19.6 18.6 20.4C18.6 21.2 17.8 21.8 16 21.8H8C6.2 21.8 5.4 21.2 5.4 20.4C5.4 19.6 "
            + "6.2 19 8 19Z";
    static final String AMBER = "M4 21.4C2.6 17 4 9.4 8.6 6.2C12.6 3.4 15.4 6.6 17.8 9C21.4 12.4 22.4 18 20.4 21.4Z M7.4 14.6C7.4 "
            + "16 9.4 16.4 11 15.6C11.8 16.8 14 16.8 14.8 15.4C16.4 16 17.8 15 17.4 13.6C17 12.4 15.4 12.2 14.6 13C13.6 11.8 "
            + "11.8 12 11 13.2C9.4 12.4 7.4 13 7.4 14.6Z";
    static final String HONEY_WALL = "M2 3.4H22V10.4C22 12.4 19 12.4 19 10.6C19 9.8 17.6 9.8 17.6 10.8V14.6C17.6 17 14.2 17 14.2 "
            + "14.6V11.4C14.2 10.4 12.6 10.4 12.6 11.4V18.6C12.6 22 7.6 22 7.6 18.6V11.4C7.6 10.4 6.2 10.4 6.2 11.2V12.6C6.2 "
            + "15 2 15 2 12.6Z";
    static final String ARCHERS = "M8.6 2.4C18 4.4 22 13.4 18.6 21.6L16.4 20.8C18.6 14.2 16 8.2 8.4 4.8Z M8 3.4L9.2 2.8L18 20.8L16.8 "
            + "21.4Z M2.6 17.6L16.4 10.2L15.4 8.4L21.6 8.6L18.2 13.8L17.2 12L3.6 19.4Z";
    static final String POND_SPLASH = "M4.4 17.6C4.2 14.6 3.2 12.2 1.2 10.2C5 10 7.4 11.6 8.6 14.4C10.4 13.4 13.6 13.4 15.4 14.4C16.6 11.2 "
            + "18.8 9 22.8 8.6C20.6 11.2 19.8 14.2 19.6 17.6C17.6 19.2 6.4 19.2 4.4 17.6Z M3 19.4C6.6 21.2 17.4 21.2 "
            + "21 19.4V20.6C17.4 22.6 6.6 22.6 3 20.6Z M12.4 1.6C14.6 5 15.6 6.6 15.6 8.4C15.6 10.2 14.2 11.6 12.4 11.6C10.6 11.6 9.2 10.2 "
            + "9.2 8.4C9.2 6.6 10.2 5 12.4 1.6Z O5.2 6.2 1.3";
    private static final String DOOM_SKULL = "M12 4C16.8 4 19.4 7 19.4 10.8C19.4 13.4 18 15 16 15.8V19.6H8V15.8C6 15 4.6 13.4 "
            + "4.6 10.8C4.6 7 7.2 4 12 4Z M9 9.4A2 2 0 0 0 9 13.4A2 2 0 0 0 9 9.4Z M15 9.4A2 2 0 0 0 15 13.4A2 2 0 0 0 15 9.4Z";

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
        // A bullet through a broken ring; a bullet in flight.
        rows.put(SpellLook.SNAP_SHOT, row(new Color(0x4fdcf5),
                "M14.4 2.5A9.8 9.8 0 0 0 2.5 14.4L5.2 13.7A7 7 0 0 1 13.7 5.2Z M9.6 21.5A9.8 9.8 0 0 0 21.5 "
                        + "9.6L18.8 10.3A7 7 0 0 1 10.3 18.8Z M3.6 17.6L17.6 3.6L20.4 6.4L6.4 20.4Z"));
        rows.put(SpellLook.LONG_SHOT, row(new Color(0xb9c8ff), LONG_SHOT));
        // A sparking coil; a bolt between two waves; a bolt down; a cloud.
        rows.put(SpellLook.ARC, row(new Color(0x9fd0ff),
                "O12 7.2 3.9 M10 10.6H14V17.6H17.6V20.8H6.4V17.6H10Z M16.8 9L18.6 4.8L19.4 7.2L21.8 7.2L18.8 "
                        + "12L18.2 9.4Z M7.2 9L5.4 4.8L4.6 7.2L2.2 7.2L5.2 12L5.8 9.4Z"));
        rows.put(SpellLook.SHOCKWAVE, row(new Color(0x8496ff),
                "M13.8 3L7.8 13H11L10.2 21L16.2 10.6H12.8Z M19.7 5.6A10 10 0 0 1 19.7 18.4L17.5 16.6A7.2 7.2 "
                        + "0 0 0 17.5 7.4Z M4.3 5.6A10 10 0 0 0 4.3 18.4L6.5 16.6A7.2 7.2 0 0 1 6.5 7.4Z"));
        rows.put(SpellLook.THUNDERSTRIKE, row(new Color(0xf4ecb0), "M14.5 3L6.5 13.4H11L9 21L17.5 10.4H12.8Z"));
        rows.put(SpellLook.STORM_CLOUD, row(new Color(0x8fa3c4),
                "M7 18A4 4 0 0 1 6.6 10.2A5.4 5.4 0 0 1 16.6 8.8A4.7 4.7 0 0 1 17 18Z"));
        rows.put(SpellLook.DOOM, row(MarkerLooks.color(MarkerLook.DOOM),
                DOOM_SKULL));
        rows.put(SpellLook.BLIGHT, row(MarkerLooks.color(MarkerLook.BLIGHT),
                "M4.8 17.2C3.6 9.4 9 4.2 19.4 4.6C19.8 15 15 20.2 6.8 19.2L15 9Z"));
        rows.put(SpellLook.BACKLASH, row(MarkerLooks.color(MarkerLook.BACKLASH),
                "M19.5 7A9 9 0 0 0 6.7 4.7L5.5 3.1L3 12.3L10.2 9.6L8.5 7.1A6 6 0 0 1 17 8.6Z M4.5 17A9 9 0 0 "
                        + "0 17.3 19.3L18.5 20.9L21 11.7L13.8 14.4L15.5 16.9A6 6 0 0 1 7 15.4Z"));
        rows.put(SpellLook.EFFIGY, row(MarkerLooks.color(MarkerLook.EFFIGY),
                "O12 5.6 3.6 M3.4 10H20.6V13.6H15.2V14.6L17.6 20.4H13.8L12 16.2L10.2 20.4H6.4L8.8 "
                        + "14.6V13.6H3.4Z"));
        // The captives as the bar shows them: a daemon's clawed shade, a dragon's ribbed wings, a yeti's footprint.
        rows.put(SpellLook.SOUL_HUNT, row(new Color(0xff7a4a), SOUL_HUNT));
        rows.put(SpellLook.DRAGON_FLIGHT, row(new Color(0xffb45c), DRAGON_FLIGHT));
        rows.put(SpellLook.WHITEOUT, row(new Color(0xd6f0ff), WHITEOUT));
        // An eagle's hooked head; shards of ice bursting out round a hollow.
        rows.put(SpellLook.EAGLES, row(new Color(0xf6f0e2), EAGLES));
        rows.put(SpellLook.ICE_SHOCKWAVE, row(EffectLooks.color(EffectLook.RUBY), ICE_SHOCKWAVE));
        // A standing stone on the ground.
        rows.put(SpellLook.MENHIR, row(new Color(150, 146, 168),
                "M8.6 21L9.4 6.2L12 2.8L14.6 6.2L15.4 21Z"));
        // A plane seen from above, its wings across.
        rows.put(SpellLook.AIR_STRIKE, row(new Color(214, 206, 188),
                "M12 2.6L13.6 9.2L21 11.4V13L13.6 12.4L13 18L15.4 19.6V21L12 20.2L8.6 21V19.6L11 18L10.4 12.4L3 13V11.4L10.4 9.2Z"));
        // A sparkle coming down on a pool of light.
        rows.put(SpellLook.LIGHTFALL, row(new Color(255, 235, 170), LIGHTFALL));
        // An arrow up beside an arrow down.
        rows.put(SpellLook.MORALE, row(new Color(0xA05AE6), MORALE));
        // A pit in the floor, a slab of it falling in.
        rows.put(SpellLook.BREACH, row(RiftLights.breach(false), BREACH));
        rows.put(SpellLook.BREACH_IN_OPENED_GROUND, row(RiftLights.breach(true), BREACH));
        // A lump with a gnat in it; a wall running down in drips; a drawn bow; water leaping over its pond.
        rows.put(SpellLook.AMBER, row(EffectLooks.color(EffectLook.AMBER_BODY), AMBER));
        rows.put(SpellLook.HONEY_WALL, row(EffectLooks.color(EffectLook.HONEY_LIT), HONEY_WALL));
        rows.put(SpellLook.ARCHERS, row(new Color(0x9ccf6e), ARCHERS));
        rows.put(SpellLook.POND_SPLASH, row(new Color(0x5fd0de), POND_SPLASH));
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
