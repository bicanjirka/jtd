package td.ui;

import td.damage.DamageType;
import td.economy.StatusTerm;
import td.effect.EffectKind;
import td.enemy.AbilityEntry;
import td.enemy.EnemyInspection;
import td.enemy.StatRows;
import td.enemy.TraitEntry;
import td.stat.EnemyStat;
import td.stat.StatBreakdown;
import td.stat.StatWording;
import td.term.Side;
import td.term.TermNumbers;
import td.term.TermText;
import td.ui.render.IconFace;
import td.ui.render.InfoSheet;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.TooltipKey;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Turns an {@link EnemyInspection} into the enemy pane: stat rows, then the Traits, Buffs and Debuffs icon rows,
 * then its role sentence. Pure: no Swing, no live mob.
 */
final class EnemyStatText {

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
        lines.addAll(StatRowText.catalog(breakdowns(inspection), wording));
        iconRow("Traits", traitIcons(inspection)).ifPresent(lines::add);
        role(inspection, lines);
        return new InfoSheet(lines);
    }

    /** The live inspector: health and fate, stats with breakdowns, the three icon rows, the role sentence. */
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
        lines.addAll(StatRowText.live(breakdowns(inspection), wording));
        if (inspection.dodges() > 0) {
            lines.add(Row.plain(Glyph.DOT, "Dodged", TermNumbers.number(inspection.dodges()))
                    .withGloss(inspection.dodges() == 1 ? "hit" : "hits", ""));
        }
        iconRow("Traits", traitIcons(inspection)).ifPresent(lines::add);
        iconRow("Buffs", effectIcons(inspection, Side.BUFF)).ifPresent(lines::add);
        iconRow("Debuffs", debuffIcons(inspection)).ifPresent(lines::add);
        role(inspection, lines);
        return new InfoSheet(lines);
    }

    private static SheetLine.EnemyHeader header(EnemyInspection inspection) {
        return new SheetLine.EnemyHeader(EnemyFrameBuilder.lookFor(inspection.archetype()),
                EnemyFrameBuilder.badgeFor(inspection.rank()), inspection.name(),
                TermNumbers.titleCase(inspection.rank()));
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
                        : TermNumbers.number(inspection.livesOnLeak())));
    }

    /** Every stat that shows, each with what made it; one nothing broke down reads as unchanged. */
    private static List<StatBreakdown> breakdowns(EnemyInspection inspection) {
        List<StatBreakdown> shown = new ArrayList<>();
        for (EnemyStat stat : EnemyStat.values()) {
            float base = inspection.baseStats().get(stat);
            float current = inspection.stat(stat);
            if (StatRows.shows(stat, base, current)) {
                StatBreakdown breakdown = inspection.breakdowns().get(stat);
                shown.add(breakdown != null ? breakdown
                        : new StatBreakdown(stat, base, List.of(), base, List.of(), current));
            }
        }
        return shown;
    }

    private static List<SheetIcon> traitIcons(EnemyInspection inspection) {
        List<SheetIcon> icons = new ArrayList<>();
        for (EnemyInspection.AffixEntry entry : inspection.affixes()) {
            List<SheetIcon> added = entryIcons(entry.traits(), entry.abilities());
            List<SheetLine> more = added.isEmpty() ? List.of() : List.of(new SheetLine.IconRow("Adds", added));
            icons.add(new SheetIcon(TermLooks.faceOf(entry.affix()), TooltipKey.ofTerm("affix", entry.affix()),
                    TermSheets.of(entry.affix(), entry.affix().describe(), more)));
        }
        List<TraitEntry> traits = inspection.traitEntries();
        icons.addAll(entryIcons(traits, inspection.abilityEntries()));
        for (EnemyInspection.Immunity immunity : inspection.immunities()) {
            boolean shown = traits.stream().anyMatch(entry -> entry.immune() && entry.term() == immunity.kind());
            EffectKind kind = immunity.kind();
            immunity.keptOutBy().filter(_ -> !shown).ifPresent(keptOutBy -> icons.add(new SheetIcon(
                    TermLooks.faceOf(kind).withWard(IconFace.Ward.IMMUNE), TooltipKey.ofTerm("immune", kind),
                    TermSheets.of(kind, TermText.format("immune to {} while it has {}", kind, keptOutBy), List.of()))));
        }
        return icons;
    }

    /** One icon per trait, then per ability, each opening its sentence. */
    private static List<SheetIcon> entryIcons(List<TraitEntry> traits, List<AbilityEntry> abilities) {
        List<SheetIcon> icons = new ArrayList<>();
        for (int i = 0; i < traits.size(); i++) {
            TraitEntry entry = traits.get(i);
            IconFace face = TermLooks.faceOf(entry.term());
            if (entry.immune()) {
                face = face.withWard(IconFace.Ward.IMMUNE);
            }
            icons.add(new SheetIcon(face, TooltipKey.ofTerm("trait", i, entry.term()),
                    TermSheets.of(entry.term(), entry.text(), List.of())));
        }
        for (int i = 0; i < abilities.size(); i++) {
            AbilityEntry entry = abilities.get(i);
            icons.add(new SheetIcon(TermLooks.faceOf(entry.term()), TooltipKey.ofTerm("ability", i, entry.term()),
                    TermSheets.of(entry.term(), entry.text(), List.of())));
        }
        return icons;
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
        return new SheetIcon(barred(timed(face, effect), effect), TooltipKey.ofTerm("effect", kind),
                TermSheets.of(kind, kind.describe(), effectRows(effect)));
    }

    /** {@code face} with the share of its clock gone, and the seconds left under it once they run low. */
    private static IconFace timed(IconFace face, EnemyInspection.EffectState effect) {
        IconFace elapsed = effect.clockTicks().stream().filter(clock -> clock > 0).boxed()
                .flatMap(clock -> effect.remainingTicks().stream()
                        .mapToObj(remaining -> face.withElapsed(1f - (float) remaining / clock)))
                .findFirst().orElse(face);
        return effect.remainingTicks().stream().filter(remaining -> remaining < TIME_LABEL_BELOW_TICKS)
                .mapToObj(remaining -> elapsed.withBelow(
                        (int) Math.ceil(remaining / (double) TickRate.TICKS_PER_SECOND) + "s"))
                .findFirst().orElse(elapsed);
    }

    /** {@code face} with the bar of how full its effect is, or on a shield of what its shares hold. */
    private static IconFace barred(IconFace face, EnemyInspection.EffectState effect) {
        return effect.fullness().stream().mapToObj(face::withBar).findFirst().orElseGet(() -> {
            if (effect.kind() != EffectKind.SHIELD) {
                return face;
            }
            float max = (float) effect.shares().stream().mapToDouble(EnemyInspection.ShareState::max).sum();
            float left = (float) effect.shares().stream().mapToDouble(EnemyInspection.ShareState::amount).sum();
            return max > 0f ? face.withBar(left / max) : face;
        });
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
        effect.fuel().ifPresent(fuel -> rows.add(Row.plain(Glyph.DOT, "Fuel", TermNumbers.whole((float) Math.floor(fuel)))));
        String timeLabel = effect.phase().map(phase -> switch (phase) {
            case HELD -> "Held";
            case HOLDING -> "Held for";
            case FADING -> "Next stack lost in";
        }).orElse(effect.fuel().isPresent() ? "Burns out in"
                : effect.sources() > 0 ? "Next share ends in" : "Time left");
        if (effect.phase().equals(Optional.of(EnemyInspection.CountPhase.HELD))) {
            rows.add(Row.plain(Glyph.DOT, timeLabel, "while its source lasts"));
        } else {
            effect.remainingTicks().ifPresent(remaining -> rows.add(Row.plain(Glyph.DOT, timeLabel,
                    TermNumbers.number(remaining / TickRate.TICKS_PER_SECOND)).withGloss("s", "")));
        }
        for (EnemyInspection.ShareState share : effect.shares()) {
            rows.add(kind == EffectKind.SHIELD ? shieldShareRow(share) : healShareRow(share));
        }
        if (effect.level() > 0f) {
            rows.add(Row.plain(Glyph.DOT, "Slows", TermNumbers.percent(effect.level())));
        }
        effect.nextShare().ifPresent(share -> rows.add(SheetLine.Sentence.of(
                TermText.of("the next one lasts " + TermNumbers.percent((float) share)).asSentence())));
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
        return share.remainingTicks().stream()
                .mapToObj(remaining -> TermNumbers.number(remaining / TickRate.TICKS_PER_SECOND) + " s")
                .findFirst().orElse("until broken");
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
                } else if (share.restrictedTo().equals(Optional.of(DamageType.PHYSICAL))) {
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
}
