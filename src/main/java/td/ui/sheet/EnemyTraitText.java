package td.ui.sheet;

import td.effect.EffectKind;
import td.enemy.AbilityEntry;
import td.enemy.AbilityTerm;
import td.enemy.Affix;
import td.enemy.EnemyInspection;
import td.enemy.TraitEntry;
import td.term.TermText;
import td.ui.render.IconFace;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.TitledIcon;
import td.ui.render.TooltipKey;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * What an enemy is and does of its own: its affixes, its traits, dimmed while they do not work, its abilities and what
 * it is immune to, each opening what it means on this enemy. Pure.
 */
final class EnemyTraitText {

    private EnemyTraitText() {
    }

    /** What its own traits say of it: what it has, its affixes first, and what it is immune to. */
    private record Own(List<TitledIcon> has, List<TitledIcon> immune) {

        static Own of(EnemyInspection inspection) {
            List<TraitEntry> entries = inspection.traitEntries();
            List<TitledIcon> traits = traits(entries);
            List<TitledIcon> has = new ArrayList<>(affixes(inspection));
            List<TitledIcon> immune = new ArrayList<>();
            for (int i = 0; i < entries.size(); i++) {
                (entries.get(i).immune() ? immune : has).add(traits.get(i));
            }
            return new Own(has, immune);
        }
    }

    /**
     * A live enemy's groups beside each other: what it has, what it does but for the spells whose gauges say so, and what a
     * trait of its own keeps out always. What something on it keeps out for a while is in that thing's hover. No line for
     * one with none of them.
     */
    static List<SheetLine> ofLive(EnemyInspection inspection) {
        Own own = Own.of(inspection);
        List<TitledIcon> does = abilities(inspection.abilityEntries().stream().filter(entry -> inspection.casts().stream()
                .noneMatch(cast -> cast.term() == entry.term())).toList());
        Map<String, List<TitledIcon>> held = new LinkedHashMap<>();
        held.put("Traits", own.has());
        held.put("Abilities", does);
        held.put("Immune to", own.immune().stream().map(EnemyTraitText::unwarded).toList());
        held.values().removeIf(List::isEmpty);
        return held.isEmpty() ? List.of() : List.of(new SheetLine.TermBand(sideBySide(held)));
    }

    /** {@code held} by caption, a part each, what is left over going to the first of those that hold the most. */
    private static List<SheetLine.BandGroup> sideBySide(Map<String, List<TitledIcon>> held) {
        int most = held.values().stream().mapToInt(List::size).max().orElse(0);
        int spare = SheetLine.BandGroup.PARTS - held.size();
        List<SheetLine.BandGroup> groups = new ArrayList<>();
        for (Map.Entry<String, List<TitledIcon>> group : held.entrySet()) {
            int extra = group.getValue().size() == most ? spare : 0;
            spare -= extra;
            groups.add(SheetLine.BandGroup.named(group.getKey(), 1 + extra, group.getValue()));
        }
        return groups;
    }

    /** Whether a trait of the enemy's own keeps {@code kind} out. */
    static boolean isImmune(EnemyInspection inspection, EffectKind kind) {
        return inspection.traitEntries().stream().anyMatch(entry -> entry.immune() && entry.term() == kind);
    }

    /** {@code term} with a plain face, where its group's caption says what the sign of immunity would. */
    private static TitledIcon unwarded(TitledIcon term) {
        SheetIcon icon = term.icon();
        return new TitledIcon(new SheetIcon(icon.face().withWard(IconFace.Ward.NONE), icon.key(), icon.tooltip()), term.title());
    }

    /** All of it as groups with titles, what it has apart from what it does and from what it is immune to; no empty group. */
    static List<SheetLine> groups(EnemyInspection inspection) {
        Own own = Own.of(inspection);
        List<TitledIcon> immune = new ArrayList<>(own.immune());
        immune.addAll(keptOut(inspection));
        return Stream.of(TermGroups.titled("Traits", own.has()), TermGroups.titled("Abilities", abilities(inspection.abilityEntries())),
                TermGroups.titled("Immune to", immune)).flatMap(List::stream).toList();
    }

    private static List<TitledIcon> affixes(EnemyInspection inspection) {
        return inspection.affixes().stream().map(EnemyTraitText::affix).toList();
    }

    /** An affix, opening what it does and what it adds. */
    private static TitledIcon affix(EnemyInspection.AffixEntry entry) {
        List<SheetLine> more = new ArrayList<>(TermGroups.titled("Adds", Stream.concat(traits(entry.traits()).stream(),
                abilities(entry.abilities()).stream()).toList()));
        if (!more.isEmpty()) {
            more.addFirst(new SheetLine.Gap());
        }
        Affix affix = entry.carried().affix();
        IconFace face = TermLooks.faceOf(affix);
        return new TitledIcon(new SheetIcon(face, TooltipKey.ofTerm("affix", affix),
                TermSheets.headed(face, affix.title(), entry.carried().describe(), more)), affix.title());
    }

    /** One per trait, in their order. */
    private static List<TitledIcon> traits(List<TraitEntry> entries) {
        List<TitledIcon> traits = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            TraitEntry entry = entries.get(i);
            IconFace face = TermLooks.faceOf(entry.term());
            if (entry.immune()) {
                face = face.withWard(IconFace.Ward.IMMUNE);
            }
            if (entry.dormant()) {
                face = face.asFaded();
            }
            traits.add(new TitledIcon(new SheetIcon(face, TooltipKey.ofTerm("trait", i, entry.term()),
                    TermSheets.of(entry.term(), entry.text(), List.of())), entry.term().title()));
        }
        return traits;
    }

    /** One per ability's term, opening a sentence for each ability under it. */
    private static List<TitledIcon> abilities(List<AbilityEntry> entries) {
        return entries.stream().map(AbilityEntry::term).distinct().map(term -> ability(term,
                entries.stream().filter(entry -> entry.term() == term).map(AbilityEntry::text).toList())).toList();
    }

    private static TitledIcon ability(AbilityTerm term, List<TermText> sentences) {
        List<SheetLine> more = sentences.stream().skip(1)
                .<SheetLine>map(sentence -> SheetLine.Sentence.of(sentence.asSentence())).toList();
        return new TitledIcon(new SheetIcon(TermLooks.faceOf(term), TooltipKey.ofTerm("ability", term),
                TermSheets.of(term, sentences.getFirst(), more)), term.title());
    }

    /** What something it carries keeps out, unless a trait of its own says so already. */
    private static List<TitledIcon> keptOut(EnemyInspection inspection) {
        return inspection.immunities().stream()
                .filter(immunity -> !isImmune(inspection, immunity.kind()))
                .flatMap(immunity -> immunity.keptOutBy().map(keeper -> keptOut(immunity.kind(),
                        TermText.format("immune to {} while it has {}", immunity.kind(), keeper))).stream())
                .toList();
    }

    private static TitledIcon keptOut(EffectKind kind, TermText why) {
        return new TitledIcon(new SheetIcon(TermLooks.faceOf(kind).withWard(IconFace.Ward.IMMUNE),
                TooltipKey.ofTerm("immune", kind), TermSheets.of(kind, why, List.of())), kind.title());
    }
}
