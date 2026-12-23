package td.ui.sheet;

import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;

import java.util.List;

/** What is on a live tower or enemy now, both groups kept while they hold nothing, so one that comes moves nothing. Pure. */
final class HoldingText {

    private HoldingText() {
    }

    static SheetLine band(List<SheetIcon> buffs, List<SheetIcon> debuffs) {
        return new SheetLine.TermBand(List.of(SheetLine.BandGroup.faces("Buffs", 1, buffs),
                SheetLine.BandGroup.faces("Debuffs", SheetLine.BandGroup.PARTS - 1, debuffs)));
    }
}
