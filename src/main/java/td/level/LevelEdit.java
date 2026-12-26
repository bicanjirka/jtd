package td.level;

import td.wave.RoundDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** A change of one thing a level's wave file holds. */
public sealed interface LevelEdit {

    /** What is changed, in words: two edits of one thing say the same. */
    String what();

    /** What it is changed to, for a reader who is to type it again: a line for each field. */
    String typed();

    /** {@code level} with the change made. */
    LevelDefinition in(LevelDefinition level);

    /** Why {@code level} can't have it so, whatever its scripts say. */
    Optional<String> fault(LevelDefinition level);

    /** Writes it to the file of {@code from}, the level it began from; refused if the file says otherwise of it by now. */
    LevelWaveFiles.Written write(LevelWaveFiles files, LevelDefinition from);

    /** Round {@code round}, counted from 1, is {@code to}. */
    record OfRound(int round, RoundDefinition to) implements LevelEdit {
        @Override
        public String what() {
            return "round " + this.round;
        }

        @Override
        public String typed() {
            Stream<String> scripts = this.to.lanes().size() == 1 ? this.to.lanes().stream()
                    : IntStream.range(0, this.to.lanes().size()).mapToObj(lane -> "Lane " + (lane + 1) + ": " + this.to.lane(lane));
            return Stream.concat(scripts, this.to.pays().map(credits -> "Round should pay " + credits).stream())
                    .collect(Collectors.joining("\n"));
        }

        @Override
        public LevelDefinition in(LevelDefinition level) {
            List<RoundDefinition> rounds = new ArrayList<>(level.rounds());
            rounds.set(this.round - 1, this.to);
            return level.withRounds(rounds);
        }

        @Override
        public Optional<String> fault(LevelDefinition level) {
            boolean last = this.round == level.rounds().size();
            return this.to.pays().filter(_ -> last).map(_ -> "the last round pays nothing, so it takes no number");
        }

        @Override
        public LevelWaveFiles.Written write(LevelWaveFiles files, LevelDefinition from) {
            return files.writeRound(from.name(), this.round, from.rounds().get(this.round - 1), this.to);
        }
    }

    /** The level starts with {@code to} credits. */
    record OfCredits(int to) implements LevelEdit {
        @Override
        public String what() {
            return "the number of starting credits";
        }

        @Override
        public String typed() {
            return Integer.toString(this.to);
        }

        @Override
        public LevelDefinition in(LevelDefinition level) {
            return level.withStartingCredits(this.to);
        }

        @Override
        public Optional<String> fault(LevelDefinition level) {
            return Optional.of("a level starts with 0 to " + RoundDefinition.MOST_PAY + " credits")
                    .filter(_ -> this.to < 0 || this.to > RoundDefinition.MOST_PAY);
        }

        @Override
        public LevelWaveFiles.Written write(LevelWaveFiles files, LevelDefinition from) {
            return files.writeStartingCredits(from.name(), from.startingCredits(), this.to);
        }
    }
}
