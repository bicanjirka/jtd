package td;

import td.tower.Tower;
import td.tower.TowerTally;
import td.util.ThreadConfined;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.CRC32;

/**
 * Whether two runs of the harness played the same game: one short figure of how every play of a pass ended. A change
 * that only makes the game faster leaves it as it was.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class GameProof {

    private final CRC32 pass = new CRC32();
    private final List<Long> passes = new ArrayList<>();

    /** Takes in how a play came out after {@code ticks}: the economy, who got through, and what each tower did. */
    void endPlay(GameEngine engine, int ticks) {
        this.add(ticks + " ticks, " + engine.getGameWorld().economy().state() + ", "
                + engine.getGameWorld().enemies().entries() + " entered, " + engine.getGameWorld().enemies().leaks() + " leaked");
        for (Tower tower : engine.getTowers()) {
            // Not the whole record: it holds a set, whose order is another in every run of Java.
            this.add(factOf(tower.record().tally()));
        }
    }

    /**
     * What {@code tally} says, in the words of the tallies from before any bar was kept, so a game without a kept bar
     * proves the same as it did then; the kept charges after them.
     */
    private static String factOf(TowerTally tally) {
        String fact = "TowerTally[xp=" + tally.xp() + ", damageDealt=" + tally.damageDealt() + ", kills="
                + tally.kills() + ", xpCarried=" + tally.xpCarried() + "]";
        return tally.charges().isEmpty() ? fact : fact + " charges=" + tally.charges();
    }

    void endPass() {
        this.passes.add(this.pass.getValue());
        this.pass.reset();
    }

    /** What the passes ended came to, every one of which plays the same game. */
    String describe() {
        return this.passes.stream().distinct().count() == 1
                ? String.format(Locale.ROOT, "Game: %08x", this.passes.getFirst())
                : "Game: differs between passes, so this run proves nothing about the game";
    }

    private void add(String fact) {
        this.pass.update(fact.getBytes(StandardCharsets.UTF_8));
    }
}
