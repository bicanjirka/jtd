package td.enemy;

/** A trait, ability or trigger that waits for a phase of its boss's fight, the first being 0. */
interface PhaseBound {

    /** The last phase it names, which the fight must come to. */
    int namedPhase();
}
