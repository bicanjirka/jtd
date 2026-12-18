package td.ui.tower;

import td.ui.paint.FieldRule;
import td.ui.paint.KeptPatches;
import td.ui.paint.ZoneLooks;
import td.ui.render.ZoneLook;

import java.awt.Color;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * What lies on each look's patch, drawn once into its kept picture: one row per {@link ZoneLook}, checked complete when
 * this class loads. A look's colour is its {@link ZoneLooks} row; what stands on a patch is its {@link ZonePieces} row.
 */
final class ZoneDetails {

    /** A flare's field is a pool of its light. */
    private static final double FLARE_POOL_STRENGTH = 0.3;
    private static final double FLARE_POOL_REACH = 0.9;
    /** A Stillness field darkens toward its stone. */
    private static final Color STILLNESS_WELL = new Color(0x1c2c5c);
    private static final double STILLNESS_WELL_STRENGTH = 0.84;
    private static final double STILLNESS_WELL_REACH = 0.8;

    private static final Map<ZoneLook, KeptPatches.Layer> ROWS = checkedComplete(rows());

    private ZoneDetails() {
    }

    /** How a patch of {@code look} lies on the ground. */
    static KeptPatches.Layer of(ZoneLook look) {
        return ROWS.get(look);
    }

    private static Map<ZoneLook, KeptPatches.Layer> checkedComplete(Map<ZoneLook, KeptPatches.Layer> rows) {
        Set<ZoneLook> missing = EnumSet.allOf(ZoneLook.class);
        missing.removeAll(rows.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Zone looks without a detail row: " + missing);
        }
        return rows;
    }

    private static Map<ZoneLook, KeptPatches.Layer> rows() {
        Map<ZoneLook, KeptPatches.Layer> rows = new EnumMap<>(ZoneLook.class);
        rows.put(ZoneLook.BURNING, KeptPatches.Layer.of(GroundArt.BURNING));
        rows.put(ZoneLook.TAR, KeptPatches.Layer.of(GroundArt.TAR, GroundArt::tar));
        rows.put(ZoneLook.FROST, KeptPatches.Layer.of(GroundArt.FROST));
        rows.put(ZoneLook.FALLOUT, KeptPatches.Layer.of(plain(ZoneLook.FALLOUT)));
        rows.put(ZoneLook.FLARE, KeptPatches.Layer.of(
                plain(ZoneLook.FLARE).withPool(ZoneLooks.color(ZoneLook.FLARE), FLARE_POOL_STRENGTH, FLARE_POOL_REACH)));
        rows.put(ZoneLook.HEALING, KeptPatches.Layer.of(plain(ZoneLook.HEALING)));
        rows.put(ZoneLook.HARDENING, KeptPatches.Layer.of(plain(ZoneLook.HARDENING)));
        rows.put(ZoneLook.RAIN, KeptPatches.Layer.of(plain(ZoneLook.RAIN)));
        rows.put(ZoneLook.HASTE, KeptPatches.Layer.of(plain(ZoneLook.HASTE)));
        rows.put(ZoneLook.WARD, KeptPatches.Layer.of(plain(ZoneLook.WARD)));
        rows.put(ZoneLook.PARCEL, KeptPatches.Layer.of(plain(ZoneLook.PARCEL)));
        rows.put(ZoneLook.BLINDING, KeptPatches.Layer.of(plain(ZoneLook.BLINDING)));
        rows.put(ZoneLook.JAMMING, KeptPatches.Layer.of(plain(ZoneLook.JAMMING)));
        rows.put(ZoneLook.FIELD, KeptPatches.Layer.of(plain(ZoneLook.FIELD)));
        rows.put(ZoneLook.FIELD_AGES, KeptPatches.Layer.of(plain(ZoneLook.FIELD_AGES)));
        rows.put(ZoneLook.FIELD_STILLNESS, KeptPatches.Layer.of(
                plain(ZoneLook.FIELD_STILLNESS).withPool(STILLNESS_WELL, STILLNESS_WELL_STRENGTH, STILLNESS_WELL_REACH)));
        rows.put(ZoneLook.FIELD_SHADOW, KeptPatches.Layer.of(plain(ZoneLook.FIELD_SHADOW)));
        return rows;
    }

    /** A plain field in its look's colour. */
    private static FieldRule plain(ZoneLook look) {
        ZoneLooks.Row row = ZoneLooks.of(look);
        return FieldRule.of(row.color(), row.fillAlpha());
    }
}
