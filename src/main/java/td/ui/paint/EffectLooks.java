package td.ui.paint;

import td.ui.render.EffectLook;
import td.ui.render.TowerLook;
import td.ui.render.ZoneLook;

import java.awt.Color;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** The table of effect looks: one colour per {@link EffectLook}, checked complete when this class loads. */
public final class EffectLooks {

    private static final Map<EffectLook, Color> COLORS = checkedComplete(colors());

    private EffectLooks() {
    }

    public static Color color(EffectLook look) {
        return COLORS.get(look);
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
        colors.put(EffectLook.SPOTLIGHT, new Color(255, 236, 170, 60));
        colors.put(EffectLook.LIGHT, new Color(255, 205, 120));
        colors.put(EffectLook.LIGHT_HIGH, new Color(255, 238, 195));
        colors.put(EffectLook.UPGRADE_READY, new Color(0x6e, 0xe0, 0x8a));
        colors.put(EffectLook.SPLASH_FLASH, ColorAlpha.withAlpha(new Color(255, 245, 210), 170));
        colors.put(EffectLook.SPLASH_DETONATION, new Color(255, 200, 90));
        colors.put(EffectLook.SPLASH_DETONATION_DARK, new Color(120, 30, 20));
        colors.put(EffectLook.STORMCALLER_FLASH, ColorAlpha.withAlpha(new Color(210, 230, 255), 170));
        colors.put(EffectLook.STORMCALLER_DETONATION, new Color(130, 190, 255));
        colors.put(EffectLook.STORMCALLER_DETONATION_DARK, new Color(20, 40, 120));
        colors.put(EffectLook.HEXER_FLASH, ColorAlpha.withAlpha(new Color(240, 215, 255), 170));
        colors.put(EffectLook.HEXER_DETONATION, new Color(200, 130, 255));
        colors.put(EffectLook.HEXER_DETONATION_DARK, new Color(70, 20, 110));
        colors.put(EffectLook.ARC, new Color(170, 210, 255));
        colors.put(EffectLook.STONE, new Color(236, 214, 168));
        colors.put(EffectLook.CAST, new Color(200, 120, 255));
        colors.put(EffectLook.SUNDIAL, TowerLooks.color(TowerLook.PULSE));
        colors.put(EffectLook.SUNDIAL_UMBRA, new Color(0x6a58b0));
        colors.put(EffectLook.BLAST_RING, new Color(255, 255, 255));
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
        return colors;
    }
}
