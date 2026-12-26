package td.sound.listen;

/**
 * A moment that the fight of every boss has, by which its own sound is looked up.
 *
 * @param phase which later phase begins, by its number, the one a fight begins with being 0; 0 for the other moments
 */
record BossMoment(Kind kind, int phase) {

    static final BossMoment APPROACH = new BossMoment(Kind.APPROACH, 0);
    static final BossMoment ARRIVAL = new BossMoment(Kind.ARRIVAL, 0);
    static final BossMoment END = new BossMoment(Kind.END, 0);

    static BossMoment phase(int number) {
        return new BossMoment(Kind.PHASE, number);
    }

    enum Kind {
        APPROACH, ARRIVAL, PHASE, END
    }
}
