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
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.TooltipKey;
import td.ui.tower.TowerBodyLooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** How far a tower's counting nodes are, a stat row each, its hover what every node of that line does. Pure. */
final class CounterText {

    private CounterText() {
    }

    /** All the rows read of the tower: the lines it holds, what their nodes say and how far they count. */
    record Basis(TowerFactory.Type type, List<UpgradeLine> lines, Map<String, NodeWords> words, List<NodeProgress> progress) {

        static Basis of(TowerInspection tower) {
            return new Basis(tower.type(), tower.lines(), tower.words(), tower.progress());
        }
    }

    static List<SheetLine> rows(Basis tower) {
        return tower.progress().stream().flatMap(progress -> tower.lines().stream()
                .flatMap(line -> line.owned().stream().filter(node -> node.id().equals(progress.nodeId()))
                        .<SheetLine>map(node -> Row.plain(Glyph.PIP, node.displayName(), progress.count() + " / " + progress.of())
                                .withTooltip(TooltipKey.of("count", node.id()), sheet(tower, line))))).toList();
    }

    private static InfoSheet sheet(Basis tower, UpgradeLine line) {
        IconFace face = TermLooks.faceOfLine(tower.type(), line.artNode(), line.level());
        List<SheetLine> rows = new ArrayList<>();
        rows.add(new SheetLine.IconTitle(face, line.tip().displayName(), face.tone(), ""));
        for (UpgradeNode node : line.owned()) {
            Palette slot = TowerBodyLooks.tierPaletteFor(node.tier());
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
        return new InfoSheet(rows);
    }
}
