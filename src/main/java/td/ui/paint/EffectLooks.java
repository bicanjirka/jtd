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
        ramps.put(EffectLook.SMOKE, ramp(color(EffectLook.SMOKE), new Color(0x8a8c94), new Color(0x5a5a62)));
        ramps.put(EffectLook.FROST, ramp(new Color(0xd8f4ff), new Color(0x9fdcf2)));
        ramps.put(EffectLook.STONE, ramp(color(EffectLook.STONE), new Color(0x9a8a74)));
        ramps.put(EffectLook.TAR, ramp(color(EffectLook.TAR), new Color(0x2a2230)));
        ramps.put(EffectLook.NUKE_TRAIL, ramp(new Color(0xc8f04a), color(EffectLook.NUKE_TRAIL), new Color(0x6a7060)));
        ramps.put(EffectLook.HEALING_LIGHT, ramp(color(EffectLook.HEALING_LIGHT), ZoneLooks.color(ZoneLook.HEALING)));
        ramps.put(EffectLook.BURST_DETONATION,
                ramp(color(EffectLook.BURST_DETONATION), color(EffectLook.BURST_DETONATION_DARK)));
        ramps.put(EffectLook.STORMCALLER_DETONATION,
                ramp(color(EffectLook.STORMCALLER_DETONATION), color(EffectLook.STORMCALLER_DETONATION_DARK)));
        ramps.put(EffectLook.HEXER_DETONATION,
                ramp(color(EffectLook.HEXER_DETONATION), color(EffectLook.HEXER_DETONATION_DARK)));
        ramps.put(EffectLook.BLAST_FIRE, ramp(color(EffectLook.BLAST_FIRE), new Color(0xf07a2a), new Color(0x5a5a62)));
        ramps.put(EffectLook.CONCUSSION_DUST, ramp(color(EffectLook.CONCUSSION_DUST), new Color(0x7b6e5d)));
        ramps.put(EffectLook.NAPALM_SMOKE, ramp(color(EffectLook.NAPALM_SMOKE), new Color(0x1e1a1a)));
        ramps.put(EffectLook.FIRE, ramp(color(EffectLook.FIRE), new Color(0xffa23a)));
        ramps.put(EffectLook.DRAGON_FIRE, ramp(color(EffectLook.DRAGON_FIRE), new Color(0xff7a28)));
        ramps.put(EffectLook.SOUL_FIRE, ramp(color(EffectLook.SOUL_FIRE), new Color(0x8ab0ff)));
        ramps.put(EffectLook.FIRE_CORE, ramp(color(EffectLook.FIRE_CORE), new Color(0xfff6d8), new Color(0xfffcf4),
                new Color(0x62b2f5)));
        ramps.put(EffectLook.SOUL_FIRE_CORE, ramp(color(EffectLook.SOUL_FIRE_CORE), new Color(0xfff6d8),
                new Color(0xfffcf4), new Color(0x5fd8f5)));
        ramps.put(EffectLook.HEAT, ramp(color(EffectLook.HEAT), new Color(0xffd040), Color.WHITE, new Color(0x9cd0ff)));
        ramps.put(EffectLook.SOUL_HEAT, ramp(color(EffectLook.SOUL_HEAT), new Color(0xe0d0ff), Color.WHITE,
                new Color(0xa8f0ff)));
        ramps.put(EffectLook.EMBER, ramp(color(EffectLook.EMBER), new Color(0xff8a2a), color(EffectLook.FIRE)));
        ramps.put(EffectLook.SOUL_EMBER, ramp(color(EffectLook.SOUL_EMBER), new Color(0x8ab0ff), color(EffectLook.SOUL_FIRE)));
        ramps.put(EffectLook.STEAM, ramp(color(EffectLook.STEAM), new Color(0xaab0ba)));
        ramps.put(EffectLook.TOWER_DUST, ramp(color(EffectLook.TOWER_DUST), new Color(0x7e7260)));
        ramps.put(EffectLook.FIRE_SMOKE, ramp(color(EffectLook.FIRE_SMOKE), new Color(0x58545a)));
        ramps.put(EffectLook.SOUL_SMOKE, ramp(color(EffectLook.SOUL_SMOKE), new Color(0x4a4a68)));
        return ramps;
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
        colors.put(EffectLook.SPOTLIGHT_EMBER, new Color(0xff8a5a));
        colors.put(EffectLook.SPOTLIGHT_GOLD, new Color(0xffd040));
        colors.put(EffectLook.NUKE_FIRE_DEEP, new Color(0xc8401c));
        colors.put(EffectLook.NUKE_FIRE, new Color(0xf07a2a));
        colors.put(EffectLook.NUKE_FIRE_HOT, new Color(0xffb84a));
        colors.put(EffectLook.NUKE_FIRE_CORE, new Color(0xfff1c8));
        colors.put(EffectLook.NUKE_COOLED_FOOT, new Color(0x6a2420));
        colors.put(EffectLook.NUKE_COOLED_CROWN, new Color(0xa0502a));
        colors.put(EffectLook.NUKE_UNDERSIDE, new Color(0x5a1418));
        colors.put(EffectLook.NUKE_DISC, new Color(0xffd890));
        colors.put(EffectLook.NUKE_MOUND_COOLED, new Color(0x4a2420));
        colors.put(EffectLook.NUKE_MOUND_MID_COOLED, new Color(0x8a3020));
        colors.put(EffectLook.NUKE_MOUND_FRONT, new Color(0x1a1214));
        colors.put(EffectLook.NUKE_DEBRIS, new Color(0x3a2a24));
        colors.put(EffectLook.NUKE_SCORCH, new Color(0x1c1a14));
        colors.put(EffectLook.NUKE_LIGHT, new Color(0xfff0c0));
        colors.put(EffectLook.NUKE_THROWN_SHADOW, new Color(0x0a0c14));
        colors.put(EffectLook.LIGHT, new Color(255, 205, 120));
        colors.put(EffectLook.LIGHT_HIGH, new Color(255, 238, 195));
        colors.put(EffectLook.UPGRADE_READY, new Color(0x6e, 0xe0, 0x8a));
        colors.put(EffectLook.BURST_FLASH, ColorAlpha.withAlpha(new Color(255, 245, 210), 170));
        colors.put(EffectLook.BURST_DETONATION, new Color(255, 200, 90));
        colors.put(EffectLook.BURST_DETONATION_DARK, new Color(120, 30, 20));
        colors.put(EffectLook.STORMCALLER_FLASH, ColorAlpha.withAlpha(new Color(210, 230, 255), 170));
        colors.put(EffectLook.STORMCALLER_DETONATION, new Color(130, 190, 255));
        colors.put(EffectLook.STORMCALLER_DETONATION_DARK, new Color(20, 40, 120));
        colors.put(EffectLook.HEXER_FLASH, ColorAlpha.withAlpha(new Color(240, 215, 255), 170));
        colors.put(EffectLook.HEXER_DETONATION, new Color(200, 130, 255));
        colors.put(EffectLook.HEXER_DETONATION_DARK, new Color(70, 20, 110));
        colors.put(EffectLook.ARC, new Color(170, 210, 255));
        colors.put(EffectLook.STONE, new Color(236, 214, 168));
        colors.put(EffectLook.CAST, new Color(200, 120, 255));
        colors.put(EffectLook.SUNDIAL, TowerLooks.color(TowerLook.OBELISK));
        colors.put(EffectLook.SUNDIAL_UMBRA, new Color(0x6a58b0));
        colors.put(EffectLook.BLAST_RING, new Color(0xffeacd));
        colors.put(EffectLook.CANNONBALL, new Color(139, 90, 43));
        colors.put(EffectLook.HEAVY, new Color(242, 210, 138));
        colors.put(EffectLook.NAPALM, new Color(255, 130, 30));
        colors.put(EffectLook.TAR, new Color(75, 60, 90));
        colors.put(EffectLook.FROST, new Color(170, 225, 255));
        colors.put(EffectLook.NUKE, new Color(245, 245, 235));
        colors.put(EffectLook.FLARE, ZoneLooks.color(ZoneLook.FLARE));
        colors.put(EffectLook.SHELL_SHADOW, new Color(0x6a, 0x70, 0x84, 150));
        colors.put(EffectLook.MISSILE, new Color(0x5c, 0xc4, 0xe2));
        colors.put(EffectLook.RUBY, new Color(0xd0, 0x40, 0x5a));
        colors.put(EffectLook.SHADE, new Color(0x9c, 0xa6, 0xb8));
        colors.put(EffectLook.SMOKE, new Color(190, 200, 210));
        colors.put(EffectLook.BLAST_FIRE, new Color(0xffb84a));
        colors.put(EffectLook.BLAST_CLOD, new Color(0x5a4a3c));
        colors.put(EffectLook.BLAST_SCORCH, new Color(0x2a2220));
        colors.put(EffectLook.SHRAPNEL_IRON, new Color(0x8a90a0));
        colors.put(EffectLook.CONCUSSION_DUST, new Color(0xa49682));
        colors.put(EffectLook.NAPALM_SMOKE, new Color(0xc8401c));
        colors.put(EffectLook.NAPALM_RING, new Color(0xfff1c8));
        colors.put(EffectLook.TAR_POOL, new Color(0x2a2236));
        colors.put(EffectLook.TAR_GLOSS, new Color(0xa898c0));
        colors.put(EffectLook.TAR_RING, new Color(0xc8b8e0));
        colors.put(EffectLook.CRYO_FIELD, new Color(0x62869a));
        colors.put(EffectLook.STONE_RING, new Color(0xd8d0c0));
        colors.put(EffectLook.STORM_BLAST, new Color(0x8496ff));
        colors.put(EffectLook.SHOCK_DARK, new Color(0x101418));
        colors.put(EffectLook.SHOCK_RIM, new Color(0xc8d4ff));
        colors.put(EffectLook.SHOCK_BONE, new Color(0xf0f0e8));
        colors.put(EffectLook.EXECUTION_GLOW, new Color(0xff5a4a));
        colors.put(EffectLook.EXECUTION_EDGE, new Color(0xfff0e8));
        colors.put(EffectLook.BLAST_SHOCK_RING, new Color(255, 255, 255));
        colors.put(EffectLook.CURSE_DOOM, MarkerLooks.color(MarkerLook.DOOM));
        colors.put(EffectLook.CURSE_BLIGHT, MarkerLooks.color(MarkerLook.BLIGHT));
        colors.put(EffectLook.CURSE_BACKLASH, MarkerLooks.color(MarkerLook.BACKLASH));
        colors.put(EffectLook.NUKE_TRAIL, new Color(0x8a9a60));
        colors.put(EffectLook.STORM_CLOUD, new Color(0x3a4058));
        colors.put(EffectLook.FALLOUT_MOTE, new Color(0xc8e860));
        colors.put(EffectLook.HEALING_LIGHT, Tones.toward(ZoneLooks.color(ZoneLook.HEALING), Color.WHITE, 0.45f));
        colors.put(EffectLook.HASTE_WIND, Tones.toward(ZoneLooks.color(ZoneLook.HASTE), Color.WHITE, 0.4f));
        colors.put(EffectLook.RUNE_STONE, new Color(0x6a6a78));
        colors.put(EffectLook.WARD_RUNE, Tones.toward(ZoneLooks.color(ZoneLook.WARD), Color.WHITE, 0.5f));
        colors.put(EffectLook.HEX_BOLT, Tones.toward(MarkerLooks.color(MarkerLook.DISRUPTION), Color.WHITE, 0.25f));
        colors.put(EffectLook.BLINDING_GLINT, Tones.toward(MarkerLooks.color(MarkerLook.DISRUPTION), Color.WHITE, 0.7f));
        colors.put(EffectLook.GRAVITY_MOTE, Tones.toward(ZoneLooks.color(ZoneLook.FIELD_GRAVITY), Color.WHITE, 0.45f));
        colors.put(EffectLook.FIRE, new Color(0xe0521e));
        colors.put(EffectLook.DRAGON_FIRE, new Color(0xb8281a));
        colors.put(EffectLook.SOUL_FIRE, new Color(0x4a5ae0));
        colors.put(EffectLook.FIRE_CORE, new Color(0xffe27a));
        colors.put(EffectLook.SOUL_FIRE_CORE, new Color(0xc8d6ff));
        colors.put(EffectLook.FIRE_WHITE, new Color(0xfff6e6));
        colors.put(EffectLook.SOUL_FIRE_WHITE, new Color(0xf0eaff));
        colors.put(EffectLook.HEAT, new Color(0xe04a20));
        colors.put(EffectLook.SOUL_HEAT, new Color(0xa47cff));
        colors.put(EffectLook.CHAR, new Color(0x1c1210));
        colors.put(EffectLook.EMBER, new Color(0xfff0a0));
        colors.put(EffectLook.SOUL_EMBER, new Color(0xeef4ff));
        colors.put(EffectLook.FIRE_SMOKE, new Color(0x4a4448));
        colors.put(EffectLook.SOUL_SMOKE, new Color(0x3a3a58));
        colors.put(EffectLook.FLINT_STONE, new Color(0x4a4e5a));
        colors.put(EffectLook.SHARP_STONE, new Color(0xf0f0f4));
        colors.put(EffectLook.HARD_STONE, new Color(0x6a6e78));
        colors.put(EffectLook.SHADOW_STRIKE, new Color(0xd8ccff));
        colors.put(EffectLook.SHADOW_STRIKE_DEEP, new Color(0xb79cff));
        colors.put(EffectLook.MISS_DUST, new Color(0xc8c2b4));
        colors.put(EffectLook.REFUND_COIN, new Color(0xf2c660));
        colors.put(EffectLook.CASING_BRASS, new Color(0xd8b05a));
        colors.put(EffectLook.STEAM, new Color(0xeef2f6));
        colors.put(EffectLook.TOWER_DUST, new Color(0xb0a288));
        return colors;
    }
}
