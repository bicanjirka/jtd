package td.sound.listen;

import td.enemy.BodyArchetype;
import td.sound.scene.Cue;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static java.util.Map.entry;
import static td.sound.listen.BossMoment.APPROACH;
import static td.sound.listen.BossMoment.ARRIVAL;
import static td.sound.listen.BossMoment.END;
import static td.sound.listen.BossMoment.phase;

/**
 * Which sound of its own each boss has for the {@link BossMoment moments} every boss has, a line a sound. For a moment
 * without a line {@link BossSoundings} says what is heard.
 */
final class BossCues {

    /** In seconds: how long a phase's sound winds up to its blow, unless it begins with that. */
    private static final double WINDS_UP = 1.2;
    /** Those of a phase the game stands still for at length that begin with their blow. */
    private static final Set<Cue> BEGIN_WITH_THE_BLOW = EnumSet.of(Cue.BOSS_MONOLITH_BREAKS);

    private final Map<BodyArchetype, Map<BossMoment, Cue>> rows;

    private BossCues(Map<BodyArchetype, Map<BossMoment, Cue>> rows) {
        this.rows = new EnumMap<>(BodyArchetype.class);
        this.rows.putAll(rows);
    }

    static BossCues of(Map<BodyArchetype, Map<BossMoment, Cue>> rows) {
        return new BossCues(rows);
    }

    static BossCues builtIn() {
        return of(Map.ofEntries(
                entry(BodyArchetype.BLACKOUT, Map.of(
                        ARRIVAL, Cue.BOSS_BLACKOUT_ARRIVE,
                        phase(1), Cue.BOSS_BLACKOUT_LAMP,
                        phase(2), Cue.BOSS_BLACKOUT_LAMP,
                        phase(3), Cue.BOSS_BLACKOUT_LAST,
                        END, Cue.BOSS_BLACKOUT_FALL)),
                entry(BodyArchetype.CALDERA, Map.of(
                        ARRIVAL, Cue.BOSS_CALDERA_ARRIVE,
                        phase(1), Cue.BOSS_CALDERA_ERUPTS,
                        END, Cue.BOSS_CALDERA_FALL)),
                entry(BodyArchetype.CITADEL, Map.of(
                        ARRIVAL, Cue.BOSS_CITADEL_ARRIVE,
                        phase(1), Cue.BOSS_CITADEL_BULWARK,
                        phase(2), Cue.BOSS_CITADEL_BULWARK,
                        phase(3), Cue.BOSS_CITADEL_LAST,
                        END, Cue.BOSS_CITADEL_FALL)),
                entry(BodyArchetype.COLOSSUS, Map.of(
                        ARRIVAL, Cue.BOSS_COLOSSUS_ARRIVE,
                        phase(1), Cue.BOSS_COLOSSUS_EMPTIED)),
                entry(BodyArchetype.GRANDMASTER, Map.of(
                        ARRIVAL, Cue.BOSS_KING_ARRIVE,
                        phase(1), Cue.BOSS_KING_SHIELD,
                        phase(2), Cue.BOSS_KING_LAST,
                        END, Cue.BOSS_KING_FALL)),
                entry(BodyArchetype.HAUNTING, Map.of(
                        ARRIVAL, Cue.BOSS_HAUNTING_ARRIVE,
                        phase(1), Cue.BOSS_HAUNTING_OPENS,
                        phase(3), Cue.BOSS_HAUNTING_LAST,
                        END, Cue.BOSS_HAUNTING_FALL)),
                entry(BodyArchetype.IMMACULATE, Map.of(
                        ARRIVAL, Cue.BOSS_IMMACULATE_ARRIVE,
                        phase(1), Cue.BOSS_IMMACULATE_OPENS,
                        phase(2), Cue.BOSS_IMMACULATE_LAST,
                        END, Cue.BOSS_IMMACULATE_FALL)),
                entry(BodyArchetype.KEEPER, Map.of(
                        ARRIVAL, Cue.BOSS_KEEPER_ARRIVE,
                        phase(1), Cue.BOSS_KEEPER_HOUR,
                        phase(2), Cue.BOSS_KEEPER_GLASS,
                        END, Cue.BOSS_KEEPER_FALL)),
                entry(BodyArchetype.LANDSLIDE, Map.of(
                        ARRIVAL, Cue.BOSS_LANDSLIDE_ARRIVE,
                        phase(1), Cue.BOSS_LANDSLIDE_SUNDER,
                        END, Cue.BOSS_LANDSLIDE_FALL)),
                entry(BodyArchetype.LAST_LAP, Map.of(
                        ARRIVAL, Cue.BOSS_RUNNER_ARRIVE,
                        phase(2), Cue.BOSS_RUNNER_LAST,
                        END, Cue.BOSS_RUNNER_FALL)),
                entry(BodyArchetype.LONG_WINTER, Map.of(
                        ARRIVAL, Cue.BOSS_WINTER_ARRIVE,
                        phase(1), Cue.BOSS_WINTER_DEEPENS,
                        phase(2), Cue.BOSS_WINTER_DEEPENS,
                        phase(3), Cue.BOSS_WINTER_WHITEOUT,
                        END, Cue.BOSS_WINTER_FALL)),
                entry(BodyArchetype.MINOTAUR, Map.of(
                        ARRIVAL, Cue.BOSS_MINOTAUR_ARRIVE,
                        phase(1), Cue.BOSS_MINOTAUR_RAGE,
                        phase(2), Cue.BOSS_MINOTAUR_LAST,
                        END, Cue.BOSS_MINOTAUR_FALL)),
                entry(BodyArchetype.MOLTEN_CORE, Map.of(
                        ARRIVAL, Cue.BOSS_CORE_ARRIVE,
                        END, Cue.BOSS_CORE_FALL)),
                entry(BodyArchetype.MONOLITH, Map.of(
                        ARRIVAL, Cue.BOSS_MONOLITH_ARRIVE,
                        phase(1), Cue.BOSS_MONOLITH_BREAKS,
                        phase(2), Cue.BOSS_MONOLITH_OPENS,
                        END, Cue.BOSS_MONOLITH_FALL)),
                entry(BodyArchetype.PILGRIMAGE, Map.of(
                        ARRIVAL, Cue.BOSS_PILGRIM_ARRIVE,
                        phase(1), Cue.BOSS_PILGRIM_MARCH,
                        phase(2), Cue.BOSS_PILGRIM_ELITES,
                        phase(3), Cue.BOSS_PILGRIM_LAST,
                        END, Cue.BOSS_PILGRIM_FALL)),
                entry(BodyArchetype.REGROWTH, Map.of(
                        ARRIVAL, Cue.BOSS_REGROWTH_ARRIVE,
                        phase(1), Cue.BOSS_REGROWTH_SHEDS,
                        phase(2), Cue.BOSS_REGROWTH_SHEDS,
                        phase(3), Cue.BOSS_REGROWTH_OUTBREAK,
                        END, Cue.BOSS_REGROWTH_FALL)),
                entry(BodyArchetype.TALOS, Map.of(
                        APPROACH, Cue.BOSS_TALOS_STEPS,
                        ARRIVAL, Cue.BOSS_TALOS_ARRIVE,
                        phase(1), Cue.BOSS_TALOS_BARE,
                        END, Cue.BOSS_TALOS_FALL)),
                entry(BodyArchetype.UNTOUCHABLE, Map.of(
                        ARRIVAL, Cue.BOSS_DUELLIST_ARRIVE,
                        phase(1), Cue.BOSS_DUELLIST_GUARD,
                        phase(2), Cue.BOSS_DUELLIST_CUT,
                        END, Cue.BOSS_DUELLIST_FALL)),
                entry(BodyArchetype.VIGIL, Map.of(
                        ARRIVAL, Cue.BOSS_VIGIL_ARRIVE,
                        phase(1), Cue.BOSS_VIGIL_SECOND,
                        phase(2), Cue.BOSS_VIGIL_MARTYR,
                        END, Cue.BOSS_VIGIL_FALL)),
                entry(BodyArchetype.WARDEN, Map.of(
                        ARRIVAL, Cue.BOSS_WARDEN_ARRIVE,
                        phase(1), Cue.BOSS_WARDEN_SEAL,
                        phase(2), Cue.BOSS_WARDEN_HATCH,
                        phase(3), Cue.BOSS_WARDEN_SEAL,
                        phase(4), Cue.BOSS_WARDEN_FRENZY,
                        END, Cue.BOSS_WARDEN_FALL))));
    }

    /** How long before the boss is seen to break into its phase {@code cue} begins, in seconds. */
    static double leads(Cue cue) {
        return BEGIN_WITH_THE_BLOW.contains(cue) ? 0 : WINDS_UP;
    }

    /** The own sound of a boss of the kind {@code body} for {@code moment}. */
    Optional<Cue> of(BodyArchetype body, BossMoment moment) {
        return Optional.ofNullable(this.rows.getOrDefault(body, Map.of()).get(moment));
    }
}
