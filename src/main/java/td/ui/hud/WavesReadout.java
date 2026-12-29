package td.ui.hud;

import td.enemy.EnemyDefinition;
import td.enemy.Rank;
import td.level.LevelOutcome;
import td.ui.render.SheetLine;
import td.wave.Wave;
import td.wave.WaveProgress;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * What the Waves panel says. Pure.
 *
 * @param shown    the round to prepare for: the next one, or the last one once it is sent; empty with no level
 * @param playing  the round in play, while one is
 * @param sendable whether the player may send the shown round now
 */
record WavesReadout(Optional<Round> shown, Optional<Round> playing, boolean sendable) {

    /**
     * One round, and what the panel says of it.
     *
     * @param strip how the level's rounds stand
     * @param index its place among them, from 0
     * @param when  whether it is on or still to come, unless it is the last
     * @param waves what it sends, one wave per path
     */
    record Round(RoundStrip strip, int index, String when, List<Wave> waves) {

        Round {
            waves = List.copyOf(waves);
        }

        /** From 1. */
        int number() {
            return this.index + 1;
        }

        String title() {
            return (this.number() == this.strip.count() ? "Final" : this.when) + ": Round " + this.number();
        }

        /** Out of how many. */
        String suffix() {
            return "/" + this.strip.count();
        }

        /** The names of the Bosses it sends; empty for none. */
        String bosses() {
            return this.waves.stream()
                    .flatMap(wave -> wave.enemySet().stream().filter(enemy -> wave.rankFor(enemy) == Rank.BOSS))
                    .map(EnemyDefinition::displayName).distinct().collect(Collectors.joining(" & "));
        }

        /** What it pays, to mark beside its title; empty for nothing. */
        String pay() {
            return RoundPayText.mark(this.strip.summaryAt(this.index).pay(), this.strip.stateAt(this.index));
        }

        /** What hovering that mark says. */
        List<SheetLine> payLines() {
            return RoundPayText.lines(this.strip.summaryAt(this.index).pay(), this.strip.stateAt(this.index));
        }
    }

    static WavesReadout of(WaveProgress progress, boolean waveReady, LevelOutcome outcome, RoundActs acts) {
        RoundStrip strip = RoundStrip.of(progress, waveReady, outcome, acts);
        boolean playing = !outcome.isOver() && !waveReady && progress.index() > 0;
        Optional<Round> sent = progress.index() > 0
                ? Optional.of(new Round(strip, progress.index() - 1, "Now", progress.current()))
                : Optional.empty();
        Optional<Round> next = progress.hasNextWave()
                ? Optional.of(new Round(strip, progress.index(), "Next", progress.next()))
                : Optional.empty();
        return new WavesReadout(next.or(() -> sent), sent.filter(_ -> playing),
                isSendable(progress, waveReady, outcome));
    }

    /** Whether a round waits for the player to send it. */
    static boolean isSendable(WaveProgress progress, boolean waveReady, LevelOutcome outcome) {
        return !outcome.isOver() && waveReady && progress.hasNextWave();
    }

    /** Round {@code index}, from 0, while it is the one in play or the one to prepare for; empty for any other. */
    Optional<Round> at(int index) {
        return this.playing.filter(round -> round.index() == index).or(() -> this.shown.filter(round -> round.index() == index));
    }

    /** What the panel says of the round in play with {@code alive} enemies left; empty while none is. */
    String left(int alive) {
        return this.playing.map(round -> "Round " + round.number() + ": " + alive + " left").orElse("");
    }
}
