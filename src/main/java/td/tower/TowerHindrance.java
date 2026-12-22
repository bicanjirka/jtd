package td.tower;

/** How enemies hinder a tower now: whether they do, how hard, and in which of the two ways. */
public interface TowerHindrance {

    /** Whether an enemy's disruption weakens this tower right now. */
    boolean isDisrupted();

    /** How hard enemies disrupt it now, from 0 (not at all) to 1; what a look scales by, not a verdict. */
    float disruptionStrength();

    /** Whether a jam over it slows its fire or shortens its reach now. */
    boolean isJammed();

    /** Whether blinding over it makes its hits miss now. */
    boolean isBlinded();
}
