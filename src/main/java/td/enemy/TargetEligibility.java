package td.enemy;

/** Whether an enemy may be touched or aimed at, and whether it asks to be aimed at first. */
public interface TargetEligibility {

    /** Spawned, on the board and alive: anything an area effect may touch, hidden or not. */
    boolean validTarget();

    /** Whether stealth keeps towers from picking this mob as a target. */
    boolean isHidden();

    /** Whether a tower that picks one target must aim at it while it is in range, unless one carries a priority. */
    boolean taunts();

    /** Whether it gives its allies an aura: an effect it casts on those near it, or a jam on the towers near it. */
    default boolean leadsAllies() {
        return false;
    }

    /** Whether a tower may pick this mob as the target of a shot, an aim or a trigger. */
    default boolean canBeTargeted() {
        return this.validTarget() && !this.isHidden();
    }
}
