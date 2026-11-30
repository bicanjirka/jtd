package td.ui.sheet;

import td.term.TermText;
import td.tower.NodeProgress;
import td.tower.NodeWords;
import td.tower.TowerFactory;
import td.tower.TowerInspection;
import td.tower.upgrade.UpgradeLine;
import td.tower.upgrade.UpgradeNode;
import td.ui.render.IconFace;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.TooltipKey;
import td.ui.tower.TowerSpriteFrameBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A tower's perks as icons: one per upgrade line it holds, its tooltip what each owned node of the line does. */
final class PerkIconText {

    private PerkIconText() {
    }

    /** All a perk icon reads of the tower: its kind, the lines it holds, what their nodes say and how far they count. */
    record PerkBasis(TowerFactory.Type type, List<UpgradeLine> lines, Map<String, NodeWords> words,
                     List<NodeProgress> progress) {

        static PerkBasis of(TowerInspection tower) {
            return new PerkBasis(tower.type(), tower.lines(), tower.words(), tower.progress());
        }
    }

    static List<SheetIcon> icons(PerkBasis tower) {
        return tower.lines().stream().map(line -> icon(tower, line)).toList();
    }

    private static SheetIcon icon(PerkBasis tower, UpgradeLine line) {
        IconFace face = TermLooks.faceOfLine(tower.type(), line.artNode(), line.level());
        IconFace shown = progressOf(tower, line).map(progress -> face.withCorner(progress.count() + "/" + progress.of()))
                .orElse(face);
        List<SheetLine> rows = new ArrayList<>();
        rows.add(new SheetLine.IconTitle(face, line.tip().displayName(), face.tone(), ""));
        for (UpgradeNode node : line.owned()) {
            Palette slot = TowerSpriteFrameBuilder.tierPaletteFor(node.tier());
            NodeWords words = tower.words().get(node.id());
            if (line.owned().size() > 1 && words != null) {
                rows.add(Row.toned(Glyph.PIP, slot, words.name(), ""));
            }
            if (words == null) {
                continue;
            }
            words.stats().forEach(bonus -> rows.add(TowerStatText.bonusRow(bonus)));
            words.sentences().forEach(text -> rows.add(SheetLine.Sentence.of(text.asSentence())));
            words.chosenOver().forEach(name -> rows.add(SheetLine.Sentence.marked(Glyph.LOCK, slot,
                    TermText.of("chosen over " + name))));
        }
        return new SheetIcon(shown, TooltipKey.of("perk", line.first().id()), new InfoSheet(rows));
    }

    private static Optional<NodeProgress> progressOf(PerkBasis tower, UpgradeLine line) {
        NodeProgress found = null;
        for (NodeProgress progress : tower.progress()) {
            if (line.owned().stream().anyMatch(node -> node.id().equals(progress.nodeId()))) {
                found = progress;
            }
        }
        return Optional.ofNullable(found);
    }
}
