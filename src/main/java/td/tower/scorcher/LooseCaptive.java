package td.tower.scorcher;

/** One captive Unchained broke loose: what it does each tick until its time is over, and how it shows. */
interface LooseCaptive {

    /** One tick loose; whether its time is over. */
    boolean act();

    /** Where it is now and how it shows. */
    LooseMark mark();
}
