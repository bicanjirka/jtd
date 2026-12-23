package td.ui.sheet;

import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;

import java.util.List;

/** What is on a live tower or enemy now, both groups kept while they hold nothing, so one that comes moves nothing. Pure. */
final class HoldingText {

    private HoldingText() {
    }

    /** A tower's: mostly buffs, so they have the wider room and stay on one line. */
    static SheetLine onTower(List<SheetIcon> buffs, List<SheetIcon> debuffs) {
        return band(SheetLine.BandGroup.PARTS - 1, buffs, debuffs);
    }

    /** An enemy's: mostly debuffs. */
    static SheetLine onEnemy(List<SheetIcon> buffs, List<SheetIcon> debuffs) {
        return band(1, buffs, debuffs);
    }

    private static SheetLine band(int buffParts, List<SheetIcon> buffs, List<SheetIcon> debuffs) {
        return new SheetLine.TermBand(List.of(SheetLine.BandGroup.faces("Buffs", buffParts, buffs),
                SheetLine.BandGroup.faces("Debuffs", SheetLine.BandGroup.PARTS - buffParts, debuffs)));
    }
}
