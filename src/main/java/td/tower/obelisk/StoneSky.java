package td.tower.obelisk;

import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.util.ThreadConfined;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

/**
 * The one sky every Obelisk stands under. However many stones there are, the sun gives an enemy one Toll a day, and
 * each rune answers a strike once. A day is known by the game tick it began on, so a new wave, whose noon starts a new
 * day, starts it over.
 * <p>
 * A strike falls on the tick a rune first looks after an enemy's tally passed a multiple of {@link #TOLLS_PER_STRIKE}:
 * every stone that reaches the enemy on that tick strikes it, each rune once.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class StoneSky {

    /** Every this many Tolls an enemy takes, whatever gives them, a rune strikes it. */
    public static final int TOLLS_PER_STRIKE = 5;

    /** Who the sun gave its Toll on the day it is, in the order it gave it. */
    private final Set<EnemyMob> sunTolled = new LinkedHashSet<>();
    /** What the runes last saw of each enemy's Toll, in the order they first saw it. */
    private final Map<EnemyMob, RuneCount> counts = new LinkedHashMap<>();
    /** Whom each rune struck at the noon it is, in the order it struck them. */
    private final Map<StoneLook, Set<EnemyMob>> knelled = new EnumMap<>(StoneLook.class);
    private OptionalInt day = OptionalInt.empty();
    private OptionalInt lookedOn = OptionalInt.empty();
    private OptionalInt knelledOn = OptionalInt.empty();
    /** Whether the last look found a strike due on anyone. */
    private boolean anyDue;

    /**
     * Whether the sun's Toll for {@code enemy} on the day that began on game tick {@code dayBegan} is still to give,
     * taking it if it is: the first stone to ask gives it, every other that day does not.
     */
    boolean takeSunToll(EnemyMob enemy, int dayBegan) {
        OptionalInt asked = OptionalInt.of(dayBegan);
        if (!asked.equals(this.day)) {
            this.sunTolled.clear();
            this.day = asked;
        }
        return this.sunTolled.add(enemy);
    }

    /**
     * Reads every enemy's Toll tally once at {@code gameTime}, whichever rune asks first: the strikes due on it are
     * the multiples its tally passed since the tick before. An enemy no rune saw on the tick before owes none, so a
     * strike never falls late on a stone that did not reach it then.
     */
    void look(EnemyRegistry enemies, int gameTime) {
        if (this.lookedOn.isPresent() && this.lookedOn.getAsInt() == gameTime) {
            return;
        }
        EnemyMob[] all = enemies.getEnemies();
        boolean due = false;
        for (EnemyMob enemy : all) {
            RuneCount count = this.counts.computeIfAbsent(enemy, RuneCount::of);
            count.see(enemy.tally(EffectKind.TOLL), gameTime);
            due |= count.strikes > 0;
        }
        this.anyDue = due;
        if (this.counts.size() > all.length) {
            this.counts.values().removeIf(count -> count.lookedOn != gameTime);
        }
        this.lookedOn = OptionalInt.of(gameTime);
    }

    /**
     * Whether {@code rune}'s strike on {@code enemy} at the noon of {@code gameTime} is still to give, taking it if it
     * is: the first knelling stone to ask gives it, every other that bears the rune does not.
     */
    boolean takeKnell(EnemyMob enemy, StoneLook rune, int gameTime) {
        OptionalInt asked = OptionalInt.of(gameTime);
        if (!asked.equals(this.knelledOn)) {
            this.knelled.clear();
            this.knelledOn = asked;
        }
        return this.knelled.computeIfAbsent(rune, _ -> new LinkedHashSet<>()).add(enemy);
    }

    /**
     * Whether a strike is due on anyone now, as the last {@link #look} found: most ticks none is, and then no stone need
     * ask of each enemy it reaches.
     */
    boolean anyStrikeDue() {
        return this.anyDue;
    }

    /** How many times {@code rune} strikes {@code enemy} now: the strikes due on it, once for each rune. */
    int strikesFor(EnemyMob enemy, StoneLook rune) {
        RuneCount count = this.counts.get(enemy);
        return count != null && count.strikes > 0 && count.answered.add(rune) ? count.strikes : 0;
    }

    /** What the runes saw of one enemy's Toll: its tally, when, and the strikes due on it then and who answered. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class RuneCount {
        private final Set<StoneLook> answered = EnumSet.noneOf(StoneLook.class);
        private int seen;
        private int lookedOn;
        private int strikes;

        private RuneCount(int seen) {
            this.seen = seen;
        }

        /** First seen with what it has taken so far, so its first look finds nothing due. */
        static RuneCount of(EnemyMob enemy) {
            return new RuneCount(enemy.tally(EffectKind.TOLL));
        }

        void see(int tally, int gameTime) {
            this.strikes = this.lookedOn == gameTime - 1
                    ? tally / TOLLS_PER_STRIKE - this.seen / TOLLS_PER_STRIKE : 0;
            this.seen = tally;
            this.lookedOn = gameTime;
            this.answered.clear();
        }
    }
}
