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
        // A heal's own green, its ground too.
        rows.put(ZoneLook.HEALING, new Row(MarkerLooks.color(MarkerLook.HEAL), ZONE_FILL_ALPHA));
        // A heal's green gone to stone: it hardens as it heals.
        rows.put(ZoneLook.HARDENING, new Row(Tones.toward(MarkerLooks.color(MarkerLook.HEAL), new Color(0x8c8a84), 0.5f),
                ZONE_FILL_ALPHA));
        rows.put(ZoneLook.RAIN, new Row(new Color(110, 160, 225), ZONE_FILL_ALPHA));
        // Haste ground and a ward mine in the colour of the status they give.
        rows.put(ZoneLook.HASTE, new Row(MarkerLooks.color(MarkerLook.HASTENED), ZONE_FILL_ALPHA));
        rows.put(ZoneLook.WARD, new Row(MarkerLooks.color(MarkerLook.SHIELD), ZONE_FILL_ALPHA));
        rows.put(ZoneLook.PARCEL, new Row(new Color(230, 205, 130), ZONE_FILL_ALPHA));
        // The enemies' strike at towers, in the colour of every disruption, and quiet: its glints carry the sign.
        rows.put(ZoneLook.BLINDING, new Row(Tones.toward(MarkerLooks.color(MarkerLook.DISRUPTION), new Color(0x8a7a88), 0.4f),
                QUIET_FILL_ALPHA));
        // The blinding field's kin, cooler, so the two read apart where they meet.
        rows.put(ZoneLook.JAMMING, new Row(Tones.toward(MarkerLooks.color(MarkerLook.DISRUPTION), new Color(0x5a7d9c), 0.65f),
                QUIET_FILL_ALPHA));
        rows.put(ZoneLook.FIELD, new Row(TowerLooks.color(TowerLook.OBELISK), FIELD_FILL_ALPHA));
        // An Ages field reads heavier than the others.
        rows.put(ZoneLook.FIELD_AGES, new Row(new Color(0x7a6a52), 2 * FIELD_FILL_ALPHA));
        rows.put(ZoneLook.FIELD_STILLNESS, new Row(new Color(0x4d6fb8), FIELD_FILL_ALPHA));
        rows.put(ZoneLook.FIELD_SHADOW, new Row(new Color(0x5a4f8a), FIELD_FILL_ALPHA));
        return rows;
    }
}
