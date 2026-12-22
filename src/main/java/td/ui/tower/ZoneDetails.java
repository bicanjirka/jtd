package td.ui.tower;

import td.ui.paint.FieldRule;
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

    /**
     * The rim of the plain stone's field, stronger than its kin's: its colour is nearly grey, so on a dark floor only its
     * light tells it. The rim and not the fill, which would lighten the ground the stone itself stands out from.
     */
    private static final int GREY_RIM_ALPHA = 150;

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
        rows.put(ZoneLook.FLARE, KeptPatches.Layer.of(GroundArt.FLARE));
        rows.put(ZoneLook.HEALING, KeptPatches.Layer.of(LeftGroundArt.HEALING));
        rows.put(ZoneLook.HARDENING, KeptPatches.Layer.of(LeftGroundArt.HARDENING));
        rows.put(ZoneLook.RAIN, KeptPatches.Layer.of(LeftGroundArt.RAIN));
        rows.put(ZoneLook.HASTE, KeptPatches.Layer.of(LeftGroundArt.HASTE));
        rows.put(ZoneLook.WARD, KeptPatches.Layer.of(LeftGroundArt.WARD));
        rows.put(ZoneLook.PARCEL, KeptPatches.Layer.of(LeftGroundArt.PARCEL));
        rows.put(ZoneLook.BLINDING, KeptPatches.Layer.of(LeftGroundArt.BLINDING));
        rows.put(ZoneLook.JAMMING, KeptPatches.Layer.of(LeftGroundArt.JAMMING));
        rows.put(ZoneLook.FIELD, KeptPatches.Layer.of(plain(ZoneLook.FIELD)
                .withRim(ZoneLooks.color(ZoneLook.FIELD), GREY_RIM_ALPHA)));
        rows.put(ZoneLook.FIELD_AGES, KeptPatches.Layer.of(plain(ZoneLook.FIELD_AGES)));
        rows.put(ZoneLook.FIELD_STILLNESS, KeptPatches.Layer.of(plain(ZoneLook.FIELD_STILLNESS)));
        rows.put(ZoneLook.FIELD_SHADOW, KeptPatches.Layer.of(plain(ZoneLook.FIELD_SHADOW)));
        return rows;
    }

    /** A plain field in its look's colour. */
    private static FieldRule plain(ZoneLook look) {
        ZoneLooks.Row row = ZoneLooks.of(look);
        return FieldRule.of(row.color(), row.fillAlpha());
    }
}
