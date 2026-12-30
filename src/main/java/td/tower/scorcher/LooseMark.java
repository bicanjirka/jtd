package td.tower.scorcher;

import td.enemy.EnemyMob;
import td.path.Vec2;

import java.util.List;

/** A captive Unchained broke loose, as the board draws it: distances are in pixels, its ticks as of the last one. */
public sealed interface LooseMark {

    /** Where it is now. */
    Vec2 at();

    /** Which captive it is. */
    default Breakout breakout() {
        return switch (this) {
            case Leaving leaving -> leaving.breakout();
            case Hunt _ -> Breakout.DAEMON;
            case Flight _ -> Breakout.DRAGON;
            case Storm _ -> Breakout.YETI;
        };
    }

    /** How many ticks ago it went from its chains. */
    default int ticksAway() {
        return switch (this) {
            case Leaving leaving -> leaving.ticks();
            case Hunt _, Flight _, Storm _ -> LeavingCaptive.AWAY_TICKS + this.ticks();
        };
    }

    /** How many ticks it has been at this: on its way there, or doing there what it was cast for. */
    int ticks();

    /** Whom it burned as it passed, in the order it came to them; nobody for one that stays with whom it burns. */
    default List<Burned> burned() {
        return List.of();
    }

    /**
     * A captive gone from its chains, on its way to where it was cast.
     *
     * @param breakout which captive
     * @param at       where it will begin
     * @param step     how far the way it comes in by takes it a tick, in pixels: none for one that is simply there
     * @param heading  the way it comes in by
     * @param reach    how near its line it will burn, for one that flies in
     * @param ticks    how many ticks it has been on its way
     */
    record Leaving(Breakout breakout, Vec2 at, float step, double heading, float reach, int ticks) implements LooseMark {

        /** The captive {@code breakout} just gone from its chains, which will be there at {@code at} all at once. */
        static Leaving to(Breakout breakout, Vec2 at) {
            return new Leaving(breakout, at, 0f, 0d, 0f, 0);
        }

        /** The captive {@code breakout} just gone from its chains, coming in along {@code heading}, {@code step} a tick. */
        static Leaving along(Breakout breakout, Vec2 at, float step, double heading, float reach) {
            return new Leaving(breakout, at, step, heading, reach, 0);
        }

        /** This captive {@code ticks} after it left its chains. */
        Leaving after(int ticks) {
            return new Leaving(this.breakout, this.at, this.step, this.heading, this.reach, ticks);
        }

        /** How many ticks of its way are left. */
        public int ticksLeft() {
            return LeavingCaptive.AWAY_TICKS - this.ticks;
        }
    }

    /**
     * The Daemon on its prey.
     *
     * @param from    where its prey was a tick ago
     * @param landing how it came onto this prey
     * @param souls   how many souls it has eaten that make it burn hotter
     * @param ticks   how many ticks it has hunted
     */
    record Hunt(Vec2 from, Vec2 at, Landing landing, int souls, int ticks) implements LooseMark {

        /** The Daemon moving {@code from} a tick ago to {@code at} now on its prey, as it broke loose. */
        static Hunt of(Vec2 from, Vec2 at, Landing landing, int souls) {
            return new Hunt(from, at, landing, souls, 0);
        }

        /** This hunt {@code ticks} after it broke loose. */
        Hunt withTicks(int ticks) {
            return new Hunt(this.from, this.at, this.landing, this.souls, ticks);
        }
    }

    /**
     * The Daemon's landing on a prey.
     *
     * @param leaptFrom   where it leapt from; where it landed, for its first prey
     * @param ticks       how many ticks it has been on the prey since
     * @param terrorReach how far round it it Dazed
     */
    record Landing(Vec2 leaptFrom, int ticks, float terrorReach) {
    }

    /**
     * The Yeti in its storm.
     *
     * @param reachBefore how far the storm reached a tick ago
     * @param reach       how far it reaches now
     * @param ticks       how many ticks it has blown
     */
    record Storm(Vec2 at, float reachBefore, float reach, int ticks) implements LooseMark {
    }

    /**
     * The Dragon flying its line.
     *
     * @param from   where it was a tick ago
     * @param reach  how near its line it burns
     * @param burned whom it has burned so far, in the order it came to them
     * @param ticks  how many ticks it has flown
     */
    record Flight(Vec2 from, Vec2 at, double heading, float reach, List<Burned> burned, int ticks) implements LooseMark {

        public Flight {
            burned = List.copyOf(burned);
        }

        /** The Dragon flying {@code from} a tick ago to {@code at} now along {@code heading}, as it broke loose. */
        static Flight of(Vec2 from, Vec2 at, double heading, float reach) {
            return new Flight(from, at, heading, reach, List.of(), 0);
        }

        /** This flight {@code ticks} after it broke loose. */
        Flight withTicks(int ticks) {
            return new Flight(this.from, this.at, this.heading, this.reach, this.burned, ticks);
        }

        /** This flight, having burned {@code burned}. */
        Flight withBurned(List<Burned> burned) {
            return new Flight(this.from, this.at, this.heading, this.reach, burned, this.ticks);
        }
    }

    /**
     * An enemy the Dragon poured into as it passed.
     *
     * @param fuelPerSecond what one second of the flame it was given feeds it that comes to burn it, in points
     * @param atTick        how many ticks the Dragon had flown
     */
    record Burned(EnemyMob enemy, float fuelPerSecond, int atTick) {
    }
}
