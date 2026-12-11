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
    private static final BossLook HOST = new BossLook(new Color(0x15B0C9), new Color(0x49E4FF), new Color(0x04060E), MASONRY);
    private static final Map<EnemyLook, BossLook> LOOKS = Map.ofEntries(
            Map.entry(EnemyLook.PILGRIMAGE, HOST),
            Map.entry(EnemyLook.MONOLITH, new BossLook(new Color(0x8E6BF7), new Color(0xFFE17B), new Color(0x05020C),
                    new Material(new Color(0x45406A), new Color(0x9B95C4), 1.5))),
            Map.entry(EnemyLook.LONG_WINTER, new BossLook(new Color(0x0A98E2), new Color(0x93C5FD), new Color(0x274E86),
                    new Material(new Color(0x5E9CCB), new Color(0xE2F5FF), 2.6))),
            Map.entry(EnemyLook.CALDERA, new BossLook(new Color(0xF53D2A), new Color(0xFF8D4C), new Color(0x3B1A18),
                    MASONRY)),
            Map.entry(EnemyLook.CITADEL, new BossLook(new Color(0xDE871B), new Color(0xFFC169), new Color(0x0A0912),
                    MASONRY)),
            Map.entry(EnemyLook.LANDSLIDE, new BossLook(new Color(0x4CA865), new Color(0x3CE186), new Color(0x050805),
                    MASONRY)),
            Map.entry(EnemyLook.UNTOUCHABLE, new BossLook(new Color(0xFE5B89), new Color(0xEB1038), new Color(0x0D050B),
                    new Material(new Color(0x93304F), new Color(0xFF7EA8), 2.2))),
            Map.entry(EnemyLook.VIGIL, new BossLook(new Color(0xE6DC24), new Color(0xFFFFFF), new Color(0x020208),
                    new Material(new Color(0x8C8474), new Color(0xF2EBDA), 1.6))),
            Map.entry(EnemyLook.GRANDMASTER, new BossLook(new Color(0xE159D6), new Color(0xFFA3EA), new Color(0x0C0410),
                    MASONRY)),
            Map.entry(EnemyLook.REGROWTH, new BossLook(new Color(0x88C12D), new Color(0x74F94D), new Color(0x120A10),
                    new Material(new Color(0x9C431F), new Color(0xF08A4A), 1.7))),
            Map.entry(EnemyLook.LAST_LAP, new BossLook(new Color(0x0EC4C3), new Color(0x7BFCF6), new Color(0x0A1216),
                    new Material(new Color(0x9A8630), new Color(0xE8D84E), 2.4))),
            Map.entry(EnemyLook.HAUNTING, new BossLook(new Color(0x62BB9D), new Color(0x78F9CB), new Color(0x050B0A),
                    new Material(new Color(0x55716B), new Color(0xB4CCBF), 2.2))),
            Map.entry(EnemyLook.BLACKOUT, new BossLook(new Color(0x0556D0), new Color(0x6A9CFF), new Color(0x17131F),
                    MASONRY)),
            Map.entry(EnemyLook.MINOTAUR, new BossLook(new Color(0xC8303A), new Color(0xFFB060), new Color(0x0B0706),
                    new Material(new Color(0x6B5E4A), new Color(0xE4D9BE), 1.4))),
            Map.entry(EnemyLook.TALOS, new BossLook(new Color(0xF0C24E), new Color(0xFF5A36), new Color(0x0C0904),
                    new Material(new Color(0x5E4520), new Color(0xE8C46A), 1.6))),
            Map.entry(EnemyLook.IMMACULATE, new BossLook(new Color(0xDEF4FF), new Color(0xFFECC9), new Color(0x05060A),
                    new Material(new Color(0xAEB9D2), new Color(0xFBFCFF), 1.8))),
            Map.entry(EnemyLook.THUNDER, new BossLook(new Color(0x6E86C8), new Color(0xB9C8F2), new Color(0x07090F),
                    new Material(new Color(0x2B3142), new Color(0x8C9AB8), 1.6))),
            Map.entry(EnemyLook.LIGHTNING, new BossLook(new Color(0xC9B8FF), new Color(0xFFFFFF), new Color(0x0A0814),
                    new Material(new Color(0x5C5488), new Color(0xF1ECFF), 2.4))),
            Map.entry(EnemyLook.COLOSSUS, new BossLook(new Color(0xFF7424), new Color(0xFFE4BC), new Color(0x090706),
                    new Material(new Color(0x2E2B31), new Color(0x7A746F), 1.3))),
            Map.entry(EnemyLook.MOLTEN_CORE, new BossLook(new Color(0xFFB13A), new Color(0xFFF3CF), new Color(0x140603),
                    new Material(new Color(0x3B2216), new Color(0xFF9A48), 1.1))),
            Map.entry(EnemyLook.KEEPER, new BossLook(new Color(0xE8B45A), new Color(0xFFD98A), new Color(0x0B0805),
                    new Material(new Color(0x8A6A3A), new Color(0xF3DDB0), 1.4))),
            Map.entry(EnemyLook.WARDEN, new BossLook(new Color(0xC58BFF), new Color(0xFFE9B0), new Color(0x0B0612),
                    new Material(new Color(0x8A4B12), new Color(0xFFC24A), 1.8))));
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
