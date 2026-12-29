package td.ui.paint;

import td.ui.render.EffectLook;
import td.ui.render.MarkerLook;
import td.ui.render.TowerLook;
import td.ui.render.ZoneLook;

import java.awt.Color;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * The table of effect looks: one colour per {@link EffectLook}, checked complete when this class loads, and the ramp of
 * tones a painted effect walks as it ages, from fresh to spent.
 */
public final class EffectLooks {

    /**
     * How many tones a ramp holds. A kept picture is keyed by its step, so an effect that changes colour as it ages walks
     * this many pictures rather than one a frame.
     */
    public static final int TONE_STEPS = 8;

    private static final Map<EffectLook, Color> COLORS = checkedComplete(colors());
    private static final Map<EffectLook, List<Color>> RAMPS = ramps();

    private EffectLooks() {
    }

    public static Color color(EffectLook look) {
        return COLORS.get(look);
    }

    /**
     * Step {@code step} of {@code look}'s ramp, opaque: 0 fresh, {@link #TONE_STEPS} less one spent. A look with no ramp of
     * its own keeps its colour at every step.
     */
    public static Color tone(EffectLook look, int step) {
        return RAMPS.get(look).get(Math.clamp(step, 0, TONE_STEPS - 1));
    }

    private static Map<EffectLook, List<Color>> ramps() {
        Map<EffectLook, List<Color>> ramps = new EnumMap<>(EffectLook.class);
        for (EffectLook look : EffectLook.values()) {
            ramps.put(look, ramp(new Color(color(look).getRGB() & 0xffffff)));
        }
        ramps.put(EffectLook.NAPALM, ramp(new Color(0xffc45a), new Color(0xf07a2a), new Color(0xc8401c)));
        ramps.put(EffectLook.FROST, ramp(new Color(0xd8f4ff), new Color(0x9fdcf2)));
        ramps.put(EffectLook.STONE, ramp(color(EffectLook.STONE), new Color(0x9a8a74)));
        ramps.put(EffectLook.HEXER_DETONATION,
                ramp(color(EffectLook.HEXER_DETONATION), color(EffectLook.HEXER_DETONATION_DARK)));
        ramps.put(EffectLook.OIL_STREAM, rungs(color(EffectLook.OIL_STREAM), new Color(0xee6c22), new Color(0xffa23a),
                new Color(0xffd24e), new Color(0x4ba3ff), new Color(0xfff2b4)));
        ramps.put(EffectLook.DRAGON_STREAM, rungs(color(EffectLook.DRAGON_STREAM), new Color(0xc43018), new Color(0xf27a28),
                new Color(0xffb52e), new Color(0x3f95ff), new Color(0xfff0c4)));
        ramps.put(EffectLook.SOUL_STREAM, rungs(color(EffectLook.SOUL_STREAM), new Color(0x7440e6), new Color(0xac70ff),
                new Color(0xe48cff), new Color(0x54c8ff), new Color(0xfaf0ff)));
        ramps.put(EffectLook.COLD_STREAM, rungs(color(EffectLook.COLD_STREAM), new Color(0x7cc4e6), new Color(0xc2ebf8),
                new Color(0xa4f0f4), new Color(0x2f7df2), Color.WHITE));
        ramps.put(EffectLook.FIRE, ramp(color(EffectLook.FIRE), new Color(0xffa23a)));
        ramps.put(EffectLook.SOUL_FIRE, ramp(color(EffectLook.SOUL_FIRE), new Color(0xa564ff)));
        ramps.put(EffectLook.HEAT, rungs(color(EffectLook.HEAT), new Color(0xff8418), new Color(0xffb42a),
                new Color(0xffe03c), new Color(0xfffcf2), new Color(0x46ecdc)));
        ramps.put(EffectLook.SOUL_HEAT, rungs(color(EffectLook.SOUL_HEAT), new Color(0x8f6cff), new Color(0xbe94ff),
                new Color(0xdccbff), Color.WHITE, new Color(0x46ecdc)));
        ramps.put(EffectLook.EMBER, ramp(color(EffectLook.EMBER), new Color(0xff8a2a), color(EffectLook.FIRE)));
        ramps.put(EffectLook.SOUL_EMBER, ramp(color(EffectLook.SOUL_EMBER), new Color(0x8ab0ff), color(EffectLook.SOUL_FIRE)));
        ramps.put(EffectLook.STEAM, ramp(color(EffectLook.STEAM), new Color(0xaab0ba)));
        ramps.put(EffectLook.TOWER_DUST, ramp(color(EffectLook.TOWER_DUST), new Color(0x7e7260)));
        return ramps;
    }

    /** {@code rungs} as they are, one a step, the last at every step past it. */
    private static List<Color> rungs(Color... rungs) {
        return IntStream.range(0, TONE_STEPS).mapToObj(step -> rungs[Math.min(step, rungs.length - 1)]).toList();
    }

    /** {@link #TONE_STEPS} tones through {@code stops}, spaced evenly, the first fresh and the last spent. */
    private static List<Color> ramp(Color... stops) {
        if (stops.length == 1) {
            return IntStream.range(0, TONE_STEPS).mapToObj(_ -> stops[0]).toList();
        }
        return IntStream.range(0, TONE_STEPS).mapToObj(step -> {
            float along = (float) step / (TONE_STEPS - 1) * (stops.length - 1);
            int from = Math.min((int) along, stops.length - 2);
            return Tones.toward(stops[from], stops[from + 1], along - from);
        }).toList();
    }

    private static Map<EffectLook, Color> checkedComplete(Map<EffectLook, Color> colors) {
        Set<EffectLook> missing = EnumSet.allOf(EffectLook.class);
        missing.removeAll(colors.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Effect looks without a row: " + missing);
        }
        return colors;
    }

    private static Map<EffectLook, Color> colors() {
        Map<EffectLook, Color> colors = new EnumMap<>(EffectLook.class);
        colors.put(EffectLook.REVEAL_RAY, new Color(255, 250, 225, 200));
        colors.put(EffectLook.SPOTLIGHT, new Color(0xe8f0ff));
        colors.put(EffectLook.WATCH_BEAM, new Color(0xffe6a0));
        colors.put(EffectLook.BLAST_FIRE_DEEP, new Color(0xc8401c));
        colors.put(EffectLook.BLAST_FIRE, new Color(0xf07a2a));
        colors.put(EffectLook.BLAST_FIRE_HOT, new Color(0xffb84a));
        colors.put(EffectLook.BLAST_FIRE_CORE, new Color(0xfff1c8));
        colors.put(EffectLook.BLAST_COOLED, new Color(0x6a2420));
        colors.put(EffectLook.NUKE_COOLED_CROWN, new Color(0xa0502a));
        colors.put(EffectLook.NUKE_UNDERSIDE, new Color(0x5a1418));
        colors.put(EffectLook.NUKE_DISC, new Color(0xffd890));
        colors.put(EffectLook.BLAST_SPENT, new Color(0x4a2420));
        colors.put(EffectLook.NUKE_MOUND_MID_COOLED, new Color(0x8a3020));
        colors.put(EffectLook.NUKE_MOUND_FRONT, new Color(0x1a1214));
        colors.put(EffectLook.NUKE_SCORCH, new Color(0x1c1a14));
        colors.put(EffectLook.NUKE_LIGHT, new Color(0xfff0c0));
        colors.put(EffectLook.NUKE_THROWN_SHADOW, new Color(0x0a0c14));
        colors.put(EffectLook.LIGHT, new Color(255, 205, 120));
        colors.put(EffectLook.LIGHT_HIGH, new Color(255, 238, 195));
        colors.put(EffectLook.UPGRADE_READY, new Color(0x6e, 0xe0, 0x8a));
        colors.put(EffectLook.HEXER_DETONATION, new Color(200, 130, 255));
        colors.put(EffectLook.HEXER_DETONATION_DARK, new Color(70, 20, 110));
        colors.put(EffectLook.ARC, new Color(170, 210, 255));
        colors.put(EffectLook.STONE, new Color(236, 214, 168));
        colors.put(EffectLook.CAST, new Color(200, 120, 255));
        colors.put(EffectLook.SUNDIAL, TowerLooks.color(TowerLook.OBELISK));
        // Dawn's pink, the day before's light, apart from the path's and the Ages field's warm tones.
        colors.put(EffectLook.YESTERDAY, new Color(0xd98cc8));
        colors.put(EffectLook.HEAVY, new Color(242, 210, 138));
        colors.put(EffectLook.NAPALM, new Color(255, 130, 30));
        colors.put(EffectLook.FROST, new Color(170, 225, 255));
        colors.put(EffectLook.FROST_DEEP, new Color(0x3a86c8));
        colors.put(EffectLook.FLARE, ZoneLooks.color(ZoneLook.FLARE));
        colors.put(EffectLook.LOB_SHADOW, new Color(0x6a, 0x70, 0x84, 125));
        colors.put(EffectLook.MISSILE, new Color(0x5c, 0xc4, 0xe2));
        colors.put(EffectLook.RUBY, new Color(0xd0, 0x40, 0x5a));
        colors.put(EffectLook.SHADE, new Color(0x9c, 0xa6, 0xb8));
        colors.put(EffectLook.PEARL, new Color(0xf6f0e2));
        colors.put(EffectLook.RUBY_DARK, new Color(0x7c1030));
        colors.put(EffectLook.RUBY_STONE, new Color(0xe03a58));
        colors.put(EffectLook.RUBY_LIT, new Color(0xffc4c0));
        colors.put(EffectLook.SHADE_DARK, new Color(0x141c22));
        colors.put(EffectLook.SHADE_STONE, new Color(0x4c7468));
        colors.put(EffectLook.SHADE_LIT, new Color(0xbcecd4));
        colors.put(EffectLook.PEARL_LIT, Color.WHITE);
        colors.put(EffectLook.PEARL_DARK, new Color(0xb8985c));
        colors.put(EffectLook.PEARL_GOLD, new Color(0xe8b84a));
        colors.put(EffectLook.SHADE_VEIL, new Color(0x35705f));
        colors.put(EffectLook.SHADE_RIM, new Color(0xa8e0c8));
        colors.put(EffectLook.SHELL_SHADE, new Color(0x0c0e16));
        colors.put(EffectLook.SHELL_SHINE, Color.WHITE);
        colors.put(EffectLook.SHELL_IRON, new Color(0x8a92a4));
        colors.put(EffectLook.HEAVY_IRON, new Color(0x6a6e7c));
        colors.put(EffectLook.SHELL_BAND, new Color(0xd08a4a));
        colors.put(EffectLook.HEAVY_BAND, new Color(0xf2c25a));
        colors.put(EffectLook.SHELL_EMBER, new Color(0xb0683e));
        colors.put(EffectLook.SHELL_EMBER_COLD, new Color(0x5c3a34));
        colors.put(EffectLook.NUKE_CASE, new Color(0x434e34));
        colors.put(EffectLook.NUKE_CASE_DARK, new Color(0x1a2013));
        colors.put(EffectLook.NUKE_CASE_LIT, new Color(0x94a563));
        colors.put(EffectLook.NUKE_BAND, new Color(0xc8f04a));
        colors.put(EffectLook.NUKE_PLUME, new Color(0x505b36));
        colors.put(EffectLook.NUKE_PLUME_DARK, new Color(0x2c3320));
        colors.put(EffectLook.NUKE_GLOW, new Color(0xa8d838));
        colors.put(EffectLook.NAPALM_CASE, new Color(0xb8381c));
        colors.put(EffectLook.TAR_HOOP, new Color(0xa59eb6));
        colors.put(EffectLook.TAR_CASK, new Color(0x5c5572));
        colors.put(EffectLook.FLARE_CASE, new Color(0xf0b840));
        colors.put(EffectLook.FLARE_GOLD, new Color(0xffd860));
        colors.put(EffectLook.FLARE_GOLD_DEEP, new Color(0xf0a030));
        colors.put(EffectLook.MUZZLE_SMOKE, new Color(0x8f857c));
        colors.put(EffectLook.MUZZLE_SMOKE_DARK, new Color(0x63594f));
        colors.put(EffectLook.BLAST_REACH, new Color(0x7a3018));
        colors.put(EffectLook.BLAST_SCORCH, new Color(0x3c1512));
        colors.put(EffectLook.SHRAPNEL_IRON, new Color(0xc4ccdc));
        colors.put(EffectLook.SHRAPNEL_IRON_DARK, new Color(0x5c6478));
        colors.put(EffectLook.CONCUSSION_CREST, new Color(0xf4e8cc));
        colors.put(EffectLook.CONCUSSION_DUST, new Color(0xc0a67c));
        colors.put(EffectLook.CONCUSSION_BACK, new Color(0x7c6448));
        colors.put(EffectLook.CONCUSSION_GROUND, new Color(0x4c4030));
        colors.put(EffectLook.CONCUSSION_PIT, new Color(0x2a241c));
        colors.put(EffectLook.CONCUSSION_CRACK, new Color(0x100d0a));
        colors.put(EffectLook.TAR_POOL, new Color(0x2a2236));
        colors.put(EffectLook.TAR_RING, new Color(0xc8b8e0));
        colors.put(EffectLook.TAR_FIELD, new Color(0x3d3254));
        colors.put(EffectLook.TAR_THICK, new Color(0x5a4a7a));
        colors.put(EffectLook.TAR_LIT, new Color(0x8674ae));
        colors.put(EffectLook.TAR_DEEP, new Color(0x181220));
        colors.put(EffectLook.TAR_GLOSS, new Color(0xa898c0));
        colors.put(EffectLook.CRYO_FIELD, new Color(0x3f7c9c));
        colors.put(EffectLook.CRYO_EDGE, new Color(0x5aa2c4));
        colors.put(EffectLook.CRYO_SHEET, new Color(0xa2d8ee));
        colors.put(EffectLook.CRYO_ICE, new Color(0x78bede));
        colors.put(EffectLook.CRYO_BRIGHT, new Color(0xd8f4ff));
        colors.put(EffectLook.CRYO_SHADE, new Color(0x2c5c80));
        colors.put(EffectLook.STORM_BLAST, new Color(0x8496ff));
        colors.put(EffectLook.STORM_LIT, new Color(0xeef2ff));
        colors.put(EffectLook.STORM_FIELD, new Color(0x262e6c));
        colors.put(EffectLook.STORM_CORE, new Color(0x3c4ea8));
        colors.put(EffectLook.HEX_SMOKE, new Color(0xa04ee0));
        colors.put(EffectLook.HEX_LIT, new Color(0xecb8ff));
        colors.put(EffectLook.HEX_SHADE, new Color(0x5a2290));
        colors.put(EffectLook.HEX_FIELD, new Color(0x38184e));
        colors.put(EffectLook.HEX_CORE, new Color(0x5c2884));
        colors.put(EffectLook.SHOCK_DARK, new Color(0x101418));
        colors.put(EffectLook.SHOCK_RIM, new Color(0xc8d4ff));
        colors.put(EffectLook.SHOCK_BONE, new Color(0xf0f0e8));
        colors.put(EffectLook.EXECUTION_GLOW, new Color(0xa81e2c));
        colors.put(EffectLook.EXECUTION_EDGE, new Color(0xfff0e8));
        colors.put(EffectLook.FALLOUT_TAPE, new Color(0x9fae42));
        colors.put(EffectLook.LEAF_LIT, new Color(0xa8e8a4));
        colors.put(EffectLook.LEAF, MarkerLooks.color(MarkerLook.HEAL));
        colors.put(EffectLook.LEAF_SHADE, new Color(0x2c6e44));
        colors.put(EffectLook.COLUMN_TOP, Tones.toward(MarkerLooks.color(MarkerLook.SPELLPROOF), Color.WHITE, 0.15f));
        colors.put(EffectLook.COLUMN, new Color(0x7c8a84));
        colors.put(EffectLook.COLUMN_SHADE, new Color(0x47544f));
        colors.put(EffectLook.RAIN_LIT, new Color(0xc4e2ff));
        colors.put(EffectLook.RAIN_DROP, new Color(0x7cb2ee));
        colors.put(EffectLook.HASTE_WIND, Tones.toward(MarkerLooks.color(MarkerLook.HASTENED), Color.WHITE, 0.45f));
        colors.put(EffectLook.HASTE_WIND_SHADE, new Color(0x3a9c9c));
        colors.put(EffectLook.WARD_SHELL_LIT, Tones.toward(MarkerLooks.color(MarkerLook.SHIELD), Color.WHITE, 0.75f));
        colors.put(EffectLook.WARD_SHELL, MarkerLooks.color(MarkerLook.SHIELD));
        colors.put(EffectLook.WARD_SHELL_SHADE, new Color(0x8e8c3c));
        colors.put(EffectLook.WARD_PLATE, new Color(0x7a7a88));
        colors.put(EffectLook.WARD_PLATE_SHADE, new Color(0x43434f));
        colors.put(EffectLook.PARCEL_LIT, new Color(0xf0d29a));
        colors.put(EffectLook.PARCEL_BOX, new Color(0xc99a5c));
        colors.put(EffectLook.PARCEL_SHADE, new Color(0x8a6234));
        colors.put(EffectLook.PARCEL_RIBBON, MarkerLooks.color(MarkerLook.SPRINTING));
        colors.put(EffectLook.PARCEL_RIBBON_LIT, Tones.toward(MarkerLooks.color(MarkerLook.SPRINTING), Color.WHITE, 0.5f));
        colors.put(EffectLook.HEX_BOLT, MarkerLooks.color(MarkerLook.DISRUPTION));
        colors.put(EffectLook.CRIT_LIT, new Color(0xfff6dc));
        colors.put(EffectLook.CRIT, new Color(0xffc648));
        colors.put(EffectLook.MIRROR_LIT, Tones.toward(MarkerLooks.color(MarkerLook.DISRUPTION), Color.WHITE, 0.85f));
        colors.put(EffectLook.MIRROR, new Color(0xd48cc4));
        colors.put(EffectLook.MIRROR_SHADE, new Color(0x75426e));
        colors.put(EffectLook.STING_LIT, new Color(0xf2a8e0));
        colors.put(EffectLook.STING, new Color(0x9c4a8c));
        colors.put(EffectLook.STING_SHADE, new Color(0x4c2850));
        colors.put(EffectLook.OIL_STREAM, new Color(0xc8401c));
        colors.put(EffectLook.DRAGON_STREAM, new Color(0x7a1216));
        colors.put(EffectLook.SOUL_STREAM, new Color(0x4a26a8));
        colors.put(EffectLook.COLD_STREAM, new Color(0x3a82b4));
        colors.put(EffectLook.OIL_MEETS_DRAGON, new Color(0xdc4a1e));
        colors.put(EffectLook.OIL_MEETS_SOUL, new Color(0xe0408c));
        colors.put(EffectLook.OIL_MEETS_COLD, new Color(0xf2d6c4));
        colors.put(EffectLook.DRAGON_MEETS_SOUL, new Color(0xb0207a));
        colors.put(EffectLook.DRAGON_MEETS_COLD, new Color(0xe8bcb8));
        colors.put(EffectLook.SOUL_MEETS_COLD, new Color(0x7c94f4));
        colors.put(EffectLook.FIRE, new Color(0xe0521e));
        colors.put(EffectLook.DRAGON_FIRE, new Color(0xc43018));
        colors.put(EffectLook.SOUL_FIRE, new Color(0x6a36d8));
        colors.put(EffectLook.COLD_BREATH, new Color(0x5aa8d8));
        colors.put(EffectLook.COLD_BREATH_CORE, new Color(0xd8f4ff));
        colors.put(EffectLook.FIRE_CORE, new Color(0xffe27a));
        colors.put(EffectLook.SOUL_FIRE_CORE, new Color(0xc8d6ff));
        colors.put(EffectLook.HEAT, new Color(0xf23c22));
        colors.put(EffectLook.SOUL_HEAT, new Color(0x6660dc));
        colors.put(EffectLook.CHAR, new Color(0x1c1210));
        colors.put(EffectLook.EMBER, new Color(0xfff0a0));
        colors.put(EffectLook.SOUL_EMBER, new Color(0xeef4ff));
        colors.put(EffectLook.SHADOW_STRIKE, new Color(0xd8ccff));
        colors.put(EffectLook.KNELL, new Color(0xc9b8ff));
        colors.put(EffectLook.MISS, new Color(0xf2eee4));
        colors.put(EffectLook.MISS_EDGE, new Color(0x1c1a18));
        colors.put(EffectLook.REFUND_COIN, new Color(0xf2c660));
        colors.put(EffectLook.CASING_BRASS, new Color(0xd8b05a));
        colors.put(EffectLook.STEAM, new Color(0xeef2f6));
        colors.put(EffectLook.TOWER_DUST, new Color(0xb0a288));
        colors.put(EffectLook.AMBER_GLOSS, new Color(0xfff0b8));
        colors.put(EffectLook.AMBER_LIT, new Color(0xffc14a));
        colors.put(EffectLook.AMBER_BODY, new Color(0xe58a1c));
        colors.put(EffectLook.AMBER_SHADE, new Color(0x9a4a0e));
        colors.put(EffectLook.AMBER_DARK, new Color(0x3c1a08));
        colors.put(EffectLook.HONEY_GLOSS, new Color(0xfff3c4));
        colors.put(EffectLook.HONEY_LIT, new Color(0xffd052));
        colors.put(EffectLook.HONEY_BODY, new Color(0xeea21e));
        colors.put(EffectLook.HONEY_DEEP, new Color(0xb8660e));
        colors.put(EffectLook.HONEY_DARK, new Color(0x5a2a08));
        colors.put(EffectLook.POND_CREST, new Color(0xeefaf4));
        colors.put(EffectLook.POND_LIT, new Color(0x9fdcd4));
        colors.put(EffectLook.POND_WATER, new Color(0x4a9fa3));
        colors.put(EffectLook.POND_DEEP, new Color(0x235c66));
        colors.put(EffectLook.POND_WET, new Color(0x12262a));
        colors.put(EffectLook.POND_BED, new Color(0x2a2118));
        colors.put(EffectLook.POND_BED_DARK, new Color(0x17120d));
        colors.put(EffectLook.WET_DROP, new Color(0x2fa4ff));
        colors.put(EffectLook.BOWMAN_HOOD, new Color(0x5f8a4a));
        colors.put(EffectLook.BOWMAN_HOOD_SHADE, new Color(0x3c5c34));
        colors.put(EffectLook.BOWMAN_JERKIN, new Color(0x8a5a34));
        colors.put(EffectLook.BOWMAN_JERKIN_SHADE, new Color(0x5c3a24));
        colors.put(EffectLook.BOWMAN_FACE, new Color(0xf0c79a));
        colors.put(EffectLook.BOWMAN_EYE, new Color(0x2a1810));
        colors.put(EffectLook.LOFT_WOOD_LIT, new Color(0xb98a54));
        colors.put(EffectLook.LOFT_WOOD, new Color(0x8a6038));
        colors.put(EffectLook.LOFT_WOOD_SHADE, new Color(0x543822));
        colors.put(EffectLook.LOFT_STRAW, new Color(0xe0bc5c));
        colors.put(EffectLook.LOFT_STRAW_SHADE, new Color(0xa88238));
        colors.put(EffectLook.BOW_WOOD, new Color(0xc9823a));
        colors.put(EffectLook.BOW_STRING, new Color(0xf6f0e0));
        colors.put(EffectLook.PENNANT, new Color(0xf2d04a));
        colors.put(EffectLook.PENNANT_SHADE, new Color(0xb88a24));
        colors.put(EffectLook.ARROW_SHAFT, new Color(0xf0dcb0));
        colors.put(EffectLook.ARROW_HEAD, new Color(0xd4dce4));
        colors.put(EffectLook.ARROW_FEATHER, new Color(0x93b974));
        return colors;
    }
}
