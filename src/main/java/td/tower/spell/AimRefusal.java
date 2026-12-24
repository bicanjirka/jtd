package td.tower.spell;

/** Why a spell may not take the unit it is aimed at, as the player reads it beside the unit's name. */
public enum AimRefusal {

    /** No tower can aim at it now. */
    UNSEEN("can't be aimed at"),
    /** Only an enemy near the end of its lane is taken. */
    FAR_FROM_EXIT("too far from its exit"),
    /** Nobody moves it but itself. */
    UNMOVED("can't be moved"),
    /** It is carried already. */
    CARRIED("carried already"),
    /** Another of the same holds it. */
    BOUND("bound already"),
    /** A tower with no attack to hasten. */
    IDLE("doesn't attack");

    private final String words;

    AimRefusal(String words) {
        this.words = words;
    }

    public String words() {
        return this.words;
    }
}
