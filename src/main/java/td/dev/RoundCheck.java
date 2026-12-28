package td.dev;

import td.dev.WaveSheet.Note;
import td.wave.RoundDefinition;
import td.wave.Wave;
import td.wave.WaveContent;
import td.wave.WaveScript;
import td.wave.WaveScript.Fault;
import td.world.GameWorld;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * A round as it is being typed: what each lane would send or what is wrong with its script, and how what the round pays
 * splits up.
 *
 * @param split empty while a script is at fault, since what the round is worth is not known then
 */
public record RoundCheck(List<Lane> lanes, Optional<RoundSplit> split) {

    private static final Fault BLANK = new Fault("Empty: write e for a lane that sends nothing",
            "Empty: write e for a lane that sends nothing", 0, 0);

    public RoundCheck {
        lanes = List.copyOf(lanes);
    }

    /** One lane's script: what it sends, or what is wrong with it. */
    public record Lane(Optional<Wave> wave, Optional<Fault> fault) {
    }

    /** {@code typed} as round {@code round}, counted from 1, of the level in play. */
    static RoundCheck of(GameWorld world, int round, RoundDefinition typed) {
        LoadedLevel level = world.level();
        List<PathRuntime> played = level.lanesAt(round - 1);
        List<Lane> lanes = new ArrayList<>();
        int worth = 0;
        for (int lane = 0; lane < typed.lanes().size(); lane++) {
            WaveScript.Read read = read(typed.lane(lane), level);
            worth += read.content().map(WaveContent::bounty).orElse(0);
            int path = lane;
            lanes.add(new Lane(read.content().map(content -> new Wave(world, content, path)
                    .withPath(path, played.get(path).pace())), read.fault()));
        }
        boolean faulty = lanes.stream().anyMatch(lane -> lane.fault().isPresent());
        RoundSplit split = round == level.waveCount() ? RoundSplit.ofLast(worth) : RoundSplit.of(typed.pays(), worth);
        return new RoundCheck(lanes, faulty ? Optional.empty() : Optional.of(split));
    }

    private static WaveScript.Read read(String script, LoadedLevel level) {
        return script.isBlank() ? new WaveScript.Read(Optional.empty(), Optional.of(BLANK)) : WaveScript.read(script, level.catalog());
    }

    /** What is wrong with the first lane at fault, naming the lane where there are more than one. */
    public Optional<Note> problem() {
        return IntStream.range(0, this.lanes.size()).boxed().flatMap(lane -> this.lanes.get(lane).fault().stream().map(fault -> {
            String where = this.lanes.size() == 1 ? "" : "Lane " + (lane + 1) + ": ";
            return Note.problem(where + fault.problem(), where + fault.whole());
        })).findFirst();
    }
}
