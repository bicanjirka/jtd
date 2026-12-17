package td.ui.render;

import java.util.List;
import java.util.Optional;

/**
 * A sheet's content as lines to lay out, without AWT, like a frame's draw commands: built by a {@code *SheetText} from a
 * domain inspection, stat rows first, then icon rows (an enemy's Traits, Buffs and Debuffs under a
 * {@link SheetLine.CastRow} per spell it takes time to cast; a tower's Perks, then its
 * gauges, a {@link SheetLine.CountRow} per count, an {@link SheetLine.AbilityRow} per ability, a
 * {@link SheetLine.FillRow} and a {@link SheetLine.MagazineRow}, then Buffs, Debuffs and Applies), each
 * icon a {@link SheetIcon} carrying its tooltip's sheet.
 */
public record InfoSheet(List<SheetLine> lines) {

    public InfoSheet {
        lines = List.copyOf(lines);
    }

    /** The tooltip an icon or row of this sheet opens under {@code key}. */
    public Optional<InfoSheet> tooltipFor(TooltipKey key) {
        return this.lines.stream().map(line -> line.tooltipFor(key)).flatMap(Optional::stream).findFirst();
    }
}
