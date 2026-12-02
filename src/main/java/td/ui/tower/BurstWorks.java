package td.ui.tower;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.render.TowerLook;

import java.awt.Color;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The works of the Burst and its forks: the onager, the Stormcaller's coil under a ball of light, and the Hexer's
 * violet glass in brass claws. A fork's top turns slowly on the wall clock (the coil's prongs, the hexes flowing in the
 * glass) as a head turned in steps; nothing of theirs aims.
 */
final class BurstWorks {

    static final Color WOOD = new Color(0xb5845a);
    static final Color WOOD_DARK = new Color(0x7a543c);
    static final Color IRON_DARK = new Color(0x343944);
    /** The widest an idle glow reaches, in cells: wider, a board of towers out-shines its enemies. */
    static final double IDLE_REACH = 0.3;
    /** Tier IV's masses are this much thicker. */
    static final double GREAT = 1.26;
    /** How fast a fork's top turns, in radians a second: the coil's prongs, the hexes in the glass. */
    private static final double PRONG_TURN = 0.5;
    private static final double GLASS_TURN = 1.3;
    /** Past this many kept marks every one is dropped and built again as it is needed. */
    private static final int KEPT_MARKS = 256;

    private BurstWorks() {
    }

    /** The looks this family draws, each with its design: {@link TowerWorks}' line for the family. */
    static Map<TowerLook, WorkDesign> designs() {
        return Map.of(TowerLook.BURST, new OnagerDesign(), TowerLook.STORMCALLER, new StormcallerDesign(),
                TowerLook.HEXER, new HexerDesign());
    }

    /** Where {@code look}'s turning top points at {@code seconds} of its wall clock, in radians: 0 for the onager. */
    static double turnOf(TowerLook look, float seconds) {
        if (look == TowerLook.STORMCALLER) {
            return PRONG_TURN * seconds;
        }
        return look == TowerLook.HEXER ? GLASS_TURN * seconds : 0.0;
    }

    /** How thick a work's masses are at {@code tier}. */
    static double thick(int tier) {
        return tier == WorkPose.TIERS - 1 ? GREAT : 1;
    }

    /** A finished part of a work: grown nowhere, casting no shadow of its own. */
    static Being done(BeingSketch sketch) {
        return sketch.shadow(WorkFooting.UNSHADOWED).done();
    }

    /** {@code colour} at {@code alpha} of 255: how strong a lamp burns at full wake. */
    static Color strength(Color colour, int alpha) {
        return new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), alpha);
    }

    /** The mark kept for {@code key} in {@code marks}, built by {@code build} the first time it is asked for. */
    static <K> WorkMark kept(Map<K, WorkMark> marks, K key, Function<K, WorkMark> build) {
        WorkMark kept = marks.get(key);
        if (kept != null) {
            return kept;
        }
        if (marks.size() > KEPT_MARKS) {
            marks.clear();
        }
        WorkMark built = build.apply(key);
        WorkMark raced = marks.putIfAbsent(key, built);
        return raced != null ? raced : built;
    }

    /** A new table of kept marks: any thread may ask for one. */
    static <K> Map<K, WorkMark> marks() {
        return new ConcurrentHashMap<>();
    }
}
