package td.ui.sheet;

import td.damage.DamageUnits;
import td.term.Side;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.AppliedEffect;
import td.tower.FightReadout;
import td.tower.HeldCount;
import td.tower.Tower;
import td.tower.TowerBuffState;
import td.tower.TowerInspection;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityState;
import td.tower.beacon.BeaconTower;
import td.tower.mortar.MortarTower;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.TankLevel;
import td.ui.render.ColorRole;
import td.ui.render.IconFace;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.ui.tower.TowerBodyLooks;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Turns a {@link TowerInspection} into the tower pane, a gap between its groups: stat rows and what it gives; its
 * Perks with the abilities and their bars; the icon rows of what it is under and what it applies; under a rule, its
 * record. The shop shows the tower as authored; the status shows it as it is now.
 * No Swing, no live tower; pure but for the cache a sheet built every frame keeps its parts in.
 */
public final class TowerSheetText {

    static final String PLACING_HINT = "Click a free cell to build it. Esc cancels.";

    private TowerSheetText() {
    }

    /**
     * The sheet while placing: price, authored stats, whom it targets, what its tiers give free and what it may buy,
     * what it does and when to build it, then how to place it and how to stop.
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
        lines.add(title(tower, TermNumbers.cash(tower.price())));
        lines.add(new SheetLine.Gap());
        lines.addAll(TowerStatText.catalog(tower));
        lines.addAll(TowerStatText.gives(tower));
        targets(tower).ifPresent(lines::add);
        List<SheetLine> rows = new ArrayList<>();
        namesRow("Free", tower.free().stream().map(TermText::of).toList()).ifPresent(rows::add);
        namesRow("To buy", tower.toBuy()).ifPresent(rows::add);
        section(lines, rows);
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
     * A placed tower: current stats, whom it targets, its perks and its gauges (what it holds in places, its abilities
     * with their bars, its tank, its magazine), buffs, debuffs and applies, then its record.
     */
    public static InfoSheet status(TowerInspection tower) {
        return status(tower, new TowerSheetCache());
    }

    /** {@link #status(TowerInspection)}, with what came out the same in the last sheet {@code cache} built taken from it. */
    public static InfoSheet status(TowerInspection tower, TowerSheetCache cache) {
        List<SheetLine> lines = new ArrayList<>();
        lines.add(title(tower, ""));
        lines.add(new SheetLine.Gap());
        lines.addAll(cache.statRows().of(TowerStatText.breakdowns(tower), TowerStatText::live));
        lines.addAll(TowerStatText.gives(tower));
        targets(tower).ifPresent(lines::add);
        List<SheetLine> loaded = new ArrayList<>();
        iconRow("Perks", cache.perks().of(PerkIconText.PerkBasis.of(tower), PerkIconText::icons)).ifPresent(loaded::add);
        tower.counts().forEach(count -> loaded.add(countRow(count)));
        tower.abilities().forEach(ability -> loaded.add(abilityRow(ability)));
        tower.tank().ifPresent(tank -> loaded.add(tankRow(tank)));
        tower.magazine().ifPresent(magazine -> loaded.add(MagazineText.row(magazine)));
        section(lines, loaded);
        List<SheetLine> held = new ArrayList<>();
        iconRow("Buffs", ConditionIconText.icons(tower, Side.BUFF)).ifPresent(held::add);
        iconRow("Debuffs", ConditionIconText.icons(tower, Side.DEBUFF)).ifPresent(held::add);
        iconRow("Applies", cache.applies().of(tower.applies(), TowerSheetText::appliesIcons)).ifPresent(held::add);
        iconRow("Carries", tower.carries().stream().map(TowerSheetText::carriedIcon).toList()).ifPresent(held::add);
        section(lines, held);
        lines.add(new SheetLine.Divider());
        lines.add(Row.plain(Glyph.FILLED_DIAMOND, "XP", TermNumbers.number(tower.xp())));
        lines.add(Row.plain(Glyph.SKULL, "Kills", TermNumbers.number(tower.kills()) + " · "
                + TermNumbers.number(DamageUnits.inPoints(tower.damageDealt()))).withGloss("dmg", ""));
        return new InfoSheet(lines);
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

    private static SheetLine.TowerHeader title(TowerInspection tower, String value) {
        return new SheetLine.TowerHeader(TowerBodyLooks.lookFor(tower.type()),
                tower.name() + " tower", value);
    }

    private static Optional<SheetLine> targets(TowerInspection tower) {
        return tower.targeting().isEmpty() ? Optional.empty()
                : Optional.of(Row.plain(Glyph.DOT, "Targets", tower.targeting()));
    }

    /** {@code label}, then {@code names} with a comma between each two; nothing when there are none. */
    private static Optional<SheetLine> namesRow(String label, List<TermText> names) {
        return names.isEmpty() ? Optional.empty()
                : Optional.of(SheetLine.Sentence.of(TermText.of(label + ": ").plus(TermText.join(", ", names))));
    }

    private static Optional<SheetLine> iconRow(String label, List<SheetIcon> icons) {
        return icons.isEmpty() ? Optional.empty() : Optional.of(new SheetLine.IconRow(label, icons));
    }

    /** An ability and its bar; its hover gives the bar in units, what a cast costs and what the ability does. */
    private static SheetLine.AbilityRow abilityRow(AbilityState state) {
        Ability ability = state.ability();
        AbilityBar bar = state.bar();
        IconFace face = TermLooks.faceOf(ability.term());
        IconFace currency = TermLooks.faceOf(ability.currency());
        float fill = bar.fill().inUnits();
        List<SheetLine> rows = new ArrayList<>();
        rows.add(Row.faced(currency, ability.currency().title(),
                TermNumbers.number(fill) + " / " + TermNumbers.whole(bar.capacity())));
        rows.add(Row.plain(Glyph.DOT, "Cost", TermNumbers.whole(bar.cost())));
        InfoSheet hover = TermSheets.of(ability.term(), ability.term().describe(), rows);
        return new SheetLine.AbilityRow(face, ability.term().title(), currency, bar.capacity(), bar.cost(), fill,
                new SheetTooltip(TooltipKey.ofTerm("ability", ability.term()), hover));
    }

    /**
     * A count in its places; its hover says what it holds of how many, how long until the unit that goes next goes, each
     * kind of unit it holds with how many, opening what that kind is, and the count's own numbers.
     */
    private static SheetLine.CountRow countRow(HeldCount count) {
        TowerBuffState state = count.state();
        Term term = state.term();
        List<SheetLine> rows = new ArrayList<>();
        rows.add(Row.plain(Glyph.DOT, "Holds", count.units().size() + " / " + count.places()));
        state.remainingTicks().ifPresent(ticks -> rows.add(Row.plain(Glyph.DOT, "Next goes in",
                TermNumbers.number(ticks / (float) TickRate.TICKS_PER_SECOND)).withGloss("s", "")));
        Map<Term, Integer> kinds = new LinkedHashMap<>();
        count.units().stream().filter(unit -> unit != term).forEach(unit -> kinds.merge(unit, 1, Integer::sum));
        kinds.forEach((kind, held) -> rows.add(Row.faced(TermLooks.faceOf(kind), kind.title(), TermNumbers.number(held))
                .withTooltip(TooltipKey.ofTerm("held", kind), TermSheets.of(kind, kind.describe(), List.of()))));
        rows.addAll(TowerStatText.live(state.stats()));
        return new SheetLine.CountRow(TermLooks.faceOf(term), term.title(),
                count.units().stream().map(TermLooks::faceOf).toList(), count.places(), count.fading(), count.coming(),
                new SheetTooltip(TooltipKey.ofTerm("count", term), TermSheets.of(term, state.detail(), rows)));
    }

    private static SheetLine.FillRow tankRow(TankLevel tank) {
        TowerTerm fuel = tank.fuel();
        IconFace face = TermLooks.faceOf(fuel);
        return new SheetLine.FillRow(face, fuel.title(), tank.held(), tank.capacity(), tank.most(), tank.perSecond(),
                tankTone(fuel, face),
                new SheetTooltip(TooltipKey.ofTerm("tank", fuel),
                        TermSheets.of(fuel, fuel.describe(), List.of())));
    }

    /** The colour a tank of {@code fuel} fills in on the board: the fire it burns as. */
    private static ColorRole tankTone(TowerTerm fuel, IconFace face) {
        if (fuel == TowerTerm.DAEMONS_BLOOD) {
            return Palette.TOWER_TANK_SOUL;
        }
        return fuel == TowerTerm.YETIS_BREATH ? Palette.TOWER_TANK_COLD : face.tone();
    }

    private static List<SheetIcon> appliesIcons(List<AppliedEffect> applies) {
        return applies.stream().map(TowerSheetText::appliesIcon).toList();
    }

    private static SheetIcon carriedIcon(Term term) {
        return new SheetIcon(TermLooks.faceOf(term), TooltipKey.ofTerm("carries", term),
                TermSheets.of(term, term.describe(), List.of()));
    }

    private static SheetIcon appliesIcon(AppliedEffect applied) {
        List<SheetLine> rows = new ArrayList<>();
        rows.add(new SheetLine.Divider());
        applied.sources().forEach(source -> rows.add(SheetLine.Sentence.of(
                TermText.of(source.name() + ": ").plus(source.how()).asSentence())));
        return new SheetIcon(TermLooks.faceOf(applied.term()), TooltipKey.ofTerm("applies", applied.term()),
                TermSheets.of(applied.term(), applied.term().describe(), rows));
    }
}
