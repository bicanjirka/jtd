package td.tower;

import td.damage.AttackOrigin;

/** Which tower this is: its type, what it is called and whose hits are its own. */
public interface TowerIdentity {
    TowerFactory.Type getType();

    /** What this tower is called: its type's name, unless what it has become renames it. */
    default String displayName() {
        return this.getType().displayName();
    }

    /** Who this tower's hits and effects come from, for its whole life. */
    AttackOrigin origin();
}
