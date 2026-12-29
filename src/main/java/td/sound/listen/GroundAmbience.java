package td.sound.listen;

import td.enemy.BodyArchetype;
import td.sound.scene.Cue;
import td.sound.scene.SoundPlace;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static java.util.Map.entry;

/** What a place sounds like, by the ground it lies on. One without a row is still. */
final class GroundAmbience {

    private static final Ambience STILL = new Ambience(List.of(), List.of(), Optional.empty(), Set.of());

    private final Map<SoundPlace, Ambience> rows;

    private GroundAmbience(Map<SoundPlace, Ambience> rows) {
        this.rows = rows;
    }

    static GroundAmbience builtIn() {
        return new GroundAmbience(Map.ofEntries(
                entry(SoundPlace.SIEGE, new Ambience(List.of(Cue.AMB_VILLAGE), List.of(), Optional.empty(), Set.of())),
                entry(SoundPlace.SWARM, new Ambience(List.of(Cue.AMB_HIVE), List.of(), Optional.empty(), Set.of())),
                entry(SoundPlace.STORM, new Ambience(List.of(Cue.AMB_WIND), List.of(Cue.AMB_RAIN),
                        Optional.of(Cue.AMB_THUNDER_FAR), Set.of(BodyArchetype.THUNDER, BodyArchetype.LIGHTNING)))));
    }

    Ambience of(SoundPlace ground) {
        return this.rows.getOrDefault(ground, STILL);
    }

    /**
     * @param loops       what goes on all the time
     * @param closedLoops what goes on too, until the board's black opens the ground
     * @param scattered   what comes now and then
     * @param silencers   the bodies whose being in the wave holds {@code scattered} back: they make that sound themselves,
     *                    and it is to mean one thing at a time
     */
    record Ambience(List<Cue> loops, List<Cue> closedLoops, Optional<Cue> scattered, Set<BodyArchetype> silencers) {
    }
}
