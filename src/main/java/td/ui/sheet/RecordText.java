package td.ui.sheet;

import td.damage.DamageUnits;
import td.enemy.EnemyInspection;
import td.enemy.EnemyRecord;
import td.enemy.Rank;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerBests;
import td.tower.TowerFeats;
import td.tower.TowerInspection;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.TooltipKey;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;

/** What a placed tower has done and what an enemy on the board has been through, a row each. Pure. */
final class RecordText {

    private RecordText() {
    }

    /**
     * No row for a tower that deals no damage; its biggest blast once it has landed one, beside the hit, so no line is added.
     *
     * @param landed all the damage that landed in the level, in hundredths, for the tower's share of it; empty when not known
     */
    static List<SheetLine> of(TowerInspection tower, OptionalLong landed) {
        if (!TowerStatText.dealsDamage(tower)) {
            return List.of();
        }
        TowerFeats feats = tower.feats();
        TowerBests bests = feats.bests();
        String share = landed.stream().filter(all -> all > 0)
                .mapToObj(all -> "· " + TermNumbers.share(Math.min(1.0, (double) feats.damageDealt() / all))).findFirst().orElse("");
        List<SheetLine> rows = new ArrayList<>();
        rows.add(Row.plain(Glyph.SKULL, "Kills", TermNumbers.number(feats.kills())));
        rows.add(bests.hit() > 0 ? Row.plain(Glyph.PIERCE, "Biggest hit", points(bests.hit()))
                : Row.plain(Glyph.PIERCE, "Biggest hit", "none").withTrend(SheetLine.Trend.IDLE));
        rows.add(explained(Row.plain(Glyph.SPARK, "Damage", points(feats.damageDealt())).withGloss(share, ""),
                "what it has dealt, and its share of all the damage dealt in this level"));
        if (bests.blast() > 0) {
            rows.add(explained(Row.plain(Glyph.RING_CENTRE, "Biggest blast", points(bests.blast()))
                    .withGloss("on " + bests.blastCaught(), ""), "the most one of its blasts dealt, and to how many enemies"));
        }
        return rows;
    }

    static List<SheetLine> of(EnemyInspection enemy) {
        EnemyRecord record = enemy.record();
        List<SheetLine> rows = new ArrayList<>();
        rows.add(Row.plain(Glyph.SPARK, "Damage taken", TermNumbers.whole(record.damageTaken())));
        if (enemy.rank() == Rank.BOSS) {
            rows.add(Row.plain(Glyph.CHEVRON, "On the board", TermNumbers.clock(record.secondsOnBoard())));
        }
        Row dodged = Row.plain(Glyph.CROSSHAIR, "Dodged", TermNumbers.number(record.dodges()))
                .withGloss(record.dodges() == 1 ? "hit" : "hits", "");
        rows.add(record.dodges() > 0 ? dodged : dodged.withTrend(SheetLine.Trend.IDLE));
        return rows;
    }

    private static String points(long hundredths) {
        return TermNumbers.number(Math.round(DamageUnits.inPoints(hundredths)));
    }

    private static Row explained(Row row, String meaning) {
        return row.withTooltip(TooltipKey.of("record", row.label()), new InfoSheet(List.of(
                new SheetLine.Title(row.glyph(), Palette.TERM_STATUS_WAVE, row.label(), ""),
                SheetLine.Sentence.of(TermText.of(meaning).asSentence()))));
    }
}
