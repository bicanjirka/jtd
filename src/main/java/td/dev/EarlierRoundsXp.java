package td.dev;

import td.path.ArcLengthPath;
import td.tower.Tower;
import td.util.ThreadConfined;
import td.wave.Wave;
import td.world.GameWorld;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntSupplier;

/**
 * While on, every tower on the board has at least the XP that the earlier rounds' scripted enemies are worth on the lanes
 * its range touches, so a tower built late is as grown as one that stood there from the start. It only ever gives:
 * turned off, a tower keeps what it has.
 * <p>
 * Whether a tower has enough is worked out when the towers, the level or the rounds before this one changed. A tower whose
 * range grows by an upgrade so takes up a lane it newly touches with the next change.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class EarlierRoundsXp {

    private final GameWorld world;
    private final IntSupplier roundsBefore;
    /** Set by the EDT. */
    private volatile boolean on;
    /** What every tower was last given its due for; empty while off. */
    private Optional<Situation> settled = Optional.empty();

    /** What the towers' due follows from. */
    private record Situation(List<Tower> towers, LoadedLevel level, int roundsBefore) {

        /** Whether nothing of it changed: each is replaced whole when it does, so the same object says the same. */
        private boolean isStill(List<Tower> towers, LoadedLevel level, int roundsBefore) {
            return this.towers == towers && this.level == level && this.roundsBefore == roundsBefore;
        }
    }

    /** @param roundsBefore how many rounds came before the one out, or before the one that waits while none is */
    public EarlierRoundsXp(GameWorld world, IntSupplier roundsBefore) {
        this.world = world;
        this.roundsBefore = roundsBefore;
    }

    /** Any thread; the next tick acts on it. */
    public void setOn(boolean on) {
        this.on = on;
    }

    /** Any thread. */
    public boolean isOn() {
        return this.on;
    }

    /** Gives each tower what it lacks, where anything that decides it changed. */
    public void doTick() {
        if (!this.on) {
            this.settled = Optional.empty();
            return;
        }
        List<Tower> towers = this.world.towers().all();
        LoadedLevel level = this.world.level();
        int before = this.roundsBefore.getAsInt();
        if (this.settled.filter(last -> last.isStill(towers, level, before)).isPresent()) {
            return;
        }
        this.settled = Optional.of(new Situation(towers, level, before));
        Map<PathRuntime, Integer> worths = worthOfLanes(level, before);
        for (Tower tower : towers) {
            int lacking = floorOf(worths, tower) - tower.experience().xp();
            if (lacking > 0) {
                tower.earnXp(lacking);
            }
        }
    }

    /**
     * What the scripted enemies of {@code level}'s first {@code roundsBefore} rounds are worth on the lanes that come within
     * {@code tower}'s range.
     */
    public static int floorOf(LoadedLevel level, int roundsBefore, Tower tower) {
        return floorOf(worthOfLanes(level, roundsBefore), tower);
    }

    private static int floorOf(Map<PathRuntime, Integer> worths, Tower tower) {
        return worths.entrySet().stream().filter(lane -> touches(tower, lane.getKey().lane().course()))
                .mapToInt(Map.Entry::getValue).sum();
    }

    /** What the scripts of the first {@code rounds} rounds are worth on each lane they were sent down, as it was in its round. */
    private static Map<PathRuntime, Integer> worthOfLanes(LoadedLevel level, int rounds) {
        Map<PathRuntime, Integer> worths = new LinkedHashMap<>();
        for (int round = 0; round < Math.min(rounds, level.waveCount()); round++) {
            List<PathRuntime> lanes = level.lanesAt(round);
            for (Wave wave : level.wavesAt(round)) {
                worths.merge(lanes.get(wave.getPathIndex()), wave.worth(), Integer::sum);
            }
        }
        return worths;
    }

    private static boolean touches(Tower tower, Optional<ArcLengthPath> course) {
        return course.filter(lane -> lane.passesWithin(tower.getX(), tower.getY(), tower.getRangeReal(), 0, lane.totalLength()))
                .isPresent();
    }
}
