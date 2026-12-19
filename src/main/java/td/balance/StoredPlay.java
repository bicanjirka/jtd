package td.balance;

import td.level.LevelDefinition;
import td.save.GameSave;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The best player's play of a level as the play check stored it: what it did, and the seed it did it on. Replayed
 * round by round, as it was played: against the same game it repeats itself, and against a changed one it shows what the
 * same purchases are worth now.
 */
record StoredPlay(LevelDefinition level, long seed, List<PlayRecord.TimedAction> script) {

    StoredPlay {
        script = List.copyOf(script);
    }

    /** The sheet {@code level}'s play is stored in, one a level, so that checking another keeps it. */
    static String sheet(LevelDefinition level) {
        return "play-script-" + level.name().toLowerCase(Locale.ROOT).replaceAll("[^a-z]+", "-");
    }

    /** {@code level}'s stored play, or none where none is stored in the words of today. */
    static Optional<StoredPlay> of(LevelDefinition level) {
        List<List<String>> stored = ReportPage.stored(sheet(level));
        if (stored.isEmpty()) {
            return Optional.empty();
        }
        if (!stored.getFirst().equals(PlayPage.SCRIPT_HEADER)) {
            ReportPage.say(sheet(level) + ".tsv is from before it kept the seed of its play");
            return Optional.empty();
        }
        List<List<String>> rows = stored.stream().filter(row -> row.getFirst().equals(Contestant.BEST)).toList();
        int actionFrom = PlayPage.SCRIPT_HEADER.indexOf("round");
        // A play that bought nothing has no row to say its seed, and any seed replays its purchases.
        long seed = rows.stream().mapToLong(row -> Long.parseLong(row.get(PlayPage.SCRIPT_HEADER.indexOf("seed"))))
                .findFirst().orElse(1);
        return Optional.of(new StoredPlay(level, seed, rows.stream()
                .map(row -> PlayRecord.TimedAction.parse(String.join(" ", row.subList(actionFrom, row.size())))).toList()));
    }

    /** What it did for round {@code round} and in it. */
    List<PlayRecord.TimedAction> in(int round) {
        return this.script.stream().filter(action -> action.round() == round).toList();
    }

    /** It played again up to the end of round {@code last}, or to the round that does not end in time. */
    List<LevelPlay.Segment> replayedThrough(int last) {
        BoardSurvey survey = BoardSurvey.of(this.level);
        List<LevelPlay.Segment> chain = new ArrayList<>();
        Optional<GameSave> game = Optional.empty();
        for (int round = 1; round <= last && (round == 1 || game.isPresent()); round++) {
            LevelPlay.Segment played = LevelPlay.playRound(survey, ScriptedPlayer.spec(Contestant.BEST, this.in(round)),
                    this.seed, LevelPlay.Pacing.standard(), game, round);
            chain.add(played);
            game = played.after();
        }
        return chain;
    }
}
