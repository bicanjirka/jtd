package td.ui.sheet;

import td.term.Side;
import td.term.TermNumbers;
import td.tower.TowerBuffState;
import td.tower.TowerInspection;
import td.ui.render.IconFace;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.TooltipKey;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;

/**
 * What a tower is under as icons: each buff or debuff with its stacks and the time it has left, its tooltip what it
 * changes.
 */
final class ConditionIconText {

    private static final int TIME_LABEL_BELOW_TICKS = Math.round(10 * TickRate.TICKS_PER_SECOND);

    private ConditionIconText() {
    }

    /** The conditions of {@code side} the tower is under now. */
    static List<SheetIcon> icons(TowerInspection tower, Side side) {
        return tower.conditions().stream().filter(state -> state.side() == side)
                .map(ConditionIconText::icon).toList();
    }

    private static SheetIcon icon(TowerBuffState state) {
        IconFace face = TermLooks.faceOf(state.term());
        if (state.stacks() > 0) {
            face = face.withCorner(Integer.toString(state.stacks()));
        }
        List<SheetLine> rows = new ArrayList<>();
        if (state.remainingTicks().isPresent()) {
            int remaining = state.remainingTicks().getAsInt();
            if (state.clockTicks() > 0) {
                face = face.withElapsed(1f - (float) remaining / state.clockTicks());
            }
            if (remaining < TIME_LABEL_BELOW_TICKS) {
                face = face.withBelow((int) Math.ceil(remaining / (double) TickRate.TICKS_PER_SECOND) + "s");
            }
            rows.add(Row.plain(Glyph.DOT, "Time left", TermNumbers.number(remaining / (float) TickRate.TICKS_PER_SECOND))
                    .withGloss("s", ""));
        }
        if (state.stacks() > 0) {
            rows.add(Row.plain(Glyph.DOT, "Stacks", TermNumbers.number(state.stacks())));
        }
        rows.addAll(TowerStatText.changes(state.changes()));
        rows.addAll(TowerStatText.live(state.stats()));
        return new SheetIcon(face, TooltipKey.ofTerm("condition", state.term()),
                TermSheets.of(state.term(), state.detail(), rows));
    }
}
