package td.ui.upgrade;

import td.economy.Refund;
import td.economy.SellRefund;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradePath;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.sheet.StatRowText;
import td.ui.sheet.TowerStatText;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** The words for the Upgrades panel: a node's hover sheet, the strips' and slots' hovers, the confirmations. Pure. */
final class UpgradeSheetText {

    /** Why a switch or a downgrade waits while a wave is out. */
    static final String BETWEEN_WAVES = "Changes between waves";

    private UpgradeSheetText() {
    }

    /**
     * The node's face, name and price; what its tier still needs; the cluster it is one of; then what it adds: its
     * value rows and its sentences.
     */
    static InfoSheet hover(UpgradeOffer offer) {
        return new InfoSheet(lines(offer, true));
    }

    /** {@link #hover(UpgradeOffer)} followed by what a click on it would do: the path it buys, or the downgrade. */
    static InfoSheet hover(UpgradeOffer offer, UpgradeHover hover, UpgradeTree tree) {
        List<SheetLine> lines = new ArrayList<>();
        switch (hover) {
            case UpgradeHover.Buying buying -> {
                // A path names everything it locks out, its own pick's rivals among them.
                lines.addAll(lines(offer, buying.path().steps().isEmpty()));
                lines.addAll(pathLines(buying, tree));
            }
            case UpgradeHover.Switching switching -> {
                lines.addAll(lines(offer, false));
                lines.add(new SheetLine.Divider());
                lines.addAll(switchLines(switching));
                lines.add(switching.allowed()
                        ? SheetLine.Sentence.marked(Glyph.CHECK, Palette.UPGRADE_GATE_MET, TermText.of("Click to switch"))
                        : SheetLine.Sentence.marked(Glyph.CROSS, Palette.UPGRADE_GATE_UNMET, TermText.of(BETWEEN_WAVES)));
            }
            case UpgradeHover.Downgrading downgrading -> {
                lines.addAll(lines(offer, false));
                lines.add(new SheetLine.Divider());
                lines.addAll(downgradeLines(downgrading, tree));
                lines.add(SheetLine.Sentence.marked(Glyph.CROSS, Palette.UPGRADE_GATE_UNMET,
                        TermText.of(downgrading.allowed() ? "Right-click to downgrade" : BETWEEN_WAVES)));
            }
        }
        return new InfoSheet(lines);
    }

    private static List<SheetLine> lines(UpgradeOffer offer, boolean rivals) {
        UpgradeNode node = offer.node();
        List<SheetLine> lines = new ArrayList<>();
        lines.add(new SheetLine.IconTitle(offer.face(), node.displayName(), offer.face().tone(),
                node.price() > 0 ? TermNumbers.cash(node.price()) : ""));
        if (!offer.tierOpen()) {
            lines.add(gate(false, TermText.of(offer.tierNeed())));
        }
        // The rivals get rows of their own: a cluster's name and a long member's don't fit one line together.
        if (offer.inCluster() && rivals) {
            lines.add(Row.plain(Glyph.LOCK, "One of " + offer.cluster().orElse(""), ""));
            offer.rivals().forEach(rival -> lines.add(Row.plain(Glyph.DOT, rival.displayName(), "")));
        }
        lines.add(new SheetLine.Gap());
        offer.addsTo().ifPresent(first -> lines.add(SheetLine.Sentence.of(TermText.of("Adds to " + first + ":"))));
        offer.words().stats().forEach(bonus -> lines.add(bonus.preview()
                .map(preview -> StatRowText.change(bonus.stat(), bonus.row(), bonus.change(), preview,
                        TowerStatText.WORDING))
                .orElseGet(() -> TowerStatText.bonusRow(bonus))));
        offer.words().sentences().forEach(text -> lines.add(SheetLine.Sentence.of(text.asSentence())));
        // What the line comes to in all stands apart from what this node adds to it.
        offer.words().totals().forEach(text -> {
            lines.add(new SheetLine.Gap());
            lines.add(SheetLine.Sentence.of(text.asSentence()));
        });
        List<SheetLine> definitions = definitions(offer.words().sentences());
        if (!definitions.isEmpty()) {
            lines.add(new SheetLine.Divider());
            lines.addAll(definitions);
        }
        return lines;
    }

    /**
     * What each of the tower's own terms the sentences mention means there, in the order they first name it: a node's
     * sentence often only points at such a term, and the term is what the player is buying. A mention repeated with the
     * same meaning is defined once. What any tower or enemy may carry, and the terms a definition mentions, are left to
     * their own hover.
     */
    private static List<SheetLine> definitions(List<TermText> sentences) {
        return sentences.stream().flatMap(text -> text.spans().stream())
                .filter(TermText.Mention.class::isInstance).map(TermText.Mention.class::cast)
                .filter(mention -> TowerTerm.class.isInstance(mention.term()))
                .distinct()
                .<SheetLine>map(mention -> new SheetLine.Prose(new TermText(List.of(mention)).plus(" — ")
                        .plus(mention.meaning().asSentence())))
                .toList();
    }

    /** What the downgrade confirmation lists: the nodes going and their prices, the refund, what reopens. */
    static InfoSheet downgradeConfirmation(UpgradeHover.Downgrading downgrading, UpgradeTree tree) {
        List<SheetLine> lines = new ArrayList<>();
        lines.add(new SheetLine.Title(Glyph.CROSS, Palette.UPGRADE_GATE_UNMET, "Downgrade", ""));
        lines.addAll(downgradeLines(downgrading, tree));
        return new InfoSheet(lines);
    }

    /** What the switch confirmation lists: the member it replaces, what it carries, what is sold back and the refund. */
    static InfoSheet switchConfirmation(UpgradeHover.Switching switching) {
        List<SheetLine> lines = new ArrayList<>();
        lines.add(new SheetLine.Title(Glyph.CHEVRON, Palette.UPGRADE_GATE_MET,
                "Switch to " + switching.change().to().displayName(), ""));
        lines.addAll(switchLines(switching));
        return new InfoSheet(lines);
    }

    /** "Switch ( +$12 )", the confirmation's button; "Switch" when nothing is refunded. */
    static String switchButton(UpgradeHover.Switching switching) {
        int refund = switching.refund().total();
        return refund > 0 ? "Switch ( +$" + refund + " )" : "Switch";
    }

    /** "Downgrade ( +$29 )", the confirmation's button. */
    static String downgradeButton(UpgradeHover.Downgrading downgrading) {
        return "Downgrade ( +$" + downgrading.refund().total() + " )";
    }

    /** What a switch replaces, the follow-ups it carries to their counterparts for free, what it sells back, the refund. */
    private static List<SheetLine> switchLines(UpgradeHover.Switching switching) {
        List<SheetLine> lines = new ArrayList<>();
        lines.add(Row.plain(Glyph.CHEVRON, "Replaces", switching.change().from().displayName()));
        if (!switching.change().carried().isEmpty()) {
            lines.add(Row.plain(Glyph.CHEVRON, "Carries free", ""));
            switching.change().carried().forEach(swap -> lines.add(Row.plain(Glyph.DOT,
                    swap.from().displayName() + " → " + swap.to().displayName(), "")));
        }
        if (switching.change().sold().isEmpty()) {
            return lines;
        }
        lines.add(Row.plain(Glyph.CROSS, "Sells back", ""));
        switching.change().sold().forEach(node -> lines.add(Row.plain(Glyph.DOT, node.displayName(),
                TermNumbers.cash(node.price()))));
        lines.addAll(refundLines(switching.refund()));
        return lines;
    }

    private static List<SheetLine> pathLines(UpgradeHover.Buying buying, UpgradeTree tree) {
        UpgradePath path = buying.path();
        if (path.steps().isEmpty()) {
            return path.block().filter(block -> block.reason() == UpgradePath.Reason.LOCKED_OUT)
                    .map(_ -> List.<SheetLine>of(SheetLine.Sentence.marked(Glyph.CROSS, Palette.UPGRADE_GATE_UNMET,
                            TermText.of("Locked out by an earlier pick"))))
                    .orElse(List.of());
        }
        List<SheetLine> lines = new ArrayList<>();
        lines.add(new SheetLine.Divider());
        Optional<UpgradeNode> blockedAt = path.block().map(UpgradePath.Block::at);
        if (path.steps().size() > 1) {
            lines.add(Row.plain(Glyph.CHEVRON, "Path · " + path.steps().size() + " steps", ""));
            for (UpgradeNode step : path.steps()) {
                lines.add(blockedAt.filter(step::equals).isPresent()
                        ? Row.toned(Glyph.CROSS, Palette.UPGRADE_GATE_UNMET, step.displayName(), TermNumbers.cash(step.price()))
                        : Row.plain(Glyph.DOT, step.displayName(), TermNumbers.cash(step.price())));
            }
            lines.add(Row.plain(Glyph.CHEVRON, "Total", TermNumbers.cash(path.total())));
        }
        lines.add(path.block().map(block -> SheetLine.Sentence.marked(Glyph.CROSS, Palette.UPGRADE_GATE_UNMET,
                TermText.of("Blocked: " + block.choices().stream().map(UpgradeNode::displayName)
                        .collect(Collectors.joining(" or ")) + " " + reasonPhrase(block.reason()))))
                .orElseGet(() -> buying.affordable()
                        ? SheetLine.Sentence.marked(Glyph.CHECK, Palette.UPGRADE_GATE_MET, TermText.of(
                                path.steps().size() == 1 ? "Click to buy" : "Click to buy all " + path.steps().size()))
                        : SheetLine.Sentence.marked(Glyph.CROSS, Palette.UPGRADE_GATE_UNMET,
                                TermText.of("Short $" + buying.shortBy()))));
        List<String> lockedLines = lineNames(path.locksOut(), tree);
        if (!lockedLines.isEmpty()) {
            lines.add(Row.toned(Glyph.LOCK, Palette.UPGRADE_GATE_UNMET, "Locks out", ""));
            lockedLines.forEach(name -> lines.add(Row.plain(Glyph.DOT, name, "")));
        }
        return lines;
    }

    private static List<SheetLine> downgradeLines(UpgradeHover.Downgrading downgrading, UpgradeTree tree) {
        List<SheetLine> lines = new ArrayList<>();
        downgrading.removal().removed().forEach(node -> lines.add(Row.plain(Glyph.DOT, node.displayName(),
                TermNumbers.cash(node.price()))));
        lines.addAll(refundLines(downgrading.refund()));
        List<String> reopened = lineNames(downgrading.reopens(), tree);
        if (!reopened.isEmpty()) {
            lines.add(Row.plain(Glyph.LOCK, "Reopens", ""));
            reopened.forEach(name -> lines.add(Row.plain(Glyph.DOT, name, "")));
        }
        return lines;
    }

    private static List<SheetLine> refundLines(Refund refund) {
        List<SheetLine> lines = new ArrayList<>();
        if (refund.inFull() > 0) {
            lines.add(Row.toned(Glyph.CASH, Palette.TERM_STATUS_CASH, "Refund 100%", "+$" + refund.inFull()));
        }
        if (refund.inFull() == 0 || refund.shared() > 0) {
            lines.add(Row.toned(Glyph.CHEVRON, Palette.UPGRADE_GATE_MET, "Refund " + Math.round(SellRefund.SHARE * 100) + "%",
                    "+$" + refund.shared()));
        }
        return lines;
    }

    /** {@code nodes} by line: a line's name once ("Marksman's Eye line"), a lone node by its own name. */
    private static List<String> lineNames(List<UpgradeNode> nodes, UpgradeTree tree) {
        Map<UpgradeNode, List<UpgradeNode>> byLine = new LinkedHashMap<>();
        nodes.forEach(node -> byLine.computeIfAbsent(tree.firstOf(node), _ -> new ArrayList<>()).add(node));
        return byLine.entrySet().stream()
                .map(line -> line.getValue().size() > 1 ? line.getKey().displayName() + " line"
                        : line.getValue().getFirst().displayName())
                .toList();
    }

    private static String reasonPhrase(UpgradePath.Reason reason) {
        return switch (reason) {
            case OWNED -> "is owned";
            case LOCKED_OUT -> "is locked out";
            case CHOOSE_FIRST -> "is a choice to make first";
            case UNREACHABLE -> "can't be reached";
            case XP -> "needs more XP";
        };
    }

    private static SheetLine gate(boolean met, TermText progress) {
        return met ? SheetLine.Sentence.marked(Glyph.CHECK, Palette.UPGRADE_GATE_MET, progress)
                : SheetLine.Sentence.marked(Glyph.CROSS, Palette.UPGRADE_GATE_UNMET, progress);
    }

    /** The tower's XP on the panel's title line: "XP 70". */
    static String titleXp(int xp) {
        return "XP " + xp;
    }

    /** A locked tier's gate: "XP 70 / 120", the XP held at the gate's once it is met. */
    static String gateLabel(int xp, int needed) {
        return "XP " + Math.min(xp, needed) + " / " + needed;
    }

    /**
     * A tier's numeral strip while it buys singles: what a click, or {@code key}, buys, left to right, and the total,
     * or that the credits cover none of it.
     */
    static InfoSheet singles(List<UpgradeNode> offered, String key, boolean shortOfCash) {
        int total = offered.stream().mapToInt(UpgradeNode::price).sum();
        List<SheetLine> lines = new ArrayList<>();
        lines.add(new SheetLine.Title(Glyph.CASH, Palette.TERM_STATUS_CASH, "Buy singles", TermNumbers.cash(total)));
        offered.forEach(node -> lines.add(Row.plain(Glyph.DOT, node.displayName(), TermNumbers.cash(node.price()))));
        lines.add(shortOfCash
                ? SheetLine.Sentence.marked(Glyph.CROSS, Palette.UPGRADE_GATE_UNMET, TermText.of("Short of credits"))
                : SheetLine.Sentence.marked(Glyph.CHECK, Palette.UPGRADE_GATE_MET,
                        TermText.of("Click, or press " + key + ", to buy what the credits cover")));
        return new InfoSheet(lines);
    }

    /** A locked tier's gate line: its tier, the tower's XP toward the gate, and how much is still to earn. */
    static InfoSheet gate(int tier, int xp, int needed) {
        return new InfoSheet(List.of(
                new SheetLine.Title(Glyph.LOCK, Palette.UPGRADE_GATE_UNMET, "Tier " + UpgradeTier.numeralOf(tier)
                        + " locked", gateLabel(xp, needed)),
                SheetLine.Sentence.of(TermText.of("Earn " + Math.max(0, needed - xp) + " more XP to open it"))));
    }

    /**
     * A free tier's own node: what it adds, then that the tower holds it free from the moment its XP opens the tier.
     * No click buys or sells it.
     *
     * @param held whether the tower holds it now
     */
    static InfoSheet granted(UpgradeOffer offer, boolean held) {
        List<SheetLine> lines = new ArrayList<>(lines(offer, false));
        lines.add(new SheetLine.Divider());
        String tier = UpgradeTier.nameOf(offer.node().tier());
        lines.add(held
                ? SheetLine.Sentence.marked(Glyph.CHECK, Palette.UPGRADE_GATE_MET, TermText.of("Free with " + tier))
                : SheetLine.Sentence.marked(Glyph.LOCK, Palette.UPGRADE_GATE_UNMET,
                        TermText.of("Free once " + tier + " opens")));
        return new InfoSheet(lines);
    }

    /** A shared slot before its cluster's pick: which members to pick from, in the order they sit. */
    static InfoSheet pickFirst(List<String> members) {
        return new InfoSheet(List.of(SheetLine.Sentence.marked(Glyph.LOCK, Palette.UPGRADE_GATE_UNMET,
                TermText.of("Pick " + String.join(" or ", members) + " first"))));
    }
}
