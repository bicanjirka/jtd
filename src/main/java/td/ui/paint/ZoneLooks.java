package td.ui.paint;

import td.ui.render.MarkerLook;
import td.ui.render.TowerLook;
import td.ui.render.ZoneLook;

import java.awt.Color;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** The table of zone looks: one row per {@link ZoneLook}, checked complete when this class loads. */
public final class ZoneLooks {

    private static final int ZONE_FILL_ALPHA = 80;
    /** An Obelisk's field is fainter than a zone: it lies under every fight it holds. */
    private static final int FIELD_FILL_ALPHA = 41;
    private static final int QUIET_FILL_ALPHA = 45;
    private static final Map<ZoneLook, Row> ROWS = checkedComplete(rows());

    private ZoneLooks() {
    }

    /** One look: its colour and how opaque its kept fill is. */
    public record Row(Color color, int fillAlpha) {
    }

    public static Row of(ZoneLook look) {
        return ROWS.get(look);
    }

    public static Color color(ZoneLook look) {
        return of(look).color();
    }

    private static Map<ZoneLook, Row> checkedComplete(Map<ZoneLook, Row> rows) {
        Set<ZoneLook> missing = EnumSet.allOf(ZoneLook.class);
        missing.removeAll(rows.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Zone looks without a row: " + missing);
        }
        return rows;
    }

    private static Map<ZoneLook, Row> rows() {
        Map<ZoneLook, Row> rows = new EnumMap<>(ZoneLook.class);
        rows.put(ZoneLook.BURNING, new Row(new Color(239, 132, 73), ZONE_FILL_ALPHA));
        rows.put(ZoneLook.TAR, new Row(new Color(98, 82, 116), ZONE_FILL_ALPHA));
        rows.put(ZoneLook.FROST, new Row(new Color(170, 225, 255), ZONE_FILL_ALPHA));
        rows.put(ZoneLook.FALLOUT, new Row(new Color(143, 170, 65), ZONE_FILL_ALPHA));
        rows.put(ZoneLook.FLARE, new Row(new Color(255, 240, 190), ZONE_FILL_ALPHA));
        // A heal's warm leaf green, apart from the mint of haste beside it.
        rows.put(ZoneLook.HEALING, new Row(new Color(150, 222, 96), ZONE_FILL_ALPHA));
        rows.put(ZoneLook.HASTE, new Row(new Color(130, 240, 180), ZONE_FILL_ALPHA));
        rows.put(ZoneLook.WARD, new Row(new Color(120, 190, 255), ZONE_FILL_ALPHA));
        // The enemies' strike at towers, in the colour of every disruption, and quiet: its glints carry the sign.
        rows.put(ZoneLook.BLINDING, new Row(Tones.toward(MarkerLooks.color(MarkerLook.DISRUPTION), new Color(0x8a7a88), 0.4f),
                QUIET_FILL_ALPHA));
        rows.put(ZoneLook.FIELD, new Row(TowerLooks.color(TowerLook.OBELISK), FIELD_FILL_ALPHA));
        // A Burden field reads heavier than the others.
        rows.put(ZoneLook.FIELD_BURDEN, new Row(new Color(0x7a6a52), 2 * FIELD_FILL_ALPHA));
        rows.put(ZoneLook.FIELD_GRAVITY, new Row(new Color(0x4d6fb8), FIELD_FILL_ALPHA));
        rows.put(ZoneLook.FIELD_UMBRA, new Row(new Color(0x5a4f8a), FIELD_FILL_ALPHA));
        return rows;
    }
}
