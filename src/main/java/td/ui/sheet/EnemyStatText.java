package td.ui.sheet;

import td.damage.DamageType;
import td.economy.StatusTerm;
import td.effect.EffectKind;
import td.enemy.AbilityEntry;
import td.enemy.AbilityTerm;
import td.enemy.Affix;
import td.enemy.CastStance;
import td.enemy.CastState;
import td.enemy.EnemyInspection;
import td.enemy.StatRows;
import td.enemy.TraitEntry;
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
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Turns an {@link EnemyInspection} into the enemy pane: stat rows, then a bar per spell it takes time to cast,
 * the Traits, Buffs and Debuffs icon rows and its role sentence. Pure: no Swing, no live mob.
 */
public final class EnemyStatText {

    private static final int TIME_LABEL_BELOW_TICKS = Math.round(10 * TickRate.TICKS_PER_SECOND);

    private EnemyStatText() {
    }

    /** The wave-preview hover: identity, full health, its stats, the Traits row and its role sentence. */
    static InfoSheet preview(EnemyInspection inspection, StatWording wording) {
        List<SheetLine> lines = new ArrayList<>();
        lines.add(header(inspection));
        lines.add(new SheetLine.HealthBar(inspection.maxHealth(), inspection.maxHealth(), tallies(inspection),
                Optional.empty()));
        lines.add(new SheetLine.Gap());
        lines.addAll(StatRowText.catalog(breakdowns(inspection, stat -> says(inspection, stat)), wording));
        iconRow("Traits", traitIcons(inspection)).ifPresent(lines::add);
        role(inspection, lines);
        return new InfoSheet(lines);
    }

    /**
     * The live inspector: health and fate, every stat with its breakdown, the dodges, its casts, the three icon rows and
     * the role sentence. Its lines are the same whatever acts on the enemy, a stat that does nothing dimmed and an empty row kept,
     * so nothing moves while the player reads it.
     */
    static InfoSheet live(EnemyInspection inspection, StatWording wording) {
        List<SheetLine> lines = new ArrayList<>();
        lines.add(header(inspection));
        lines.add(new SheetLine.HealthBar(inspection.health(), inspection.maxHealth(), tallies(inspection),
                switch (inspection.fate()) {
                    case ALIVE -> Optional.empty();
                    case KILLED -> Optional.of("Killed");
                    case LEAKED -> Optional.of("Leaked");
                    case HATCHED -> Optional.of("Hatched");
                }).withShields(shieldsOf(inspection)));
        lines.add(new SheetLine.Gap());
        lines.addAll(StatRowText.live(breakdowns(inspection, StatRows::listed), idleStats(inspection)::contains,
                wording));
        Row dodged = Row.plain(Glyph.DOT, "Dodged", TermNumbers.number(inspection.dodges()))
                .withGloss(inspection.dodges() == 1 ? "hit" : "hits", "");
        lines.add(inspection.dodges() > 0 ? dodged : dodged.withTrend(SheetLine.Trend.IDLE));
        List<SheetLine> casts = castRows(inspection);
        if (!casts.isEmpty()) {
            lines.add(new SheetLine.Gap());
            lines.addAll(casts);
        }
        lines.add(new SheetLine.IconRow("Traits", traitIcons(inspection)));
        lines.add(new SheetLine.IconRow("Buffs", effectIcons(inspection, Side.BUFF)));
        lines.add(new SheetLine.IconRow("Debuffs", debuffIcons(inspection)));
        role(inspection, lines);
        return new InfoSheet(lines);
    }

    private static SheetLine.EnemyHeader header(EnemyInspection inspection) {
        return new SheetLine.EnemyHeader(EnemyFrameBuilder.lookFor(inspection.archetype()),
                EnemyBadgeFrameBuilder.badgeFor(inspection.rank()), inspection.name(), inspection.rank());
    }

    private static Optional<SheetLine> iconRow(String label, List<SheetIcon> icons) {
        return icons.isEmpty() ? Optional.empty() : Optional.of(new SheetLine.IconRow(label, icons));
    }

    private static void role(EnemyInspection inspection, List<SheetLine> lines) {
        if (!inspection.description().isEmpty()) {
            lines.add(new SheetLine.Gap());
            lines.add(new SheetLine.Prose(TermText.of(inspection.description())));
        }
    }

    /** What it is worth: the bounty a kill pays and the lives a leak costs, each with its status-bar face. */
    private static List<SheetLine.Tally> tallies(EnemyInspection inspection) {
        return List.of(new SheetLine.Tally(TermLooks.faceOf(StatusTerm.CASH), TermNumbers.number(inspection.bounty())),
                new SheetLine.Tally(TermLooks.faceOf(StatusTerm.LIVES), inspection.takesAllLives() ? "all"
                        : TermNumbers.number(inspection.leakCost().lives())));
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

    private static List<SheetIcon> traitIcons(EnemyInspection inspection) {
        List<SheetIcon> icons = new ArrayList<>();
        for (EnemyInspection.AffixEntry entry : inspection.affixes()) {
            List<SheetIcon> added = entryIcons(entry.traits(), entry.abilities());
            List<SheetLine> more = added.isEmpty() ? List.of() : List.of(new SheetLine.IconRow("Adds", added));
            Affix affix = entry.carried().affix();
            IconFace face = TermLooks.faceOf(affix);
            icons.add(new SheetIcon(face, TooltipKey.ofTerm("affix", affix),
                    TermSheets.headed(face, affix.title(), entry.carried().describe(), more)));
        }
        List<TraitEntry> traits = inspection.traitEntries();
        icons.addAll(entryIcons(traits, inspection.abilityEntries()));
        for (EnemyInspection.Immunity immunity : inspection.immunities()) {
            boolean shown = traits.stream().anyMatch(entry -> entry.immune() && entry.term() == immunity.kind());
            if (immunity.keptOutBy().isEmpty() || shown) {
                continue;
            }
            EffectKind kind = immunity.kind();
            icons.add(new SheetIcon(TermLooks.faceOf(kind).withWard(IconFace.Ward.IMMUNE),
                    TooltipKey.ofTerm("immune", kind),
                    TermSheets.of(kind, TermText.format("immune to {} while it has {}", kind,
                            immunity.keptOutBy().get()), List.of())));
        }
        return icons;
    }

    /** One icon per trait, dimmed while it does not work, then per ability's term, each opening its sentences. */
    private static List<SheetIcon> entryIcons(List<TraitEntry> traits, List<AbilityEntry> abilities) {
        List<SheetIcon> icons = new ArrayList<>();
        for (int i = 0; i < traits.size(); i++) {
            TraitEntry entry = traits.get(i);
            IconFace face = TermLooks.faceOf(entry.term());
            if (entry.immune()) {
                face = face.withWard(IconFace.Ward.IMMUNE);
            }
            if (entry.dormant()) {
                face = face.asFaded();
            }
            icons.add(new SheetIcon(face, TooltipKey.ofTerm("trait", i, entry.term()),
                    TermSheets.of(entry.term(), entry.text(), List.of())));
        }
        List<AbilityTerm> terms = new ArrayList<>();
        for (AbilityEntry entry : abilities) {
            if (!terms.contains(entry.term())) {
                terms.add(entry.term());
            }
        }
        for (AbilityTerm term : terms) {
            List<TermText> sentences = new ArrayList<>();
            for (AbilityEntry entry : abilities) {
                if (entry.term() == term) {
                    sentences.add(entry.text());
                }
            }
            List<SheetLine> more = new ArrayList<>();
            for (TermText sentence : sentences.subList(1, sentences.size())) {
                more.add(SheetLine.Sentence.of(sentence.asSentence()));
            }
            icons.add(new SheetIcon(TermLooks.faceOf(term), TooltipKey.ofTerm("ability", term),
                    TermSheets.of(term, sentences.getFirst(), List.copyOf(more))));
        }
        return icons;
    }

    /** A bar per spell it takes time to cast, kept while it casts nothing, so a cast that starts moves nothing. */
    private static List<SheetLine> castRows(EnemyInspection inspection) {
        List<SheetLine> rows = new ArrayList<>();
        for (int i = 0; i < inspection.casts().size(); i++) {
            CastState cast = inspection.casts().get(i);
            IconFace face = TermLooks.faceOf(cast.term());
            rows.add(new SheetLine.CastRow(cast.stage() == CastState.Stage.SPENT ? face.asFaded() : face,
                    cast.term().title(), cast.fill(), switch (cast.stage()) {
                        case IDLE -> "";
                        case WAITING -> "waiting";
                        case CASTING -> tenths(cast.woundTicks()) + " / " + tenths(cast.cast().windUpTicks()) + " s";
                        case SPENT -> "spent";
                    }, new SheetTooltip(TooltipKey.ofTerm("cast", i, cast.term()), castSheet(cast,
                            inspection.stat(EnemyStat.CAST_SPEED)))));
        }
        return rows;
    }

    /** What a spell does, how long it takes at {@code castSpeed}, where it stands now and what breaks it. */
    private static InfoSheet castSheet(CastState cast, float castSpeed) {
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
        return TermSheets.of(cast.term(), cast.text(), rows);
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
    private static String tenths(float ticks) {
        return TermNumbers.number(Math.round(ticks * 10 / TickRate.TICKS_PER_SECOND) / 10f);
    }

    private static List<SheetIcon> effectIcons(EnemyInspection inspection, Side side) {
        return inspection.effects().stream()
                .filter(effect -> effect.kind().side() == side)
                .map(EnemyStatText::effectIcon)
                .toList();
    }

    private static SheetIcon effectIcon(EnemyInspection.EffectState effect) {
        EffectKind kind = effect.kind();
        IconFace face = TermLooks.faceOf(kind);
        if (effect.faded()) {
            face = face.asFaded();
        }
        if (kind == EffectKind.DRAGGED) {
            face = effect.stacks() > 0 ? face.withCorner(effect.stacks() + "%") : face;
        } else if (kind.maxStacks() > 0 && effect.stacks() > 1) {
            face = face.withCorner(Integer.toString(effect.stacks()));
        }
        if (effect.remainingTicks().isPresent() && effect.clockTicks().isPresent() && effect.clockTicks().getAsInt() > 0) {
            int remaining = effect.remainingTicks().getAsInt();
            face = face.withElapsed(1f - (float) remaining / effect.clockTicks().getAsInt());
        }
        if (effect.remainingTicks().isPresent() && effect.remainingTicks().getAsInt() < TIME_LABEL_BELOW_TICKS) {
            face = face.withBelow((int) Math.ceil(effect.remainingTicks().getAsInt() / (double) TickRate.TICKS_PER_SECOND)
                    + "s");
        }
        if (effect.fullness().isPresent()) {
            face = face.withBar(effect.fullness().getAsDouble());
        } else if (kind == EffectKind.SHIELD) {
            float max = (float) effect.shares().stream().mapToDouble(EnemyInspection.ShareState::max).sum();
            float left = (float) effect.shares().stream().mapToDouble(EnemyInspection.ShareState::amount).sum();
            face = max > 0f ? face.withBar(left / max) : face;
        }
        return new SheetIcon(face, TooltipKey.ofTerm("effect", kind),
                TermSheets.of(kind, kind.describe(), effectRows(effect)));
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
        for (EnemyInspection.ShareState share : effect.shares()) {
            rows.add(kind == EffectKind.SHIELD ? shieldShareRow(share) : healShareRow(share));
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

    private static String timeLeft(EnemyInspection.ShareState share) {
        return share.remainingTicks().isPresent()
                ? TermNumbers.number(share.remainingTicks().getAsInt() / TickRate.TICKS_PER_SECOND) + " s"
                : "until broken";
    }

    /** What the enemy's shields hold, by the damage they take, for the strip under its health. */
    private static SheetLine.Shields shieldsOf(EnemyInspection inspection) {
        float any = 0f;
        float physical = 0f;
        float magic = 0f;
        for (EnemyInspection.EffectState effect : inspection.effects()) {
            if (effect.kind() != EffectKind.SHIELD || effect.faded()) {
                continue;
            }
            for (EnemyInspection.ShareState share : effect.shares()) {
                if (share.restrictedTo().isEmpty()) {
                    any += share.amount();
                } else if (share.restrictedTo().get() == DamageType.PHYSICAL) {
                    physical += share.amount();
                } else {
                    magic += share.amount();
                }
            }
        }
        return new SheetLine.Shields(any, physical, magic);
    }

    private static List<SheetIcon> debuffIcons(EnemyInspection inspection) {
        return effectIcons(inspection, Side.DEBUFF);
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
