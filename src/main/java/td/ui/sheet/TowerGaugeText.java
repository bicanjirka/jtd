package td.ui.sheet;

import td.stat.StatBreakdown;
import td.term.Term;
import td.term.TermNumbers;
import td.tower.HeldCount;
import td.tower.TowerBuffState;
import td.tower.TowerInspection;
import td.tower.TowerStat;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityBar;
import td.tower.ability.AbilityState;
import td.tower.scorcher.TankLevel;
import td.ui.render.ColorRole;
import td.ui.render.GaugeReadout;
import td.ui.render.IconFace;
import td.ui.render.InfoSheet;
import td.ui.render.Palette;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** What a placed tower holds and fills, a gauge each: what it holds in places, its tank, its magazine, its spells. Pure. */
final class TowerGaugeText {

    /** The stat that says how many places a count has. */
    private static final Map<Term, TowerStat> PLACES = Map.of(TowerTerm.STEADY_AIM, TowerStat.AIM_STACKS,
            TowerTerm.NEST, TowerStat.NEST_CAPACITY);

    private TowerGaugeText() {
    }

    static List<SheetLine> gauges(TowerInspection tower) {
        List<SheetLine> gauges = new ArrayList<>();
        tower.counts().forEach(count -> gauges.add(count(count, limit(tower, placesOf(count)))));
        tower.tank().ifPresent(tank -> gauges.add(tank(tank, limit(tower, Optional.of(TowerStat.TANK)))));
        tower.magazine().ifPresent(magazine -> gauges.add(MagazineText.gauge(magazine)));
        tower.abilities().forEach(ability -> gauges.add(ability(ability)));
        return gauges;
    }

    /** The stats {@code tower}'s gauges say themselves: each is in its gauge's hover and needs no row. */
    static Set<TowerStat> said(TowerInspection tower) {
        Set<TowerStat> said = EnumSet.noneOf(TowerStat.class);
        tower.counts().forEach(count -> placesOf(count).ifPresent(said::add));
        tower.tank().ifPresent(_ -> said.add(TowerStat.TANK));
        return said;
    }

    private static Optional<TowerStat> placesOf(HeldCount count) {
        return Optional.ofNullable(PLACES.get(count.state().term()));
    }

    /** {@code stat}'s own row for a gauge's hover, opening what made it. */
    private static List<SheetLine> limit(TowerInspection tower, Optional<TowerStat> stat) {
        List<StatBreakdown> found = TowerStatText.breakdowns(tower).stream()
                .filter(breakdown -> stat.filter(breakdown.stat()::equals).isPresent()).toList();
        return TowerStatText.live(found);
    }

    /**
     * An ability and its bar; its hover gives the bar in units, what a cast costs and what the ability does. The player's
     * own holds one cast and no more, so its bar is that long.
     */
    private static SheetLine.Gauge ability(AbilityState state) {
        Ability ability = state.ability();
        AbilityBar bar = state.bar();
        IconFace face = TermLooks.faceOf(ability.term());
        IconFace currency = TermLooks.faceOf(ability.currency());
        int holds = ability.byPlayer() ? bar.cost() : bar.capacity();
        // Down to a tenth, so it never reads as ready before it is.
        float fill = (float) Math.floor(bar.fill().inUnits() * 10f) / 10f;
        int casts = (int) (fill / bar.cost());
        String says = casts == 0 ? TermNumbers.number(fill) + " / " + bar.cost() : casts == 1 ? "ready" : "ready x" + casts;
        List<SheetLine> rows = new ArrayList<>();
        rows.add(Row.faced(currency, ability.currency().title(), TermNumbers.number(fill) + " / " + holds));
        rows.add(Row.plain(Glyph.DOT, "Cost", TermNumbers.whole(bar.cost())));
        InfoSheet hover = TermSheets.of(ability.term(), ability.term().describe(), rows);
        return new SheetLine.Gauge(face, ability.term().title(), GaugeReadout.Meter.of(face.tone(), fill / holds, says)
                .withUnits(new GaugeReadout.Units(currency, holds, bar.cost(), casts > 0)),
                new SheetTooltip(TooltipKey.ofTerm("ability", ability.term()), hover));
    }

    /**
     * A count in its places; its hover says what it holds of how many, how long until the unit that goes next goes, each
     * kind of unit it holds with how many, opening what that kind is, and the count's own numbers.
     */
    private static SheetLine.Gauge count(HeldCount count, List<SheetLine> limit) {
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
        rows.addAll(limit);
        rows.addAll(TowerStatText.live(state.stats()));
        return new SheetLine.Gauge(TermLooks.faceOf(term), term.title(),
                new GaugeReadout.Cells(count.units().stream().map(TermLooks::faceOf).toList(), count.places(), count.fading(),
                        count.coming()),
                new SheetTooltip(TooltipKey.ofTerm("count", term), TermSheets.of(term, state.detail(), rows)));
    }

    /** A tank and what the next second takes from it or brings. */
    private static SheetLine.Gauge tank(TankLevel tank, List<SheetLine> limit) {
        TowerTerm fuel = tank.fuel();
        IconFace face = TermLooks.faceOf(fuel);
        float next = Math.clamp((tank.held() + tank.perSecond()) / tank.capacity(), 0f, 1f);
        return new SheetLine.Gauge(face, fuel.title(), GaugeReadout.Meter.of(tankTone(fuel, face), tank.share(),
                TermNumbers.whole(tank.held()) + " / " + TermNumbers.whole(tank.capacity())).withNext(next),
                new SheetTooltip(TooltipKey.ofTerm("tank", fuel), TermSheets.of(fuel, fuel.describe(), limit)));
    }

    /** The colour a tank of {@code fuel} fills in on the board: the fire it burns as. */
    private static ColorRole tankTone(TowerTerm fuel, IconFace face) {
        if (fuel == TowerTerm.DAEMONS_BLOOD) {
            return Palette.TOWER_TANK_SOUL;
        }
        return fuel == TowerTerm.YETIS_BREATH ? Palette.TOWER_TANK_COLD : face.tone();
    }
}
