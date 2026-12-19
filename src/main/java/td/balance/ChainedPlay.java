package td.balance;

import td.level.LevelDefinition;
import td.save.GameSave;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * A contestant's play of a level taken round by round, each round from the game the one before it left, put together
 * as one play. A round is played once under each policy and the play goes on from the one that leaked less, or with
 * as few leaks kept more credits: as a person who saved before the round would. A player that should clear also goes
 * back: when no way of playing a round holds it, the round before is taken the other way, and so on back, while the
 * budget of rounds replayed lasts.
 */
final class ChainedPlay {

    /** Rounds the best effort may play in all while it looks for a play with no leak, the level's own included. */
    private static final int BACKTRACK_ROUNDS = 80;

    private ChainedPlay() {
    }

    /** {@code contestant}'s play of the level {@code survey} is of, from {@code seed}. */
    static PlayRecord of(BoardSurvey survey, Contestant contestant, long seed) {
        int count = survey.level().rounds().size();
        List<LevelPlay.Segment> chain = List.of();
        if (contestant.expect() == Contestant.Expect.CLEARS) {
            chain = clean(survey, contestant, seed, 1, Optional.empty(), new int[]{BACKTRACK_ROUNDS}).orElse(List.of());
        }
        if (chain.isEmpty()) {
            List<LevelPlay.Segment> played = new ArrayList<>();
            Optional<GameSave> from = Optional.empty();
            for (int round = 1; round <= count && (round == 1 || from.isPresent()); round++) {
                LevelPlay.Segment segment = ways(survey, contestant, seed, from, round).getFirst();
                played.add(segment);
                from = segment.after();
            }
            chain = played;
        }
        return joined(survey.level(), contestant.name(), seed, chain);
    }

    /** {@code chain}, the rounds {@code player} played of {@code level} one after another, as one play. */
    static PlayRecord joined(LevelDefinition level, String player, long seed, List<LevelPlay.Segment> chain) {
        List<PlayRecord.Round> rounds = new ArrayList<>();
        List<PlayRecord.EnemyEnd> ends = new ArrayList<>();
        List<PlayRecord.TimedAction> actions = new ArrayList<>();
        for (LevelPlay.Segment segment : chain) {
            rounds.addAll(segment.record().rounds());
            ends.addAll(segment.record().ends());
            actions.addAll(segment.record().actions());
        }
        PlayRecord last = chain.getLast().record();
        int leaks = rounds.stream().mapToInt(round -> round.pressure().leaked()).sum();
        return new PlayRecord(new PlayRecord.Play(level.name(), seed, player),
                new PlayRecord.Result(level.startingLives(), leaks, rounds.size(), level.rounds().size()), rounds,
                new PlayRecord.Log(ends, actions, last.towers()));
    }

    /** Round {@code round} from {@code from}, played once under each policy, the better way first. */
    private static List<LevelPlay.Segment> ways(BoardSurvey survey, Contestant contestant, long seed,
                                                Optional<GameSave> from, int round) {
        List<LevelPlay.Segment> ways = new ArrayList<>();
        for (SearchingPlayer.Policy policy : SearchingPlayer.Policy.values()) {
            long started = System.nanoTime();
            LevelPlay.Segment way = LevelPlay.playRound(survey,
                    SearchingPlayer.spec(contestant.name(), contestant.limits(), policy),
                    seed, LevelPlay.Pacing.standard(), from, round);
            ways.add(way);
            ReportPage.progress(String.format(Locale.ROOT, "%s, round %d of %d, %s: %s (%.0f s)", contestant.name(), round,
                    survey.level().rounds().size(), policy.name().toLowerCase(Locale.ROOT).replace('_', ' '),
                    way.isFinished() ? way.record().result().leaks() + " leaks" : "given up, lost or out of time",
                    (System.nanoTime() - started) / 1e9));
        }
        ways.sort((one, other) -> isBetter(one, other) ? -1 : isBetter(other, one) ? 1 : 0);
        return ways;
    }

    /**
     * A play from round {@code round} on that leaks nowhere, if one is found before {@code budget} runs out: each
     * round played is one off it. A way that leaks is not followed.
     */
    private static Optional<List<LevelPlay.Segment>> clean(BoardSurvey survey, Contestant contestant, long seed,
                                                           int round, Optional<GameSave> from, int[] budget) {
        int count = survey.level().rounds().size();
        if (budget[0]-- <= 0) {
            return Optional.empty();
        }
        ReportPage.progress(contestant.name() + " looks for a play with no leak from round " + round + " on, "
                + budget[0] + " more rounds to try after it");
        for (LevelPlay.Segment way : ways(survey, contestant, seed, from, round)) {
            if (!way.isFinished() || way.record().result().leaks() > 0) {
                continue;
            }
            if (round == count) {
                return Optional.of(List.of(way));
            }
            Optional<List<LevelPlay.Segment>> chain = clean(survey, contestant, seed, round + 1, way.after(), budget)
                    .map(rest -> {
                        List<LevelPlay.Segment> whole = new ArrayList<>(List.of(way));
                        whole.addAll(rest);
                        return whole;
                    });
            if (chain.isPresent()) {
                return chain;
            }
        }
        return Optional.empty();
    }

    /**
     * Whether {@code one} left its round better than {@code other}: a round played out beats one that ran out of
     * time, then fewer leaks, then more credits.
     */
    private static boolean isBetter(LevelPlay.Segment one, LevelPlay.Segment other) {
        if (one.isFinished() != other.isFinished()) {
            return one.isFinished();
        }
        if (!one.isFinished()) {
            return false;
        }
        int leaks = one.record().result().leaks();
        int otherLeaks = other.record().result().leaks();
        return leaks < otherLeaks || (leaks == otherLeaks && credits(one) > credits(other));
    }

    private static int credits(LevelPlay.Segment segment) {
        PlayRecord.Round round = segment.record().rounds().getLast();
        return round.economy().creditsAtStart() + round.economy().income().total();
    }
}
