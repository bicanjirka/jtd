package td.tower.spell;

/** Why a spell may not take the unit it is aimed at, as the player reads it beside the unit's name. */
public enum AimRefusal {

    /** No tower can aim at it now. */
    UNSEEN("can't be aimed at"),
    /** Nobody moves it but itself. */
    UNMOVED("can't be moved"),
    /** Eagles took it before, or carry it now. */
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
