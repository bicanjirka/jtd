package td.enemy;

import td.zone.ZoneKind;

/** What the ground zones under an enemy can do to it, as its traits say. */
public interface GroundContact {

    /** Whether a zone of {@code kind} reaches it at all. */
    boolean standsOn(ZoneKind kind);

    /** Whether a zone of {@code kind} can slow or freeze it, beyond what else it does. */
    boolean heldBy(ZoneKind kind);
}
