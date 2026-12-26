package td.ui.sheet;

import td.economy.SellRefund;
import td.economy.StatusTerm;
import td.enemy.Rank;
import td.stat.EnemyStat;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerFactory;
import td.ui.control.GameKey;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * How the game is played, for the Info pane while nothing is selected. Each rule is one line of the pane, and all of them
 * fit it at the size a game's window opens at. Pure.
 */
public final class RulesSheetText {

    private RulesSheetText() {
    }

    public static InfoSheet sheet() {
        List<SheetLine> lines = new ArrayList<>();
        lines.add(heading("Goal"));
        lines.add(SheetLine.Sentence.of(TermText.format("Stop enemies before their path ends. Each that gets through costs"
                + " {}, a {} all of them. Clear the last round to win.", StatusTerm.LIVES, Rank.BOSS)));
        lines.addAll(section("Each round",
                TermText.of("Pick a tower under the board, place it near a path. " + GameKey.CANCEL.chip() + " cancels."),
                TermText.of(GameKey.PAUSE.chip() + " sends the round shown below. None comes by itself."),
                TermText.format("Kills pay {}. Some rounds add a bonus if none get through.", StatusTerm.CASH)));
        lines.addAll(section("Towers",
                TermText.of("Click a tower to see, upgrade or sell it."),
                TermText.format("Fighting earns it XP, which opens tiers. {} buys upgrades.", StatusTerm.CASH),
                TermText.of("Each further copy costs " + TermNumbers.percent((float) TowerFactory.Type.COPY_PRICE_GROWTH - 1f)
                        + " more. Selling returns " + TermNumbers.percent(SellRefund.SHARE) + "."),
                TermText.of("Some upgrades give you a spell to cast yourself.")));
        lines.addAll(section("Enemies",
                TermText.of("Click an enemy for its stats. Green signs over it mark extra powers."),
                TermText.format("From {} to {}, ranks grow tougher and pay more.", Rank.GRUNT, Rank.BOSS),
                TermText.format("{} cuts physical damage, {} magic damage.", EnemyStat.ARMOR,
                        EnemyStat.MAGIC_RESIST),
                TermText.of("So build towers of both damage types.")));
        lines.add(new SheetLine.Gap());
        lines.add(SheetLine.Sentence.of(TermText.of("Buttons show their keys. " + GameKey.SOUND.chip()
                + " turns the sound off and on.")));
        lines.add(SheetLine.Sentence.of(TermText.of("Point at a name with a picture to read what it means.")));
        return new InfoSheet(lines);
    }

    private static List<SheetLine> section(String name, TermText... rules) {
        return Stream.concat(Stream.of(new SheetLine.Gap(), heading(name)), Arrays.stream(rules)
                .map(rule -> new SheetLine.Sentence(rule, Optional.of(Glyph.DOT), Optional.empty()))).toList();
    }

    private static SheetLine heading(String name) {
        return new SheetLine.Title(Glyph.CHEVRON, Palette.TERM_STATUS_WAVE, name, "");
    }
}
