package td.ui.paint;

import td.ui.render.MarkerLook;
import td.ui.render.Palette;

import java.awt.Color;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** The table of marker looks: one colour per {@link MarkerLook}, checked complete when this class loads. */
public final class MarkerLooks {

    private static final Map<MarkerLook, Color> COLORS = checkedComplete(colors());

    /** How bright the strongest part of a colour is at least, as a light and as a dye. */
    private static final int LEAST_LIGHT = 215;
    private static final int LEAST_DYE = 96;
    /** A dye its parts less apart than this is a grey, and above this a pale one, darkened so far beside white. */
    private static final int GREY_SPREAD = 60;
    private static final int PALE = 140;
    private static final float GREY_DARKENED = 0.42f;

    private MarkerLooks() {
    }

    public static Color color(MarkerLook look) {
        return COLORS.get(look);
    }

    /** The colour {@code look} shines in: its own, scaled up where it is too dark to be a light. */
    public static Color light(MarkerLook look) {
        Color color = color(look);
        int most = most(color);
        if (most >= LEAST_LIGHT) {
            return color;
        }
        double by = LEAST_LIGHT / (double) most;
        return new Color((int) (color.getRed() * by), (int) (color.getGreen() * by), (int) (color.getBlue() * by));
    }

    /** The colour {@code look} stains a white thing in: a dark one lit enough to be seen on black too, a pale grey one dark enough beside white. */
    public static Color dye(MarkerLook look) {
        Color color = color(look);
        int most = most(color);
        int least = Math.min(color.getRed(), Math.min(color.getGreen(), color.getBlue()));
        if (most < LEAST_DYE) {
            return Hud.mix(color, Color.WHITE, (LEAST_DYE - most) / 255f);
        }
        return most - least < GREY_SPREAD && most > PALE ? Hud.mix(color, Color.BLACK, GREY_DARKENED) : color;
    }

    private static int most(Color color) {
        return Math.max(color.getRed(), Math.max(color.getGreen(), color.getBlue()));
    }

    private static Map<MarkerLook, Color> checkedComplete(Map<MarkerLook, Color> colors) {
        Set<MarkerLook> missing = EnumSet.allOf(MarkerLook.class);
        missing.removeAll(colors.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Marker looks without a row: " + missing);
        }
        return colors;
    }

    private static Map<MarkerLook, Color> colors() {
        Map<MarkerLook, Color> colors = new EnumMap<>(MarkerLook.class);
        colors.put(MarkerLook.CHILL, new Color(140, 170, 255));
        colors.put(MarkerLook.BURN, new Color(255, 120, 40));
        colors.put(MarkerLook.FREEZE, new Color(150, 220, 255));
        colors.put(MarkerLook.DAZED, new Color(255, 235, 120));
        colors.put(MarkerLook.DOOM, new Color(190, 90, 255));
        colors.put(MarkerLook.BLIGHT, new Color(70, 214, 168));
        colors.put(MarkerLook.BACKLASH, new Color(255, 70, 120));
        colors.put(MarkerLook.EFFIGY, new Color(232, 186, 92));
        colors.put(MarkerLook.SILENCED, new Color(170, 120, 255));
        colors.put(MarkerLook.ANCHORED, new Color(150, 150, 170));
        colors.put(MarkerLook.UNRAVELED, new Color(220, 120, 255));
        colors.put(MarkerLook.TOLL, new Color(255, 170, 70));
        colors.put(MarkerLook.DRAGGED, new Color(110, 120, 200));
        colors.put(MarkerLook.DEAD_ZONE, new Color(172, 172, 178));
        colors.put(MarkerLook.WITHERED, new Color(150, 120, 80));
        colors.put(MarkerLook.AGES, new Color(196, 168, 112));
        colors.put(MarkerLook.AMBERED, new Color(240, 160, 40));
        colors.put(MarkerLook.WET, new Color(80, 165, 205));
        colors.put(MarkerLook.CRACKED, new Color(210, 170, 120));
        colors.put(MarkerLook.SINGED, new Color(235, 120, 60));
        colors.put(MarkerLook.TARRED, new Color(70, 55, 45));
        colors.put(MarkerLook.BLEEDING, new Color(200, 30, 50));
        colors.put(MarkerLook.SOULFIRE, new Color(90, 150, 255));
        colors.put(MarkerLook.SHIELD, new Color(220, 220, 100));
        colors.put(MarkerLook.INVISIBLE, new Color(180, 180, 180));
        colors.put(MarkerLook.SPRINTING, new Color(130, 240, 180));
        colors.put(MarkerLook.HASTENED, new Color(120, 230, 230));
        colors.put(MarkerLook.SPELLPROOF, new Color(196, 158, 255));
        colors.put(MarkerLook.UNYIELDING, new Color(245, 160, 40));
        colors.put(MarkerLook.RESOLVE, new Color(228, 228, 228));
        colors.put(MarkerLook.EN_GARDE, new Color(255, 190, 210));
        colors.put(MarkerLook.KNEELING, new Color(240, 234, 214));
        colors.put(MarkerLook.SEALED, new Color(255, 194, 74));
        colors.put(MarkerLook.HEAL, new Color(92, 180, 112));
        colors.put(MarkerLook.VULNERABLE, new Color(235, 80, 150));
        colors.put(MarkerLook.REVEALED, new Color(235, 240, 255));
        colors.put(MarkerLook.POISON, new Color(170, 210, 40));
        colors.put(MarkerLook.IRRADIATED, new Color(225, 240, 60));
        colors.put(MarkerLook.SCORCHED, new Color(62, 46, 42));
        colors.put(MarkerLook.SICKENED, new Color(110, 140, 70));
        colors.put(MarkerLook.SUNDERED, new Color(190, 190, 200));
        colors.put(MarkerLook.EXPOSED, new Color(255, 215, 80));
        colors.put(MarkerLook.PRIORITY, new Color(230, 62, 52));
        colors.put(MarkerLook.SELECTION, new Color(255, 255, 255));
        colors.put(MarkerLook.DISRUPTION, new Color(235, 90, 200));
        colors.put(MarkerLook.SPAWN_BURST, Color.WHITE);
        colors.put(MarkerLook.CRIT_SPARK, Color.WHITE);
        colors.put(MarkerLook.AFFIXED, new Color(0, 195, 145));
        colors.put(MarkerLook.RANK_CHEVRON, new Color(0xd2a456));
        colors.put(MarkerLook.RANK_ELITE, new Color(230, 190, 60));
        colors.put(MarkerLook.RANK_CHAMPION, new Color(0xf2c660));
        colors.put(MarkerLook.RANK_BOSS, RoleColors.colorFor(Palette.ROUND_SKULL_BOSS));
        colors.put(MarkerLook.AIM, new Color(234, 234, 239));
        colors.put(MarkerLook.BLOCKED, new Color(0xff6a5a));
        return colors;
    }
}
