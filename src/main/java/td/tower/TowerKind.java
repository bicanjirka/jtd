package td.tower;

import td.tower.spell.SpellCaster;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;

import java.util.Optional;

/**
 * What one kind of tower brings to the tower it is built into: its turn, its wording, and the answers below. It is
 * handed the parts it uses when it is built and never knows the tower that holds it.
 */
public interface TowerKind {
    /** Each turn at {@code gameTime}, acting or standing down: what it has sent or laid already lands and runs out. */
    void settle(int gameTime);

    /** The rest of its turn at {@code gameTime}, unless it stands down. */
    void act(int gameTime);

    /**
     * The rest of its turn at {@code gameTime} while it is frozen, or once the level is over: it lets go of all it does
     * of itself and starts nothing.
     */
    void standDown(int gameTime);

    /** Drops its own fight state: its clock, targets, counters and stores. */
    void endFight();

    /** Puts a turret or beam at its rest heading at once; nothing for a kind that has none. */
    default void takeRestPose() {
    }

    /** Its type's name, unless what it has become renames it. */
    String displayName();

    /** {@code words}, what {@code node} says on any tower, with what it says on this kind besides. */
    default NodeWords wordsOf(UpgradeNode node, NodeWords words) {
        return words;
    }

    /** The mark it leaves, which a light that carries marks takes from the towers it lights; empty for none. */
    Optional<PrismMark> prismMark();

    /** Whether it aims single shots at one enemy each, shots that enemy may dodge; an area or a field aims none. */
    boolean aimsSingleShots();

    /**
     * The mechanics its earned tiers and owned nodes brought, which earning, buying and downgrading keep up to date.
     * The same instance every call.
     */
    OwnedMechanics<? extends Mechanic> ownedMechanics();

    /** What it says about itself on its sheet. */
    TowerSheetContent sheet();

    /**
     * What it gives the towers around it; {@link BuffEmitter#none()} for a kind that gives nothing. Asked once, as the
     * tower is built.
     */
    BuffEmitter emitter();

    /** The spell the player casts through it, while it owns one; frozen or not, which the tower answers for. */
    default Optional<SpellCaster> spellCaster() {
        return Optional.empty();
    }

    /** What it takes off the cooldown of its player's spell, in seconds, once, as that starts. */
    default float cooldownCutSeconds() {
        return 0f;
    }

    /** Whether it never attacks, so it reaches no enemy on the path and earns through the towers it gives to. */
    boolean isPassive();

    /** Visits it as its own kind, with {@code tower}, the tower it is built into. */
    <R> R accept(Tower tower, TowerVisitor<R> visitor);
}
