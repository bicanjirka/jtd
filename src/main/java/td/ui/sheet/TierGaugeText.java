package td.ui.sheet;

import td.term.TermText;
import td.tower.upgrade.TierStanding;
import td.tower.upgrade.UpgradeTier;
import td.ui.paint.StatusPictograms;
import td.ui.render.GaugeReadout;
import td.ui.render.IconFace;
import td.ui.render.Palette;
import td.ui.render.SheetLine;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;

import java.util.List;

/** A tower's XP on its way to the next tier. Pure. */
final class TierGaugeText {

    private static final IconFace XP = IconFace.of(StatusPictograms.XP, "XP", Palette.TERM_STATUS_WAVE,
            Palette.TERM_FRAME_STATUS);

    private TierGaugeText() {
    }

    static SheetLine.Gauge gauge(TierStanding standing) {
        int xp = standing.xp();
        GaugeReadout.Meter meter = standing.next().isPresent()
                ? GaugeReadout.Meter.inTheLevelsVoice((float) xp / standing.next().getAsInt(),
                xp + " / " + standing.next().getAsInt() + " to " + UpgradeTier.nameOf(standing.tier() + 1))
                : GaugeReadout.Meter.inTheLevelsVoice(1f, xp + " · all tiers open");
        return new SheetLine.Gauge(XP, "XP", meter, new SheetTooltip(TooltipKey.of("standing", "xp"),
                TermSheets.headed(XP, "XP", TermText.of("an enemy it reached pays its bounty as XP too; each tier opens"
                        + " at its own XP and gives something free"), List.of())));
    }
}
