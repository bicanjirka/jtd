package td.enemy;

/** What a fired ability brings onto the board out of its caster, or takes off it again. */
public interface BirthActions {

    /** Brings onto the board what {@code birth} names. */
    void bringForth(BirthAction birth);

    /** Fells every mob this one called that still lives. */
    void fellCalled();
}
