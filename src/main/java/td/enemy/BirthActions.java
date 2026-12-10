package td.enemy;

/** What a fired ability brings onto the board out of its caster. */
public interface BirthActions {

    /** Brings onto the board what {@code birth} names. */
    void bringForth(BirthAction birth);
}
