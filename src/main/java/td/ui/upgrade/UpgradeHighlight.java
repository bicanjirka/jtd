package td.ui.upgrade;

import td.tower.upgrade.UpgradeNode;
import td.ui.upgrade.UpgradeTreeLayout.End;
import td.ui.upgrade.UpgradeTreeLayout.Shared;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What the pointer marks on the tree: the hovered node and what a click on it would change, or the hovered empty slot. */
record UpgradeHighlight(Optional<UpgradeNode> hovered, Map<UpgradeNode, Mark> marks, Optional<Shared> slot) {

    /** What the hovered node marks on other nodes. */
    enum Mark {
        /** A step of the path a click buys, or a member a switch takes. */
        PATH,
        /** A node a downgrade or a switch takes away. */
        DROP,
        /** A node the hovered path would lock out. */
        CRACK
    }

    UpgradeHighlight {
        marks = Map.copyOf(marks);
    }

    /** No node marked: the pointer is over {@code slot}, or over nothing. */
    static UpgradeHighlight ofSlot(Optional<Shared> slot) {
        return new UpgradeHighlight(Optional.empty(), Map.of(), slot);
    }

    /** What a tier's strip would buy: each of {@code offered}. */
    static UpgradeHighlight ofSingles(List<UpgradeNode> offered) {
        Map<UpgradeNode, Mark> marks = new HashMap<>();
        offered.forEach(node -> marks.put(node, Mark.PATH));
        return new UpgradeHighlight(Optional.empty(), marks, Optional.empty());
    }

    /** What a click on {@code hovered}, which would do {@code hover}, changes. */
    static UpgradeHighlight ofClick(Optional<UpgradeNode> hovered, UpgradeHover hover) {
        Map<UpgradeNode, Mark> marks = new HashMap<>();
        switch (hover) {
            case UpgradeHover.Buying buying -> {
                buying.path().locksOut().forEach(locked -> marks.put(locked, Mark.CRACK));
                buying.path().steps().forEach(step -> marks.put(step, Mark.PATH));
            }
            case UpgradeHover.Switching switching -> {
                switching.change().sold().forEach(sold -> marks.put(sold, Mark.DROP));
                switching.change().swaps().forEach(swap -> {
                    marks.put(swap.from(), Mark.DROP);
                    marks.put(swap.to(), Mark.PATH);
                });
            }
            case UpgradeHover.Downgrading downgrading ->
                    downgrading.removal().removed().forEach(removed -> marks.put(removed, Mark.DROP));
        }
        return new UpgradeHighlight(hovered, marks, Optional.empty());
    }

    boolean is(UpgradeNode node, Mark mark) {
        return this.marks.get(node) == mark;
    }

    /** {@code mark} on any of {@code end}'s nodes. */
    boolean any(End end, Mark mark) {
        return end.nodes().stream().anyMatch(node -> this.is(node, mark));
    }
}
