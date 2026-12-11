package td.ui.paint;

import td.path.PathColor;
import td.ui.paint.BossLook.Material;
import td.ui.render.BlackoutBossDraw;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/** The table of boss looks: one row per look a boss alone wears. */
public final class BossLooks {

    /** The steel of a blade that cuts a tower in two. */
    public static final Color BLADE = new Color(0xFFEFF4);

    private static final Material MASONRY = new Material(new Color(0x5A6278), new Color(0xB6C0D4), 1);
    private static final BossLook HOST = new BossLook(new Color(0xFFDC78), new Color(0xFFB347), new Color(0x04060E), MASONRY);
    private static final Map<EnemyLook, BossLook> LOOKS = Map.ofEntries(
            Map.entry(EnemyLook.PILGRIMAGE, HOST),
            Map.entry(EnemyLook.MONOLITH, new BossLook(new Color(0xAF78FF), new Color(0xFFD468), new Color(0x05020C),
                    new Material(new Color(0x45406A), new Color(0x9B95C4), 1.5))),
            Map.entry(EnemyLook.LONG_WINTER, new BossLook(new Color(0xA8DCFF), new Color(0xE4F6FF), new Color(0x274E86),
                    new Material(new Color(0x5E9CCB), new Color(0xE2F5FF), 2.6))),
            Map.entry(EnemyLook.CALDERA, new BossLook(new Color(0xFF7A2E), new Color(0xFFB048), new Color(0x3B1A18),
                    MASONRY)),
            Map.entry(EnemyLook.CITADEL, new BossLook(new Color(0xD6E0EE), new Color(0xFFC46A), new Color(0x0A0912),
                    MASONRY)),
            Map.entry(EnemyLook.LANDSLIDE, new BossLook(new Color(0xC8E6B0), new Color(0xE2F6D2), new Color(0x050805),
                    MASONRY)),
            Map.entry(EnemyLook.UNTOUCHABLE, new BossLook(new Color(0xFF7EA8), new Color(0xF03A5C), new Color(0x0D050B),
                    new Material(new Color(0x93304F), new Color(0xFF7EA8), 2.2))),
            Map.entry(EnemyLook.VIGIL, new BossLook(new Color(0xF2EBDA), new Color(0xFFFFFF), new Color(0x020208),
                    new Material(new Color(0x8C8474), new Color(0xF2EBDA), 1.6))),
            Map.entry(EnemyLook.GRANDMASTER, new BossLook(new Color(0xE070E0), new Color(0xF49CF4), new Color(0x0C0410),
                    MASONRY)),
            Map.entry(EnemyLook.REGROWTH, new BossLook(new Color(0xFFB43C), new Color(0xD8F53C), new Color(0x120A10),
                    new Material(new Color(0x9C431F), new Color(0xF08A4A), 1.7))),
            Map.entry(EnemyLook.LAST_LAP, new BossLook(new Color(0x6FF0E4), new Color(0xB8FFF6), new Color(0x0A1216),
                    new Material(new Color(0x9A8630), new Color(0xE8D84E), 2.4))),
            Map.entry(EnemyLook.HAUNTING, new BossLook(new Color(0x9FBFAE), new Color(0xCFE6D8), new Color(0x050B0A),
                    new Material(new Color(0x55716B), new Color(0xB4CCBF), 2.2))),
            Map.entry(EnemyLook.BLACKOUT, new BossLook(new Color(0xA98CFF), new Color(0xFFB84A), new Color(0x17131F),
                    MASONRY)),
            Map.entry(EnemyLook.IMMACULATE, new BossLook(new Color(0xEAF4FF), new Color(0xFFFFFF), new Color(0x05060A),
                    new Material(new Color(0xAEB9D2), new Color(0xFBFCFF), 1.8))));
    private static final Color[] LAMPS = IntStream.rangeClosed(0, BlackoutBossDraw.HOST_LIGHT).mapToObj(BlackoutBossDraw::colorOf)
            .map(BossLooks::colorOf).toArray(Color[]::new);

    private BossLooks() {
    }

    /** The row of a boss of {@code look}: the host's, for one that fights in a body its soldiers share. */
    public static BossLook of(EnemyLook look) {
        return LOOKS.getOrDefault(look, HOST);
    }

    /** The colour of the lamp numbered {@code lamp}, or of the host's own light. */
    public static Color lamp(int lamp) {
        return LAMPS[lamp];
    }

    /** Throws if one of {@code bosses}, the looks only a boss wears, has no row. */
    public static void requireRows(Set<EnemyLook> bosses) {
        Set<EnemyLook> missing = EnumSet.noneOf(EnemyLook.class);
        missing.addAll(bosses);
        missing.removeAll(LOOKS.keySet());
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Bosses without a row of colours: " + missing);
        }
    }

    private static Color colorOf(PathColor color) {
        return new Color(color.r(), color.g(), color.b());
    }
}
