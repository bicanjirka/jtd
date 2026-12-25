package td.ui.sheet;

import td.enemy.AbilityTerm;
import td.enemy.CastStance;
import td.enemy.CastState;
import td.enemy.EnemyInspection;
import td.stat.EnemyStat;
import td.term.TermNumbers;
import td.term.TermText;
import td.ui.render.GaugeReadout;
import td.ui.render.IconFace;
import td.ui.render.InfoSheet;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The spells an enemy takes time to cast, a gauge a name, kept while it casts nothing, so a cast that starts moves
 * nothing. Pure.
 */
final class CastGaugeText {

    /** What the player should see first of several casts of one name: the one under way, else the one that comes next. */
    private static final Comparator<CastState> SOONEST = Comparator.<CastState>comparingInt(cast -> switch (cast.stage()) {
        case CASTING -> 0;
        case WAITING -> 1;
        case IDLE -> 2;
        case SPENT -> 3;
    }).thenComparingInt(cast -> cast.nextTicks().orElse(Integer.MAX_VALUE));

    private CastGaugeText() {
    }

    static List<SheetLine> gauges(EnemyInspection inspection) {
        List<SheetLine> gauges = new ArrayList<>();
        for (AbilityTerm term : inspection.casts().stream().map(CastState::term).distinct().toList()) {
            List<CastState> casts = inspection.casts().stream().filter(cast -> cast.term() == term).sorted(SOONEST).toList();
            gauges.add(gauge(casts, inspection.stat(EnemyStat.CAST_SPEED)));
        }
        return gauges;
    }

    /** The first of {@code casts}, all of one name; its hover says what the others do too. */
    private static SheetLine.Gauge gauge(List<CastState> casts, float castSpeed) {
        CastState cast = casts.getFirst();
        IconFace face = TermLooks.faceOf(cast.term());
        List<SheetLine> rows = new ArrayList<>();
        casts.stream().skip(1).map(CastState::text).filter(text -> !text.equals(cast.text())).distinct()
                .forEach(text -> rows.add(SheetLine.Sentence.of(text.asSentence())));
        rows.addAll(rows(cast, castSpeed));
        InfoSheet hover = TermSheets.of(cast.term(), cast.text(), rows);
        return new SheetLine.Gauge(cast.stage() == CastState.Stage.SPENT ? face.asFaded() : face, cast.term().title(),
                GaugeReadout.Meter.of(face.tone(), cast.fill(), says(cast)),
                new SheetTooltip(TooltipKey.ofTerm("cast", cast.term()), hover));
    }

    private static String says(CastState cast) {
        return switch (cast.stage()) {
            case IDLE -> cast.nextTicks().isPresent()
                    ? inSeconds(cast.nextTicks().getAsInt()) : "idle";
            case WAITING -> "waiting";
            case CASTING -> tenths(cast.woundTicks()) + " / " + tenths(cast.cast().windUpTicks()) + " s";
            case SPENT -> "spent";
        };
    }

    /** {@code ticks} from now, in whole seconds, never fewer than are left: "in 12 s". */
    static String inSeconds(int ticks) {
        return "in " + (int) Math.ceil(ticks / (double) TickRate.TICKS_PER_SECOND) + " s";
    }

    /** How long a spell takes at {@code castSpeed}, where it stands now and what breaks it. */
    private static List<SheetLine> rows(CastState cast, float castSpeed) {
        List<SheetLine> rows = new ArrayList<>();
        rows.add(Row.plain(Glyph.DOT, "Cast time", tenths(cast.cast().windUpTicks())).withGloss("s", ""));
        rows.add(Row.plain(Glyph.DOT, "Cast speed", TermNumbers.percent(castSpeed)));
        rows.add(Row.plain(Glyph.DOT, "While casting",
                cast.cast().stance() == CastStance.FOCUSED ? "stands still" : "keeps walking"));
        switch (cast.stage()) {
            case CASTING -> rows.add(castSpeed > 0f ? Row.plain(Glyph.DOT, "Done in",
                    tenths((cast.cast().windUpTicks() - cast.woundTicks()) / castSpeed)).withGloss("s", "")
                    : Row.plain(Glyph.DOT, "Now", "held up"));
            case WAITING -> rows.add(Row.plain(Glyph.DOT, "Now", "waits to be cast"));
            case SPENT -> rows.add(Row.plain(Glyph.DOT, "Now", "spent"));
            case IDLE -> cast.nextTicks().ifPresent(ticks ->
                    rows.add(Row.plain(Glyph.DOT, "Next in", tenths(ticks)).withGloss("s", "")));
        }
        rows.add(SheetLine.Sentence.of(breaking(cast).asSentence()));
        return rows;
    }

    /** What breaks a cast now, and what becomes of it then. */
    private static TermText breaking(CastState cast) {
        List<TermText> breakers = cast.brokenBy().stream().map(TermText::of).toList();
        if (breakers.isEmpty()) {
            return TermText.of("nothing that holds or silences breaks it now");
        }
        TermText first = TermText.join(", ", breakers.subList(0, breakers.size() - 1));
        return TermText.join(" or ", List.of(first, breakers.getLast()))
                .plus(cast.startsOver() ? " breaks it, and it starts over once the enemy is free"
                        : " breaks it, and it waits until it is due again");
    }

    /** {@code ticks} in seconds, to a tenth, so a running time changes no more often than it can be read. */
    static String tenths(float ticks) {
        return TermNumbers.number(Math.round(ticks * 10 / TickRate.TICKS_PER_SECOND) / 10f);
    }
}
