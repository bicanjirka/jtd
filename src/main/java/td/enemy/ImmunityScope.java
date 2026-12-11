package td.enemy;

/**
 * When a trait keeps an effect kind from taking hold.
 *
 * @param phases        the phases of the enemy's fight it does in
 * @param whileShielded whether it does only while a shield holds on the enemy
 */
public record ImmunityScope(PhaseSpan phases, boolean whileShielded) {

    static final ImmunityScope ALWAYS = new ImmunityScope(PhaseSpan.all(), false);
    static final ImmunityScope WHILE_SHIELDED = new ImmunityScope(PhaseSpan.all(), true);

    /** The same, but in {@code span} of the fight alone. */
    ImmunityScope in(PhaseSpan span) {
        return new ImmunityScope(span, this.whileShielded);
    }

    boolean holds(boolean shielded, int phase) {
        return this.phases.holds(phase) && (shielded || !this.whileShielded);
    }
}
