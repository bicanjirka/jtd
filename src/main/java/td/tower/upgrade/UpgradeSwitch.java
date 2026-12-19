package td.tower.upgrade;

import java.util.ArrayList;
import java.util.List;

/**
 * What switching a cluster or a fork takes: in the {@code pick}, the new member takes the old one's place for nothing;
 * each follow-up the old member led to that has a counterpart behind the new one is {@code carried} to it, for nothing
 * too, in the order bought; what came after the old member with no counterpart is {@code sold} back. {@code kept} is
 * what the tower owns after.
 */
public record UpgradeSwitch(Swap pick, List<Swap> carried, List<UpgradeNode> sold, UpgradeState kept) {

    public UpgradeSwitch {
        carried = List.copyOf(carried);
        sold = List.copyOf(sold);
    }

    /** The member switched away from. */
    public UpgradeNode from() {
        return this.pick.from();
    }

    /** The member switched to. */
    public UpgradeNode to() {
        return this.pick.to();
    }

    /**
     * Whether the player confirms it before it happens: it sells something back or carries a follow-up. A misclick on
     * the one would cost credits, on the other change more of the build than the node clicked.
     */
    public boolean asksFirst() {
        return !this.carried.isEmpty() || !this.sold.isEmpty();
    }

    /** Every place that changes hands: the pick's first, then the carried follow-ups'. */
    public List<Swap> swaps() {
        List<Swap> all = new ArrayList<>();
        all.add(this.pick);
        all.addAll(this.carried);
        return List.copyOf(all);
    }

    /** An owned node, {@code from}, and the member of its cluster, {@code to}, that takes its place. */
    public record Swap(UpgradeNode from, UpgradeNode to) {
    }
}
