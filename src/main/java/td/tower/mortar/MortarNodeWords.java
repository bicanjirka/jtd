package td.tower.mortar;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.NodeWords;
import td.tower.TowerStatPublisher;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What a Mortar's node says beside its own words: how the share of each kind it fires would change. */
final class MortarNodeWords {

    private final TowerStatPublisher published;
    private final UpgradeTree tree;
    private final OwnedMechanics<MortarMechanic> mechanics;
    private final MortarRules rules;
    private final MortarMagazine magazine;

    MortarNodeWords(TowerStatPublisher published, UpgradeTree tree, OwnedMechanics<MortarMechanic> mechanics,
                    MortarRules rules, MortarMagazine magazine) {
        this.published = published;
        this.tree = tree;
        this.mechanics = mechanics;
        this.rules = rules;
        this.magazine = magazine;
    }

    /**
     * What {@code node} says, and, for one it doesn't own, how the share of each kind it fires would change: a node
     * taking a cluster's place leaves out what the member it replaces adds.
     */
    NodeWords of(UpgradeNode node, NodeWords words) {
        List<UpgradeNode> owned = this.published.upgrades().owned();
        if (owned.stream().anyMatch(it -> it.id().equals(node.id()))) {
            return words;
        }
        Optional<UpgradeCluster> cluster = this.tree.clusterOf(node);
        List<MortarMechanic> after = new ArrayList<>();
        for (UpgradeNode kept : owned) {
            if (cluster.filter(replaced -> replaced.contains(kept.id())).isEmpty()) {
                after.addAll(this.mechanics.catalogue().mechanicsOf(kept));
            }
        }
        after.addAll(this.mechanics.catalogue().mechanicsOf(node));
        return chanceChange(this.magazine.chances(), this.rules.of(after).magazine().chances()).map(change -> {
            List<TermText> sentences = new ArrayList<>(words.sentences());
            sentences.add(change);
            return NodeWords.of(words.name(), words.stats(), sentences).withChosenOver(words.chosenOver());
        }).orElse(words);
    }

    /** "Heavy 18% → 31%, Normal 82% → 69%" for every kind whose shown share moves; empty when none does. */
    static Optional<TermText> chanceChange(Map<ShellKind, Float> before, Map<ShellKind, Float> after) {
        TermText text = TermText.empty();
        for (ShellKind kind : ShellKind.values()) {
            String was = TermNumbers.percent(before.getOrDefault(kind, 0f));
            String will = TermNumbers.percent(after.getOrDefault(kind, 0f));
            if (was.equals(will)) {
                continue;
            }
            if (!text.isEmpty()) {
                text = text.plus(", ");
            }
            text = text.plus(kind.mention()).plus(" " + was + " → " + will);
        }
        return Optional.of(text).filter(said -> !said.isEmpty());
    }
}
