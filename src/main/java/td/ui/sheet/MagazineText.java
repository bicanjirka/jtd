package td.ui.sheet;

import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerStatRow;
import td.tower.TowerTerm;
import td.tower.mortar.HeldShell;
import td.tower.mortar.MagazineView;
import td.tower.mortar.ShellKind;
import td.tower.mortar.ShellProfile;
import td.ui.render.ColorRole;
import td.ui.render.EffectLook;
import td.ui.render.GaugeReadout;
import td.ui.render.InfoSheet;
import td.ui.render.LoadedShell;
import td.ui.render.Palette;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.ui.render.ZoneLook;
import td.ui.tower.ProjectileFrameBuilder;
import td.util.TickRate;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZonePulse;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A magazine as a gauge: the shells it holds, each kind's share of the shots, and the sheet of what a kind does. */
final class MagazineText {

    private MagazineText() {
    }

    /**
     * The shells it holds, front first, beside its face and name, whose hover says what a magazine is with a row per
     * kind it can load and its share of the shots; a shell and a kind's row both open what that kind does.
     */
    static SheetLine.Gauge gauge(MagazineView magazine) {
        Map<HeldShell, SheetTooltip> sheets = new LinkedHashMap<>();
        magazine.profiles().forEach(profile -> sheets.put(new HeldShell(profile.kind(), profile.carried()),
                new SheetTooltip(TooltipKey.of("shell", profile.kind().name()
                        + profile.carried().map(payload -> "+" + payload.name()).orElse("")),
                        shellSheet(profile, magazine.chances().getOrDefault(profile.kind(), 0f)))));
        List<SheetLine.MagazineSlot> slots = magazine.shells().stream()
                .map(lined -> new SheetLine.MagazineSlot(shellOf(lined.shell().kind()),
                        lined.shell().carried().map(MagazineText::shellOf), lined.fromMagazine(),
                        lined.fromMagazine() ? Optional.ofNullable(sheets.get(lined.shell()))
                                : magazine.profileOf(lined.shell()).map(MagazineText::sneakedSheet)))
                .toList();
        List<SheetLine> shares = new ArrayList<>();
        magazine.chances().forEach((kind, share) -> {
            Row row = Row.toned(Glyph.DOT, shareTone(kind), kind.title(), TermNumbers.percent(share));
            shares.add(Optional.ofNullable(sheets.get(new HeldShell(kind, Optional.empty())))
                    .map(sheet -> row.withTooltip(sheet.key(), sheet.sheet())).orElse(row));
        });
        SheetTooltip label = new SheetTooltip(TooltipKey.ofTerm("magazine", TowerTerm.MAGAZINE),
                TermSheets.of(TowerTerm.MAGAZINE, TowerTerm.MAGAZINE.describe(), shares));
        return new SheetLine.Gauge(TermLooks.faceOf(TowerTerm.MAGAZINE), TowerTerm.MAGAZINE.title(),
                new GaugeReadout.Shells(slots, magazine.loading(), magazine.sent(), nextShells(magazine, sheets)), label);
    }

    /**
     * What the shell drawn behind the last one shown may be: a slice per shell in its colour, and a sheet with a row
     * per shell and its chance, each opening what that shell does.
     */
    private static SheetLine.NextShells nextShells(MagazineView magazine, Map<HeldShell, SheetTooltip> sheets) {
        List<SheetLine.NextSlice> slices = magazine.next().stream()
                .map(next -> new SheetLine.NextSlice(shareTone(next.shell().kind()),
                        next.shell().carried().map(MagazineText::shareTone), next.chance()))
                .toList();
        if (slices.isEmpty()) {
            return new SheetLine.NextShells(slices, Optional.empty());
        }
        List<SheetLine> lines = new ArrayList<>();
        lines.add(new SheetLine.Title(Glyph.DOT, Palette.SHELL_NORMAL, "Next shell", ""));
        lines.add(SheetLine.Sentence.of(TermText.of("what the magazine may draw next, behind its last shell; the "
                + "shares under the magazine count every shot over a long run").asSentence()));
        magazine.next().forEach(next -> {
            HeldShell shell = next.shell();
            String title = shell.kind().title() + shell.carried().map(payload -> " + " + payload.title()).orElse("");
            Row row = Row.toned(Glyph.DOT, shareTone(shell.kind()), title, TermNumbers.percent(next.chance()));
            lines.add(Optional.ofNullable(sheets.get(shell)).map(sheet -> row.withTooltip(sheet.key(), sheet.sheet()))
                    .orElse(row));
        });
        return new SheetLine.NextShells(slices, Optional.of(new SheetTooltip(TooltipKey.of("shell", "next"),
                new InfoSheet(lines))));
    }

    /** What one kind of shell does: its hit, flight and blast, its share of the shots, and the effects it leaves. */
    static InfoSheet shellSheet(ShellProfile profile, float share) {
        return shellSheet(profile, Optional.of(share));
    }

    /** A sneaked Normal's sheet: a Normal's with no share of the draws, and that no draw put it there. */
    private static SheetTooltip sneakedSheet(ShellProfile normal) {
        List<SheetLine> lines = new ArrayList<>(shellSheet(normal, Optional.empty()).lines());
        lines.add(SheetLine.Sentence.of(TermText.of(TowerTerm.CARPET_BOMBING)
                .plus(" sneaks it between the shells it loads; it isn't drawn from the magazine").asSentence()));
        return new SheetTooltip(TooltipKey.of("shell", normal.kind().name()
                + normal.carried().map(payload -> "+" + payload.name()).orElse("") + "+sneaked"), new InfoSheet(lines));
    }

    /** {@link #shellSheet(ShellProfile, float)}, with no share row for a shell no draw puts in the magazine. */
    private static InfoSheet shellSheet(ShellProfile profile, Optional<Float> share) {
        ShellKind kind = profile.kind();
        ShellProfile.Blast blast = profile.blast();
        List<SheetLine> rows = new ArrayList<>();
        rows.add(Row.plain(Glyph.DOT, damageLabel(profile.hit().type()), TermNumbers.number(DamageUnits.inPoints(profile.hit().amount())))
                .withGloss("/hit", ""));
        rows.add(Row.plain(Glyph.DOT, "Speed", TermNumbers.number(profile.cellsPerSecond())).withGloss("cells/s", ""));
        rows.add(Row.plain(Glyph.DOT, "Blast radius", TermNumbers.number(blast.coreCells()))
                .withGloss(blast.coreCells() == 1f ? "cell" : "cells", ""));
        if (blast.hasEdge()) {
            rows.add(Row.plain(Glyph.DOT, "Blast edge", TermNumbers.number(blast.edgeCells()))
                    .withGloss("cells", TermNumbers.percent(blast.edgeShare()) + " dmg"));
        }
        profile.ground().ifPresent(ground -> {
            rows.add(Row.plain(Glyph.DOT, "Ground", TermNumbers.number(ground.radiusCells()))
                    .withGloss(ground.radiusCells() == 1f ? "cell" : "cells", ground.lifetimeTicks() == Zone.UNTIL_WAVE_END
                            ? "until the round ends" : seconds(ground.lifetimeTicks())));
            pulseRows(rows, ground.kind(), ground.pulse(), "/pulse");
            ground.kind().marks().ifPresent(mark -> rows.add(Row.faced(TermLooks.faceOf(mark), mark.title(), "")
                    .withGloss("", "while on it")));
        });
        share.ifPresent(drawn -> rows.add(Row.toned(Glyph.DOT, shareTone(kind), "Share", TermNumbers.percent(drawn))));
        profile.carry().ifPresent(carry -> {
            rows.add(SheetLine.Sentence.of(TermText.of("Carries some ").plus(carry.payload().mention()).asSentence()));
            pulseRows(rows, carry.ground(), carry.share(), "/hit");
        });
        if (!blast.applies().isEmpty()) {
            TermText applies = TermText.of("Applies ");
            for (int i = 0; i < blast.applies().size(); i++) {
                applies = (i == 0 ? applies : applies.plus(", ")).plus(blast.applies().get(i));
            }
            rows.add(SheetLine.Sentence.of(applies.asSentence()));
        }
        return kind.term().map(term -> TermSheets.of(term, term.describe(), rows)).orElseGet(() -> {
            List<SheetLine> lines = new ArrayList<>();
            lines.add(new SheetLine.Title(Glyph.DOT, shareTone(kind), kind.title(), ""));
            lines.add(SheetLine.Sentence.of(TermText.of("a plain shell, the one every other kind is measured against")
                    .asSentence()));
            lines.addAll(rows);
            return new InfoSheet(lines);
        });
    }

    /**
     * What {@code pulse} of {@code ground} does, a row each: its fuel for a pool or its magic hit, {@code per} pulse or
     * hit, and what it is on a frozen enemy, the slow it holds and the freeze its pulses count toward.
     */
    private static void pulseRows(List<SheetLine> rows, ZoneKind ground, ZonePulse pulse, String per) {
        String points = TermNumbers.number(DamageUnits.inPoints(pulse.strength()));
        if (pulse.strength() > 0) {
            ground.fuels().ifPresent(pool -> rows.add(Row.faced(TermLooks.faceOf(pool), pool.title(), points)
                    .withGloss(per, "")));
            if (ground.hitsDirectly()) {
                rows.add(Row.plain(Glyph.DOT, damageLabel(DamageType.MAGIC), points).withGloss(per, ""));
            }
            if (pulse.strengthOnFrozen() != pulse.strength()) {
                rows.add(Row.faced(TermLooks.faceOf(EffectKind.FREEZE), "On frozen",
                        TermNumbers.number(DamageUnits.inPoints(pulse.strengthOnFrozen()))).withGloss(per, ""));
            }
        }
        ZonePulse.Slow slow = pulse.slow();
        if (slow.slows()) {
            ground.slows().ifPresent(by -> rows.add(Row.faced(TermLooks.faceOf(by), by.title(),
                    TermNumbers.percent(slow.strength())).withGloss("slow", seconds(slow.holdTicks()))));
        }
        ZonePulse.Freeze freeze = pulse.freeze();
        if (freeze.freezes()) {
            rows.add(Row.faced(TermLooks.faceOf(EffectKind.FREEZE), EffectKind.FREEZE.title(), seconds(freeze.ticks()))
                    .withGloss("", "every " + freeze.pulses() + " pulses"));
        }
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }

    private static String damageLabel(DamageType type) {
        return switch (type) {
            case PHYSICAL -> TowerStatRow.PHYSICAL_DAMAGE.shortName();
            case MAGIC -> TowerStatRow.MAGIC_DAMAGE.shortName();
        };
    }

    private static LoadedShell shellOf(ShellKind kind) {
        return ProjectileFrameBuilder.loadedShellOf(kind.look());
    }

    /** A kind's colour in the magazine's strip: the colour its shell is drawn in. */
    private static ColorRole shareTone(ShellKind kind) {
        return switch (kind) {
            case NORMAL -> Palette.SHELL_NORMAL;
            case HEAVY -> EffectLook.HEAVY;
            case NUKE -> Palette.BLAST_NUKE_RING;
            case NAPALM -> EffectLook.NAPALM;
            case TAR -> ZoneLook.TAR;
            case CRYO -> EffectLook.FROST;
            case FLARE -> ZoneLook.FLARE;
        };
    }
}
