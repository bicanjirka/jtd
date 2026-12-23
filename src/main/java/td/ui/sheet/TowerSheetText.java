package td.ui.sheet;

import td.damage.DamageUnits;
import td.term.Side;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.FightReadout;
import td.tower.ShopTerms;
import td.tower.Tower;
import td.tower.TowerInspection;
import td.tower.beacon.BeaconTower;
import td.tower.mortar.MortarTower;
import td.tower.scorcher.ScorcherTower;
import td.tower.upgrade.UpgradeTier;
import td.ui.render.InfoSheet;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.sheet.LivePaneText.Part;
import td.ui.tower.TowerBodyLooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Turns a {@link TowerInspection} into the tower pane, a gap between its groups: its XP, its stat rows, its gauges, the
 * groups of what it applies and what it is under and, under a rule, its record. The shop shows the tower as authored; the status shows it as it is now.
 * No Swing, no live tower; pure but for the cache a sheet built every frame keeps its parts in.
 */
public final class TowerSheetText {

    static final String PLACING_HINT = "Click a free cell to build it. Esc cancels.";

    private TowerSheetText() {
    }

    /**
     * The sheet while placing: price, authored stats, whom it targets, what its tiers give free, what it may buy and
     * which spells it may give the player, what it does and when to build it, then how to place it and how to stop.
     */
    public static InfoSheet shop(TowerInspection tower) {
        return shop(tower, Optional.of(new SheetLine.Prose(TermText.of(PLACING_HINT))));
    }

    /** A toolbar button's tooltip: the shop sheet, every row, without how to place it. */
    public static InfoSheet shopTooltip(TowerInspection tower) {
        return shop(tower, Optional.empty());
    }

    private static InfoSheet shop(TowerInspection tower, Optional<SheetLine> closing) {
        List<SheetLine> lines = new ArrayList<>();
        lines.add(title(tower, TermNumbers.cash(tower.price()), ""));
        lines.add(new SheetLine.Gap());
        lines.addAll(TowerStatText.catalog(tower));
        lines.addAll(TowerStatText.gives(tower));
        targets(tower).ifPresent(lines::add);
        ShopTerms named = tower.shop();
        section(lines, TermGroups.of("Free", named.free()));
        section(lines, TermGroups.of("To buy", named.toBuy()));
        section(lines, TermGroups.of("Your spells", named.spells()));
        if (!tower.description().isEmpty()) {
            lines.add(new SheetLine.Gap());
            lines.add(new SheetLine.Prose(TermText.of(tower.description())));
        }
        closing.ifPresent(line -> {
            lines.add(new SheetLine.Gap());
            lines.add(line);
        });
        return new InfoSheet(lines);
    }

    /**
     * {@code tower} as it stands this frame: what it carries (and what its light carries), how far its nodes count, what
     * it holds in places, its bars, its magazine, its tank.
     */
    public static TowerInspection liveInspection(Tower tower) {
        FightReadout live = tower.liveReadout();
        TowerInspection found = tower.inspect().withConditions(live.conditions()).withProgress(live.progress())
                .withCounts(live.counts()).withAbilities(tower.abilities()).withCarries(BeaconTower.carriedBy(tower));
        TowerInspection loaded = MortarTower.magazineViewOf(tower).map(found::withMagazine).orElse(found);
        return ScorcherTower.tankOf(tower).map(loaded::withTank).orElse(loaded);
    }

    /**
     * A placed tower: its tier and XP, current stats, how far its nodes count, whom it targets, its gauges (what it holds in places, its abilities
     * with their bars, its tank, its magazine), what it applies, buffs and debuffs, then its record.
     */
    public static InfoSheet status(TowerInspection tower) {
        return status(tower, new TowerSheetCache());
    }

    /** {@link #status(TowerInspection)}, with what came out the same in the last sheet {@code cache} built taken from it. */
    public static InfoSheet status(TowerInspection tower, TowerSheetCache cache) {
        List<SheetLine> stats = new ArrayList<>(cache.statRows().of(TowerStatText.placed(tower), TowerStatText::live));
        stats.addAll(TowerStatText.gives(tower));
        stats.addAll(cache.counters().of(CounterText.Basis.of(tower), CounterText::rows));
        targets(tower).ifPresent(stats::add);
        List<SheetLine> record = new ArrayList<>();
        record.add(Row.plain(Glyph.SKULL, "Kills", TermNumbers.number(tower.kills()) + " · "
                + TermNumbers.number(DamageUnits.inPoints(tower.damageDealt()))).withGloss("dmg", ""));
        return LivePaneText.of(Map.of(Part.HEADING, List.of(title(tower, "", UpgradeTier.nameOf(tower.tiers().tier()))),
                Part.STANDING, List.of(cache.tiers().of(tower.tiers(), TierGaugeText::gauge)), Part.STATS, stats, Part.GAUGES, TowerGaugeText.gauges(tower, cache),
                Part.OWN, cache.applies().of(TowerTermText.Applied.of(tower), TowerTermText::bands),
                Part.HOLDING, List.of(HoldingText.band(ConditionIconText.icons(tower, Side.BUFF),
                        ConditionIconText.icons(tower, Side.DEBUFF))), Part.RECORD, record));
    }

    /** {@code group} after what is there, set apart from it by a gap; nothing for an empty group. */
    private static void section(List<SheetLine> lines, List<SheetLine> group) {
        if (group.isEmpty()) {
            return;
        }
        if (!lines.getLast().equals(new SheetLine.Gap())) {
            lines.add(new SheetLine.Gap());
        }
        lines.addAll(group);
    }

    private static SheetLine.TowerHeader title(TowerInspection tower, String price, String tier) {
        return new SheetLine.TowerHeader(TowerBodyLooks.lookFor(tower.type()),
                tower.name() + " tower", price, tier);
    }

    private static Optional<SheetLine> targets(TowerInspection tower) {
        return tower.targeting().isEmpty() ? Optional.empty()
                : Optional.of(Row.plain(Glyph.DOT, "Targets", tower.targeting()));
    }
}
