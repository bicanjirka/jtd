package td.save;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What was measured of a level's rounds, by round from 1: how each was last sent, and how it went when it was last
 * played to its end.
 */
public record RoundLog(Map<Integer, Sent> sent, Map<Integer, Played> played) {

    private static final RoundLog NONE = new RoundLog(Map.of(), Map.of());

    public RoundLog {
        sent = Map.copyOf(sent);
        played = Map.copyOf(played);
    }

    /**
     * How a round was sent, or how the break before it was left.
     *
     * @param basis   what the starting credits and the rounds before it were then, as a hash
     * @param unspent the cash left
     */
    public record Sent(String basis, int unspent) {
    }

    /**
     * How a round went that was cleared or lost.
     *
     * @param basis     what the starting credits and the rounds up to and with it were then, as a hash
     * @param round     what it was itself, as a hash
     * @param closest   for each lane, how far along it the furthest enemy came, in thousandths
     * @param killsPaid the credits its kills paid
     * @param bonusPaid the credits it paid for no leak
     */
    public record Played(String basis, String round, List<Integer> closest, int leaks, int killsPaid, int bonusPaid) {

        public Played {
            closest = List.copyOf(closest);
        }

        /** A round nothing leaked in and that paid nothing. */
        public static Played of(String basis, String round, List<Integer> closest) {
            return new Played(basis, round, closest, 0, 0, 0);
        }

        public Played withLeaks(int leaks) {
            return new Played(this.basis, this.round, this.closest, leaks, this.killsPaid, this.bonusPaid);
        }

        public Played withPaid(int byKills, int asBonus) {
            return new Played(this.basis, this.round, this.closest, this.leaks, byKills, asBonus);
        }
    }

    /** Nothing measured yet. */
    public static RoundLog none() {
        return NONE;
    }

    public Optional<Sent> sentOf(int round) {
        return Optional.ofNullable(this.sent.get(round));
    }

    public Optional<Played> playedOf(int round) {
        return Optional.ofNullable(this.played.get(round));
    }

    public RoundLog withSent(int round, Sent how) {
        Map<Integer, Sent> all = new HashMap<>(this.sent);
        all.put(round, how);
        return new RoundLog(all, this.played);
    }

    /** This with nothing said of how round {@code round} was sent. */
    public RoundLog withoutSent(int round) {
        Map<Integer, Sent> all = new HashMap<>(this.sent);
        all.remove(round);
        return new RoundLog(all, this.played);
    }

    public RoundLog withPlayed(int round, Played how) {
        Map<Integer, Played> all = new HashMap<>(this.played);
        all.put(round, how);
        return new RoundLog(this.sent, all);
    }
}
