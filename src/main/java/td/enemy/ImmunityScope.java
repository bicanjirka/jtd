package td.enemy;

/**
 * When a trait keeps an effect kind from taking hold.
 *
 * @param phases        the phases of the enemy's fight it does in
 * @param whileShielded whether it does only while a shield holds on the enemy
 * @param drive         whether it does only while a rule of its fight drives the enemy on, or only while none does
 */
public record ImmunityScope(PhaseSpan phases, boolean whileShielded, Drive drive) {

    static final ImmunityScope ALWAYS = new ImmunityScope(PhaseSpan.all(), false, Drive.EITHER);
    static final ImmunityScope WHILE_SHIELDED = new ImmunityScope(PhaseSpan.all(), true, Drive.EITHER);
    static final ImmunityScope WHILE_SPURRED = new ImmunityScope(PhaseSpan.all(), false, Drive.SPURRED);
    static final ImmunityScope UNLESS_SPURRED = new ImmunityScope(PhaseSpan.all(), false, Drive.UNSPURRED);

    /** Whether being driven on by a rule of its fight decides it. */
    public enum Drive {
        EITHER, SPURRED, UNSPURRED
    }

    /** The same, but in {@code span} of the fight alone. */
    ImmunityScope in(PhaseSpan span) {
        return new ImmunityScope(span, this.whileShielded, this.drive);
    }

    boolean holds(boolean shielded, boolean spurred, int phase) {
        boolean driven = switch (this.drive) {
            case EITHER -> true;
            case SPURRED -> spurred;
            case UNSPURRED -> !spurred;
        };
        return this.phases.holds(phase) && (shielded || !this.whileShielded) && driven;
    }
}
