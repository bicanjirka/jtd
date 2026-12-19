package td.enemy;

/** What a tower's spell may do with an enemy's walk: take it up and carry it back along its course. */
public interface CarryTaker {

    /**
     * It is taken up after {@code afterTicks} more of its ticks, walking meanwhile, and carried back along its course
     * {@code pixels} at {@code pixelsPerTick}, whatever slows it, never past the start of the piece of its course it is
     * on; Airborne while carried, then it walks on. Nothing, while it is already to be carried or carried.
     */
    void carryBack(int afterTicks, double pixels, double pixelsPerTick);

    /**
     * Its carrier still holds it, as it must on every tick from the one it sent for it: a carry nobody held since its
     * last step, as one whose tower was sold, sets it down where it is.
     */
    void holdUp();

    /** Whether it is to be carried back, or is carried now. */
    boolean isCarried();
}
