package td.ui.sheet;

import td.economy.StatusTerm;
import td.enemy.EnemyInspection;
import td.term.TermNumbers;
import td.term.TermText;
import td.ui.paint.StatusPictograms;
import td.ui.render.IconFace;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Row;
import td.ui.render.TooltipKey;

import java.util.List;

/** What an enemy comes down to: the health it has, the bounty a kill pays and the lives a leak costs. Pure. */
final class EnemyFigureText {

    static final IconFace HEALTH = IconFace.of(StatusPictograms.HEALTH, "HP", Palette.TRAIT_ICON_REGENERATION,
            Palette.TERM_FRAME_STATUS);

    private EnemyFigureText() {
    }

    /** All three, large, for an enemy not on the board: it has its full health. */
    static SheetLine.KeyFigures figures(EnemyInspection inspection) {
        return new SheetLine.KeyFigures(List.of(
                figure(HEALTH, "Health", "what it starts with; at none, it dies", TermNumbers.whole(inspection.maxHealth()), "hp"),
                figure(TermLooks.faceOf(StatusTerm.CASH), "Bounty", "what killing it pays", bounty(inspection), ""),
                figure(TermLooks.faceOf(StatusTerm.LIVES), "Lives", "what it costs if it reaches the end", lives(inspection), "")));
    }

    /** What a live enemy is worth, a stat row each. */
    static List<SheetLine> worth(EnemyInspection inspection) {
        String unit = !inspection.takesAllLives() && inspection.leakCost().lives() == 1 ? "life" : "lives";
        return List.of(
                Row.faced(TermLooks.faceOf(StatusTerm.CASH), "Bounty", TermNumbers.cash(inspection.bounty()))
                        .withTooltip(TooltipKey.of("figure", "Bounty"), figureSheet(TermLooks.faceOf(StatusTerm.CASH),
                                "Bounty", "what killing it pays")),
                Row.faced(TermLooks.faceOf(StatusTerm.LIVES), "Leak costs", lives(inspection)).withGloss(unit, "")
                        .withTooltip(TooltipKey.of("figure", "Lives"), figureSheet(TermLooks.faceOf(StatusTerm.LIVES),
                                "Lives", "what it costs if it reaches the end")));
    }

    private static SheetLine.KeyFigure figure(IconFace face, String name, String meaning, String value, String unit) {
        return new SheetLine.KeyFigure(new SheetIcon(face, TooltipKey.of("figure", name),
                figureSheet(face, name, meaning)), value, unit);
    }

    private static InfoSheet figureSheet(IconFace face, String name, String meaning) {
        return TermSheets.headed(face, name, TermText.of(meaning), List.of());
    }

    private static String bounty(EnemyInspection inspection) {
        return TermNumbers.number(inspection.bounty());
    }

    private static String lives(EnemyInspection inspection) {
        return inspection.takesAllLives() ? "all" : TermNumbers.number(inspection.leakCost().lives());
    }
}
