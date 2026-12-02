package td.ui.tower;

import td.ui.paint.KeptPatches;
import td.ui.paint.ZoneLooks;
import td.ui.render.ZoneLook;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * What lies on each look's patch, drawn once into its kept picture: one row per {@link ZoneLook}, checked complete when
 * this class loads. A look's colour is its {@link ZoneLooks} row; what stands on a patch is its {@link ZonePieces} row.
 */
final class ZoneDetails {

    private static final Map<ZoneLook, KeptPatches.Drawing> ROWS = checkedComplete(rows());

    private ZoneDetails() {
    }

    /** How a patch of {@code look} lies on the ground. */
    static KeptPatches.Drawing of(ZoneLook look) {
        return ROWS.get(look);
    }

    private static Map<ZoneLook, KeptPatches.Drawing> checkedComplete(Map<ZoneLook, KeptPatches.Drawing> rows) {
        Set<ZoneLook> missing = EnumSet.allOf(ZoneLook.class);
        missing.removeAll(rows.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Zone looks without a detail row: " + missing);
        }
        return rows;
    }

    private static Map<ZoneLook, KeptPatches.Drawing> rows() {
        Map<ZoneLook, KeptPatches.Drawing> rows = new EnumMap<>(ZoneLook.class);
        rows.put(ZoneLook.BURNING, GroundArt::burning);
        rows.put(ZoneLook.TAR, GroundArt::tar);
        rows.put(ZoneLook.FROST, GroundArt::frost);
        rows.put(ZoneLook.FALLOUT, ZonePainter::paintField);
        rows.put(ZoneLook.FLARE, ZonePainter::paintFlarePool);
        rows.put(ZoneLook.HEALING, ZonePainter::paintField);
        rows.put(ZoneLook.HASTE, ZonePainter::paintField);
        rows.put(ZoneLook.WARD, ZonePainter::paintField);
        rows.put(ZoneLook.BLINDING, ZonePainter::paintField);
        rows.put(ZoneLook.FIELD, ZonePainter::paintField);
        rows.put(ZoneLook.FIELD_BURDEN, ZonePainter::paintField);
        rows.put(ZoneLook.FIELD_GRAVITY, ZonePainter::paintGravityField);
        rows.put(ZoneLook.FIELD_UMBRA, ZonePainter::paintField);
        return rows;
    }
}
