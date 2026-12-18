package td.tower;

import td.damage.AttackOrigin;

import java.util.Optional;

/** Which tower this is: its type, what it is called, whose hits are its own and the mark it leaves. */
public interface TowerIdentity {
    TowerFactory.Type getType();

    /** What this tower is called: its type's name, unless what it has become renames it. */
    default String displayName() {
        return this.getType().displayName();
    }

    /** Who this tower's hits and effects come from, for its whole life. */
    AttackOrigin origin();

    /** The mark its kind leaves, as a light that carries marks takes it; empty for one that leaves none. */
    Optional<PrismMark> prismMark();

    /** Whether it aims single shots at one enemy each, which an enemy that hides keeps it from: a watch may help it. */
    boolean aimsSingleShots();
}
