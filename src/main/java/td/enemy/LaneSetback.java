package td.enemy;

/** An enemy as what puts it back along its lane, for a while it has walked: it never comes forward by it. */
public interface LaneSetback {

    /**
     * Takes it back to where it stood {@code ticks} live ticks ago, held on the piece of its course it is on and on the
     * board, with no interpolation from where it was; never forward, though time turned back since may have left it
     * behind where it stood then.
     */
    void setBack(int ticks);
}
