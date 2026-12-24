package td.tower.obelisk;

import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.TallyKeeper;
import td.util.ThreadConfined;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

/**
 * The one sky every Obelisk stands under. However many stones there are, the sun gives an enemy one Toll a day and the
 * moon one, each rune answers a strike once, and Yesterday puts an enemy back once on its backward day. A day is known by the
 * game tick it began on, and what the sky remembers ends with the wave.
 * <p>
 * A strike falls on the tick a rune first looks after an enemy's tally passed a multiple of {@link #TOLLS_PER_STRIKE}:
 * every stone that reaches the enemy on that tick strikes it, each rune once.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class StoneSky {

    /** Every this many Tolls an enemy takes, whatever gives them, a rune strikes it. */
    public static final int TOLLS_PER_STRIKE = 5;

    /** Who the sun and who the moon gave its Toll on the day it is, in the order each gave it. */
    private final Set<EnemyMob> sunTolled = new LinkedHashSet<>();
    private final Set<EnemyMob> moonTolled = new LinkedHashSet<>();
    /** Whom Yesterday put back on the last backward day, in the order it did. */
    private final Set<EnemyMob> putBack = new LinkedHashSet<>();
    /** What the runes last saw of each enemy's Toll, in the order they first saw it. */
    private final Map<EnemyMob, RuneCount> counts = new LinkedHashMap<>();
    /** Whom each rune struck at the noon it is, in the order it struck them. */
    private final Map<StoneLook, Set<EnemyMob>> knelled = new EnumMap<>(StoneLook.class);
    /** Toll a Menhir gave each enemy since the last look, which earns no bar; a lookup, never walked. */
    private final Map<EnemyMob, Integer> unearned = new IdentityHashMap<>();
    private OptionalInt day = OptionalInt.empty();
    private OptionalInt backwardDay = OptionalInt.empty();
    private OptionalInt lookedOn = OptionalInt.empty();
    private OptionalInt knelledOn = OptionalInt.empty();
    /** Whether the last look found a strike due on anyone. */
    private boolean anyDue;

    /**
     * Whether the sun's Toll for {@code enemy} on the day that began on game tick {@code dayBegan} is still to give,
     * taking it if it is: the first stone to ask gives it, every other that day does not.
     */
    boolean takeSunToll(EnemyMob enemy, int dayBegan) {
        this.turnTo(dayBegan);
        return this.sunTolled.add(enemy);
    }

    /** As {@link #takeSunToll}, for the moon's Toll, which the sun's leaves to give. */
    boolean takeMoonToll(EnemyMob enemy, int dayBegan) {
        this.turnTo(dayBegan);
        return this.moonTolled.add(enemy);
    }

    private void turnTo(int dayBegan) {
        OptionalInt asked = OptionalInt.of(dayBegan);
        if (!asked.equals(this.day)) {
            this.sunTolled.clear();
            this.moonTolled.clear();
            this.day = asked;
        }
    }

    /**
     * Whether Yesterday is still to put {@code enemy} back on the backward day that began on game tick {@code dayBegan},
     * taking it if it is: the first stone whose shadow passes it does, every other that day does not.
     */
    boolean takeYesterday(EnemyMob enemy, int dayBegan) {
        OptionalInt asked = OptionalInt.of(dayBegan);
        if (!asked.equals(this.backwardDay)) {
            this.putBack.clear();
            this.backwardDay = asked;
        }
        return this.putBack.add(enemy);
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
            count.see(enemy.tally(EffectKind.TOLL), this.unearned.isEmpty() ? 0 : this.unearned.getOrDefault(enemy, 0),
                    gameTime);
            due |= count.strikes > 0;
        }
        this.unearned.clear();
        this.anyDue = due;
        if (this.counts.size() > all.length) {
            this.counts.values().removeIf(count -> count.lookedOn != gameTime);
        }
        this.lookedOn = OptionalInt.of(gameTime);
    }

    /**
     * {@code tolls} of {@code enemy}'s Toll came from a Menhir: the next look counts them toward the runes' strikes, as
     * any Toll, but leaves them out of the rise a bar earns by, so a stone never pays for the next.
     */
    void unearned(EnemyMob enemy, int tolls) {
        if (tolls > 0) {
            this.unearned.merge(enemy, tolls, Integer::sum);
        }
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

    /** The wave is over: the sky remembers nobody, and the next wave's first day starts it over. */
    void endWave() {
        this.sunTolled.clear();
        this.moonTolled.clear();
        this.putBack.clear();
        this.counts.clear();
        this.knelled.clear();
        this.unearned.clear();
        this.day = OptionalInt.empty();
        this.backwardDay = OptionalInt.empty();
        this.lookedOn = OptionalInt.empty();
        this.knelledOn = OptionalInt.empty();
        this.anyDue = false;
    }

    /**
     * How much Toll {@code enemy}'s tally rose between the tick before the last {@link #look} and it; none for one
     * that look saw first.
     */
    int riseOf(EnemyMob enemy) {
        RuneCount count = this.counts.get(enemy);
        return count != null && this.lookedOn.equals(OptionalInt.of(count.lookedOn)) ? count.rose : 0;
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
        private int rose;

        private RuneCount(int seen) {
            this.seen = seen;
        }

        /** First seen with what it has taken so far, so its first look finds nothing due. */
        static RuneCount of(TallyKeeper enemy) {
            return new RuneCount(enemy.tally(EffectKind.TOLL));
        }

        void see(int tally, int unearned, int gameTime) {
            boolean seenBefore = this.lookedOn == gameTime - 1;
            this.strikes = seenBefore ? tally / TOLLS_PER_STRIKE - this.seen / TOLLS_PER_STRIKE : 0;
            this.rose = seenBefore ? Math.max(0, tally - this.seen - unearned) : 0;
            this.seen = tally;
            this.lookedOn = gameTime;
            this.answered.clear();
        }
    }
}
