package td.ui.sheet;

import td.stat.StatBreakdown;
import td.stat.StatTerm;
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
import td.tower.ability.Cooldown;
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
import java.util.stream.Collectors;

/** What a placed tower holds and fills, a gauge each: what it holds in places, its tank, its magazine, its spells. Pure. */
final class TowerGaugeText {

    /** The stat that says how many places a count has. */
    private static final Map<Term, TowerStat> PLACES = Map.of(TowerTerm.STEADY_AIM, TowerStat.AIM_STACKS,
            TowerTerm.NEST, TowerStat.NEST_CAPACITY);

    private TowerGaugeText() {
    }

    static List<SheetLine> gauges(TowerInspection tower, TowerSheetCache cache) {
        Set<TowerStat> said = said(tower);
        Map<StatTerm, List<SheetLine>> stats = cache.gaugeStats().of(TowerStatText.breakdowns(tower).stream()
                .filter(stat -> said.stream().anyMatch(stat.stat()::equals)).toList(), TowerGaugeText::statRows);
        List<SheetLine> gauges = new ArrayList<>();
        tower.counts().forEach(count -> gauges.add(count(count, placesOf(count).map(stats::get).orElse(List.of()))));
        tower.tank().ifPresent(tank -> gauges.add(tank(tank, stats.getOrDefault(TowerStat.TANK, List.of()))));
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

    /** Each stat's own row for a gauge's hover, opening what made it. */
    private static Map<StatTerm, List<SheetLine>> statRows(List<StatBreakdown> stats) {
        return stats.stream().collect(Collectors.toMap(StatBreakdown::stat, stat -> TowerStatText.live(List.of(stat))));
    }

    private static SheetLine.Gauge ability(AbilityState state) {
        return switch (state) {
            case AbilityState.Charging charging -> charging(charging);
            case AbilityState.Cooling cooling -> cooling(cooling);
        };
    }

    /** A spell the player casts and its cooldown; its hover gives the times and what shortens them. */
    private static SheetLine.Gauge cooling(AbilityState.Cooling state) {
        Cooldown cooldown = state.cooldown();
        Term spell = cooldown.spell();
        IconFace face = TermLooks.faceOf(spell);
        List<SheetLine> rows = new ArrayList<>();
        rows.add(Row.plain(Glyph.DOT, "Cooldown", CastGaugeText.tenths(cooldown.ticks())).withGloss("s", ""));
        if (state.totalTicks() != cooldown.ticks()) {
            rows.add(Row.plain(Glyph.DOT, "This time", CastGaugeText.tenths(state.totalTicks())).withGloss("s", ""));
        }
        if (!state.isReady()) {
            rows.add(Row.plain(Glyph.DOT, "Left", CastGaugeText.tenths(state.remainingTicks())).withGloss("s", ""));
        }
        rows.add(SheetLine.Sentence.of(cooldown.shortenedBy().asSentence()));
        return new SheetLine.Gauge(face, spell.title(), GaugeReadout.Meter.of(face.tone(), state.readyShare(),
                state.isReady() ? "ready" : CastGaugeText.inSeconds(state.remainingTicks())),
                new SheetTooltip(TooltipKey.ofTerm("ability", spell), TermSheets.of(spell, spell.describe(), rows)));
    }

    /** An ability and its bar; its hover gives the bar in units, what a cast costs and what the ability does. */
    private static SheetLine.Gauge charging(AbilityState.Charging state) {
        Ability ability = state.ability();
        AbilityBar bar = state.bar();
        IconFace face = TermLooks.faceOf(ability.term());
        IconFace currency = TermLooks.faceOf(ability.currency());
        int holds = bar.capacity();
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
