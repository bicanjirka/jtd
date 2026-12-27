package td.ui.sheet;

import td.effect.EffectKind;
import td.enemy.EnemyInspection;
import td.enemy.StatRows;
import td.stat.EnemyStat;
import td.stat.StatBreakdown;
import td.stat.StatWording;
import td.term.Side;
import td.term.TermNumbers;
import td.term.TermText;
import td.ui.enemy.EnemyBadgeFrameBuilder;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.render.IconFace;
import td.ui.render.InfoSheet;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.TooltipKey;
import td.ui.sheet.LivePaneText.Part;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Turns an {@link EnemyInspection} into the enemy pane: stat rows, then a bar per spell it takes time to cast,
 * its groups of terms and its role sentence. Pure: no Swing, no live mob.
 */
public final class EnemyStatText {

    /** More Bleeds than this are counted, not listed, so the tooltip stays on the screen. */
    private static final int MOST_BLEEDS_LISTED = 6;

    private EnemyStatText() {
    }

    /**
     * The preview of an enemy not on the board: identity, what it has, pays and costs, its stats, its terms in groups and
     * its role sentence.
     */
    static InfoSheet preview(EnemyInspection inspection, StatWording wording) {
        List<SheetLine> lines = new ArrayList<>();
        lines.add(header(inspection));
        lines.add(new SheetLine.Gap());
        lines.add(EnemyFigureText.figures(inspection));
        lines.add(new SheetLine.Gap());
        lines.addAll(StatRowText.catalog(breakdowns(inspection, stat -> says(inspection, stat)), wording));
        EnemyTraitText.groups(inspection).forEach(group -> {
            lines.add(new SheetLine.Gap());
            lines.add(group);
        });
        List<SheetLine> role = role(inspection);
        if (!role.isEmpty()) {
            lines.add(new SheetLine.Gap());
            lines.addAll(role);
        }
        return new InfoSheet(lines);
    }

    /**
     * The live inspector: health and fate, every stat with its breakdown, what it is worth, its casts, what it has
     * and is immune to, what is on it, what it has been through and the role sentence. Its lines are the same whatever acts on the enemy, a
     * stat that does nothing dimmed and an empty group kept, so nothing moves while the player reads it.
     */
    static InfoSheet live(EnemyInspection inspection, StatWording wording) {
        List<SheetLine> stats = new ArrayList<>(StatRowText.live(breakdowns(inspection, StatRows::listed),
                idleStats(inspection)::contains, wording));
        stats.addAll(EnemyFigureText.worth(inspection));
        return LivePaneText.of(Map.of(Part.HEADING, List.of(header(inspection)), Part.STANDING, List.of(HealthGaugeText.gauge(inspection)),
                Part.STATS, stats, Part.GAUGES, CastGaugeText.gauges(inspection),
                Part.OWN, EnemyTraitText.ofLive(inspection),
                Part.HOLDING, List.of(HoldingText.onEnemy(effectIcons(inspection, Side.BUFF),
                        effectIcons(inspection, Side.DEBUFF))),
                Part.RECORD, RecordText.of(inspection), Part.DESCRIPTION, role(inspection)));
    }

    private static SheetLine.EnemyHeader header(EnemyInspection inspection) {
        return new SheetLine.EnemyHeader(EnemyFrameBuilder.lookFor(inspection.archetype()),
                EnemyBadgeFrameBuilder.badgeFor(inspection.rank()), inspection.name(), inspection.rank());
    }

    private static List<SheetLine> role(EnemyInspection inspection) {
        return inspection.description().isEmpty() ? List.of()
                : List.of(new SheetLine.Prose(TermText.of(inspection.description())));
    }

    /** The stats {@code which} picks, each with what made it; one nothing broke down reads as unchanged. */
    private static List<StatBreakdown> breakdowns(EnemyInspection inspection, Predicate<EnemyStat> which) {
        List<StatBreakdown> shown = new ArrayList<>();
        for (EnemyStat stat : EnemyStat.values()) {
            float base = inspection.baseStats().get(stat);
            float current = inspection.stat(stat);
            if (which.test(stat)) {
                StatBreakdown breakdown = inspection.breakdowns().get(stat);
                shown.add(breakdown != null ? breakdown
                        : new StatBreakdown(stat, base, List.of(), base, List.of(), current));
            }
        }
        return shown;
    }

    private static boolean says(EnemyInspection inspection, EnemyStat stat) {
        return StatRows.shows(stat, inspection.baseStats().get(stat), inspection.stat(stat));
    }

    /** The stats that say nothing now: at their default, base and current alike. */
    private static Set<EnemyStat> idleStats(EnemyInspection inspection) {
        Set<EnemyStat> idle = EnumSet.noneOf(EnemyStat.class);
        for (EnemyStat stat : EnemyStat.values()) {
            if (!says(inspection, stat)) {
                idle.add(stat);
            }
        }
        return idle;
    }

    private static List<SheetIcon> effectIcons(EnemyInspection inspection, Side side) {
        return inspection.effects().stream()
                .filter(effect -> effect.kind().side() == side)
                .map(effect -> effectIcon(effect, keptOutBy(inspection, effect.kind())))
                .toList();
    }

    private static SheetIcon effectIcon(EnemyInspection.EffectState effect, List<TermText> keepsOut) {
        EffectKind kind = effect.kind();
        IconFace face = TermLooks.faceOf(kind);
        if (effect.faded()) {
            face = face.asFaded();
        }
        if (kind == EffectKind.DRAGGED) {
            face = effect.stacks() > 0 ? face.withCorner(effect.stacks() + "%") : face;
        } else if (effect.stacks() > 1) {
            face = face.withCorner(Integer.toString(effect.stacks()));
        }
        if (effect.remainingTicks().isPresent()) {
            face = TimedFaceText.of(face, effect.remainingTicks().getAsInt(), effect.clockTicks().orElse(0));
        }
        if (effect.fullness().isPresent()) {
            face = face.withBar(effect.fullness().getAsDouble());
        } else if (kind == EffectKind.SHIELD) {
            float max = (float) effect.shares().stream().mapToDouble(EnemyInspection.ShareState::max).sum();
            float left = (float) effect.shares().stream().mapToDouble(EnemyInspection.ShareState::amount).sum();
            face = max > 0f ? face.withBar(left / max) : face;
        }
        List<SheetLine> rows = effectRows(effect);
        if (!keepsOut.isEmpty()) {
            rows.add(SheetLine.Sentence.of(TermText.of("while it lasts, immune to ").plus(TermText.join(", ", keepsOut))
                    .asSentence()));
        }
        return new SheetIcon(face, TooltipKey.ofTerm("effect", kind), TermSheets.of(kind, kind.describe(), rows));
    }

    /** What {@code keeper} keeps out of the enemy now, unless a trait of its own says so already. */
    private static List<TermText> keptOutBy(EnemyInspection inspection, EffectKind keeper) {
        return inspection.immunities().stream().filter(immunity -> immunity.keptOutBy().equals(Optional.of(keeper)))
                .map(EnemyInspection.Immunity::kind).filter(kind -> !EnemyTraitText.isImmune(inspection, kind))
                .map(TermText::of).toList();
    }

    private static List<SheetLine> effectRows(EnemyInspection.EffectState effect) {
        EffectKind kind = effect.kind();
        List<SheetLine> rows = new ArrayList<>();
        if (kind.maxStacks() > 0 && effect.stacks() > 0) {
            rows.add(Row.plain(Glyph.DOT, "Stacks", effect.stacks() + " / " + kind.maxStacks()));
        }
        if (effect.sources() > 0) {
            rows.add(Row.plain(Glyph.DOT, "From", effect.sources() + (effect.sources() == 1 ? " tower" : " towers")));
        }
        effect.fuel().ifPresent(fuel -> rows.add(Row.plain(Glyph.DOT, kind.isFuelPool() ? "Fuel" : "Turns",
                TermNumbers.whole((float) Math.floor(fuel)))));
        String timeLabel = effect.phase().map(phase -> switch (phase) {
            case HELD -> "Held";
            case HOLDING -> "Held for";
            case FADING -> "Next stack lost in";
        }).orElse(kind.isFuelPool() ? "Burns out in"
                : effect.sources() > 0 ? "Next share ends in" : "Time left");
        if (effect.phase().equals(Optional.of(EnemyInspection.CountPhase.HELD))) {
            rows.add(Row.plain(Glyph.DOT, timeLabel, "while its source lasts"));
        } else if (effect.remainingTicks().isPresent()) {
            rows.add(Row.plain(Glyph.DOT, timeLabel,
                    TermNumbers.number(effect.remainingTicks().getAsInt() / TickRate.TICKS_PER_SECOND))
                    .withGloss("s", ""));
        }
        if (kind == EffectKind.BLEEDING) {
            rows.addAll(bleedRows(effect.shares()));
        } else {
            for (EnemyInspection.ShareState share : effect.shares()) {
                rows.add(kind == EffectKind.SHIELD ? shieldShareRow(share) : healShareRow(share));
            }
        }
        if (effect.level() > 0f) {
            rows.add(Row.plain(Glyph.DOT, "Slows", TermNumbers.percent(effect.level())));
        }
        effect.nextShare().ifPresent(share -> rows.add(SheetLine.Sentence.of(
                TermText.of("the next one lasts " + TermNumbers.percent((float) share)).asSentence())));
        effect.letsThrough().ifPresent(share -> rows.add(SheetLine.Sentence.of(TermText.of("while its shell is whole, only "
                + TermNumbers.percent((float) share) + " of each hit gets through").asSentence())));
        return rows;
    }

    /** One source's shield: what it holds of what it was cast with, what it takes, and how long it has. */
    private static Row shieldShareRow(EnemyInspection.ShareState share) {
        String label = share.restrictedTo().map(type -> switch (type) {
            case PHYSICAL -> "Holds physical";
            case MAGIC -> "Holds magic";
        }).orElse("Holds");
        return Row.plain(Glyph.DOT, label, TermNumbers.number(share.amount()) + " / " + TermNumbers.number(share.max()))
                .withGloss("hp", timeLeft(share));
    }

    /** One source's heal: the regeneration it gives, and how long it has. */
    private static Row healShareRow(EnemyInspection.ShareState share) {
        return Row.plain(Glyph.DOT, "Gives", TermNumbers.number(share.amount())).withGloss("hp/s", timeLeft(share));
    }

    /** Each Bleed, what a cell walked costs under it and how long it has: the last ones put on, and how many more there are. */
    private static List<Row> bleedRows(List<EnemyInspection.ShareState> bleeds) {
        int unlisted = Math.max(0, bleeds.size() - MOST_BLEEDS_LISTED);
        List<Row> rows = new ArrayList<>(bleeds.reversed().stream().limit(MOST_BLEEDS_LISTED)
                .map(bleed -> Row.plain(Glyph.DOT, "Costs a cell", TermNumbers.number(bleed.amount())).withGloss("hp", timeLeft(bleed)))
                .toList());
        if (unlisted > 0) {
            rows.add(Row.plain(Glyph.DOT, "Older ones", TermNumbers.number(unlisted)));
        }
        return rows;
    }

    private static String timeLeft(EnemyInspection.ShareState share) {
        return share.remainingTicks().isPresent()
                ? TermNumbers.number(share.remainingTicks().getAsInt() / TickRate.TICKS_PER_SECOND) + " s"
                : "until broken";
    }

    /**
     * The last live sheet, built again only once the enemy reads differently: while the game stands still it is the same
     * frame after frame.
     */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    public static final class LiveCache {

        private final LastBuiltMemo<Basis, InfoSheet> sheet = new LastBuiltMemo<>();

        /** The live sheet of {@code inspection}. */
        public InfoSheet live(EnemyInspection inspection, StatWording wording) {
            return this.sheet.of(new Basis(inspection, wording),
                    basis -> EnemyStatText.live(basis.inspection(), basis.wording()));
        }

        /** All that a live sheet is built from. */
        private record Basis(EnemyInspection inspection, StatWording wording) {
        }
    }
}
