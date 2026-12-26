package td.dev;

import java.util.List;

/**
 * How a round went so far, or in all once it is over.
 *
 * @param sent    how many waves had started with it, in every level played: what tells one play of a round from the next
 * @param round   its number, from 1
 * @param kills   enemies killed, those the fight brought too
 * @param leaks   enemies that reached the end of their lane
 * @param paid    the credits its kills paid; what it pays for clearing with no leak is apart
 * @param closest for each lane, how far along it the furthest enemy came, from 0 to 1, which a leak is
 * @param over    whether no more of it counts: it was cleared, the level was decided or the board was cleared of it
 */
public record LiveRound(long sent, int round, int kills, int leaks, int paid, List<Float> closest, boolean over) {

    private static final LiveRound NONE = new LiveRound(0, 0, 0, 0, 0, List.of(), true);

    public LiveRound {
        closest = List.copyOf(closest);
    }

    /** No round yet: over, on no lanes, and sent before any. */
    public static LiveRound none() {
        return NONE;
    }
}
