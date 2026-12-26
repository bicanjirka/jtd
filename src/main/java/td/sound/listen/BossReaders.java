package td.sound.listen;

import td.enemy.BodyArchetype;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import static java.util.Map.entry;

/** Who reads which body of a boss's fight for what only that boss lets be heard. */
final class BossReaders {

    private final Map<BodyArchetype, BossReader> rows;

    private BossReaders(Map<BodyArchetype, BossReader> rows) {
        this.rows = new EnumMap<>(BodyArchetype.class);
        this.rows.putAll(rows);
    }

    static BossReaders of(Map<BodyArchetype, BossReader> rows) {
        return new BossReaders(rows);
    }

    static BossReaders builtIn() {
        return of(Map.ofEntries(
                entry(BodyArchetype.BLACKOUT, new BlackoutSoundings()),
                entry(BodyArchetype.CALDERA, new CalderaSoundings()),
                entry(BodyArchetype.CITADEL, new CitadelSoundings()),
                entry(BodyArchetype.COLOSSUS, new ColossusSoundings()),
                entry(BodyArchetype.GRANDMASTER, new GrandmasterSoundings()),
                entry(BodyArchetype.HAUNTING, new HauntingSoundings()),
                entry(BodyArchetype.IMMACULATE, new ImmaculateSoundings()),
                entry(BodyArchetype.KEEPER, new KeeperSoundings()),
                entry(BodyArchetype.LANDSLIDE, new LandslideSoundings()),
                entry(BodyArchetype.LAST_LAP, new LastLapSoundings()),
                entry(BodyArchetype.LONG_WINTER, new LongWinterSoundings()),
                entry(BodyArchetype.MINOTAUR, new MinotaurSoundings()),
                entry(BodyArchetype.MOLTEN_CORE, new CoreSoundings()),
                entry(BodyArchetype.MONOLITH, new MonolithSoundings()),
                entry(BodyArchetype.PILGRIMAGE, new PilgrimageSoundings()),
                entry(BodyArchetype.REGROWTH_TAIL, new RegrowthSoundings()),
                entry(BodyArchetype.TALOS, new TalosSoundings()),
                entry(BodyArchetype.UNTOUCHABLE, new UntouchableSoundings()),
                entry(BodyArchetype.VIGIL, new VigilSoundings()),
                entry(BodyArchetype.WARDEN, new WardenSoundings())));
    }

    /** Empty for a body with nothing of its own to be heard. */
    Optional<BossReader> of(BodyArchetype body) {
        return Optional.ofNullable(this.rows.get(body));
    }
}
