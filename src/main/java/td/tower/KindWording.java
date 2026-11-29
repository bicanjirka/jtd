package td.tower;

import td.tower.upgrade.UpgradeNode;

/** What a kind of tower calls itself and adds to what a node says. */
public interface KindWording {
    /** Its type's name, unless what it has become renames it. */
    String displayName();

    /** {@code words}, what {@code node} says on any tower, with what it says on this kind besides. */
    default NodeWords wordsOf(UpgradeNode node, NodeWords words) {
        return words;
    }
}
