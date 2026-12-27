package td.ui.paint;


import td.ui.render.TowerLook;

import java.awt.Color;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** The table of tower looks: one row per {@link TowerLook}, checked complete when this class loads. */
public final class TowerLooks {

    private static final Map<TowerLook, Color> ROWS = checkedComplete(rows());

    private TowerLooks() {
    }

    /** A tower's colour. Its board look and its icon are its work's, from its family in {@code TowerWorks}. */
    public static Color color(TowerLook look) {
        return ROWS.get(look);
    }

    static Map<TowerLook, Color> checkedComplete(Map<TowerLook, Color> rows) {
        Set<TowerLook> missing = EnumSet.allOf(TowerLook.class);
        missing.removeAll(rows.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Tower looks without a row: " + missing);
        }
        return rows;
    }

    private static Map<TowerLook, Color> rows() {
        Map<TowerLook, Color> rows = new EnumMap<>(TowerLook.class);
        rows.put(TowerLook.SNIPER, new Color(0xa6d674));
        rows.put(TowerLook.BURST, new Color(0xe2746c));
        rows.put(TowerLook.STORMCALLER, new Color(0x8496ff));
        rows.put(TowerLook.HEXER, new Color(0xb88ae8));
        Color obelisk = new Color(0x8f86b8);
        rows.put(TowerLook.OBELISK, obelisk);
        // A rune changes the stone's mark, never its colour.
        rows.put(TowerLook.RUNE_OF_AGES, obelisk);
        rows.put(TowerLook.RUNE_OF_STILLNESS, obelisk);
        rows.put(TowerLook.RUNE_OF_SHADOW, obelisk);
        rows.put(TowerLook.BEACON, new Color(0xd8b866));
        rows.put(TowerLook.MORTAR, new Color(0xc39062));
        rows.put(TowerLook.AERIE, new Color(0x5cc4e2));
        rows.put(TowerLook.RUBY, new Color(0xd06a84));
        rows.put(TowerLook.SHADE, new Color(0xa6e8c8));
        rows.put(TowerLook.MOONSTONE, new Color(0xc8d4ea));
        rows.put(TowerLook.BLOODSTONE, new Color(0xb4707c));
        rows.put(TowerLook.SCORCHER, new Color(0xea862a));
        rows.put(TowerLook.SOULFIRE, new Color(0xc8b4ff));
        return rows;
    }
}
