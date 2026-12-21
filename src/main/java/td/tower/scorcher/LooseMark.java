package td.tower.scorcher;

import td.path.Vec2;

/** A captive Unchained broke loose, as the board draws it: distances are in pixels, its ticks as of the last one. */
public sealed interface LooseMark {

    /** Where it is now. */
    Vec2 at();

    /** How many ticks ago it broke loose. */
    int ticks();

    /**
     * The Daemon's head on its prey.
     *
     * @param from    where its prey was a tick ago
     * @param landing how it came onto this prey
     * @param souls   how many souls it has eaten that make it burn hotter
     * @param ticks   how many ticks it has hunted
     */
    record Hunt(Vec2 from, Vec2 at, Landing landing, int souls, int ticks) implements LooseMark {

        /** The head moving {@code from} a tick ago to {@code at} now on its prey, as it broke loose. */
        static Hunt of(Vec2 from, Vec2 at, Landing landing, int souls) {
            return new Hunt(from, at, landing, souls, 0);
        }

        /** This hunt {@code ticks} after it broke loose. */
        Hunt withTicks(int ticks) {
            return new Hunt(this.from, this.at, this.landing, this.souls, ticks);
        }
    }

    /**
     * The head's landing on a prey.
     *
     * @param leaptFrom   where it leapt from; where it landed for its first prey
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
     * @param from  where it was a tick ago
     * @param reach how near its line it burns
     * @param ticks how many ticks it has flown
     */
    record Flight(Vec2 from, Vec2 at, double heading, float reach, int ticks) implements LooseMark {

        /** The Dragon flying {@code from} a tick ago to {@code at} now along {@code heading}, as it broke loose. */
        static Flight of(Vec2 from, Vec2 at, double heading, float reach) {
            return new Flight(from, at, heading, reach, 0);
        }

        /** This flight {@code ticks} after it broke loose. */
        Flight withTicks(int ticks) {
            return new Flight(this.from, this.at, this.heading, this.reach, ticks);
        }
    }
}
