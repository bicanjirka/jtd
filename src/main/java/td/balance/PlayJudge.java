package td.balance;

import java.util.Arrays;

/**
 * The play check's rules, on a play's record: whether a player showed what it should, whether a play that held the
 * level needed what the level paid, and whether upgrades were bought at their prices.
 */
final class PlayJudge {

    /** Spending under this share on upgrades is a shop whose upgrades lose to another tower. */
    private static final double FEW_UPGRADES = 0.15;
    /** The share of its pay a level may leave the best effort with as its last round starts. */
    private static final double SPARE = 0.05;

    private PlayJudge() {
    }

    /** The round {@code play} first leaked in, 0 for none. */
    static int firstLeak(PlayRecord play) {
        return play.rounds().stream().filter(round -> round.pressure().leaked() > 0)
                .mapToInt(PlayRecord.Round::number).findFirst().orElse(0);
    }

    /** The round {@code play}'s leaks used up the level's lives in, 0 for none. */
    static int lostIn(PlayRecord play) {
        int leaked = 0;
        for (PlayRecord.Round round : play.rounds()) {
            leaked += round.pressure().leaked();
            if (leaked >= play.result().lives()) {
                return round.number();
            }
        }
        return 0;
    }

    /** What {@code play} shows of a player that should {@code expect}. */
    static String verdict(Contestant.Expect expect, PlayRecord play) {
        int leaks = play.result().leaks();
        boolean finished = play.result().roundsCleared() == play.result().roundCount();
        if (expect == Contestant.Expect.CLEARS) {
            if (!finished) {
                return "FAIL: the play ran out of time in round " + (play.result().roundsCleared() + 1);
            }
            return leaks == 0 ? "ok: clears with no leak"
                    : "FAIL: leaks " + leaks + ", first in round " + firstLeak(play);
        }
        if (lostIn(play) > 0) {
            return "ok: loses in round " + lostIn(play);
        }
        return leaks == 0 && finished ? "BREACH: clears with no leak"
                : "WARN: leaks " + leaks + " of " + play.result().lives() + " lives and survives";
    }

    /** The verdict of a player's row: for one that should clear and did with no leak, its slack's as well. */
    static String rowVerdict(Contestant.Expect expect, PlayRecord play) {
        return expect == Contestant.Expect.CLEARS && play.result().leaks() == 0
                ? verdict(expect, play) + "; " + slackVerdict(play)
                : verdict(expect, play);
    }

    /**
     * The share of everything {@code play} had been paid before round {@code round} that sat unspent as the round
     * started: what the level had paid and the rounds so far had not asked for.
     */
    static double idleShare(PlayRecord play, int round) {
        int spent = 0;
        for (PlayRecord.Round one : play.rounds()) {
            spent += one.economy().spent().total();
            if (one.number() == round) {
                int unspent = one.economy().creditsAtStart();
                return unspent / (double) Math.max(1, unspent + spent);
            }
        }
        return 0;
    }

    /**
     * Whether a play that held the level needed what the level paid. What the last round pays buys nothing, so the
     * measure is what sat unspent as the last round started.
     */
    static String slackVerdict(PlayRecord play) {
        PlayRecord.Round last = play.rounds().getLast();
        double idle = idleShare(play, last.number());
        String share = percent(idle) + " of what the level paid before its last round";
        if (idle <= SPARE) {
            return "ok: all but " + share + " is needed";
        }
        return "WARN: " + last.economy().creditsAtStart() + " credits, " + share
                + ", are never needed: the level pays more than it asks";
    }

    /** Whether the best effort spent on upgrades at all, and how its spending moved to them through the level. */
    static String upgradeVerdict(PlayRecord play) {
        int thirds = 3;
        int[] towers = new int[thirds];
        int[] upgrades = new int[thirds];
        for (PlayRecord.Round round : play.rounds()) {
            int third = Math.min(thirds - 1, (round.number() - 1) * thirds / play.result().roundCount());
            towers[third] += round.economy().spent().towers();
            upgrades[third] += round.economy().spent().upgrades();
        }
        int all = Arrays.stream(towers).sum() + Arrays.stream(upgrades).sum();
        double share = Arrays.stream(upgrades).sum() / (double) Math.max(1, all);
        StringBuilder text = new StringBuilder(share == 0 ? "WARN: no upgrade is bought at these prices"
                : share < FEW_UPGRADES ? "WARN: upgrades take only " + percent(share) + " of what is spent"
                : "ok: upgrades take " + percent(share) + " of what is spent");
        text.append("; by third of the level:");
        for (int i = 0; i < thirds; i++) {
            text.append(' ').append(percent(upgrades[i] / (double) Math.max(1, towers[i] + upgrades[i])));
        }
        return text.toString();
    }

    private static String percent(double share) {
        return Math.round(share * 100) + "%";
    }
}
