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
import java.util.List;
import java.util.stream.Stream;

/**
 * What an enemy is and does of its own: its affixes, its traits, dimmed while they do not work, its abilities and what
 * it is immune to, each opening what it means on this enemy. Pure.
 */
final class EnemyTraitText {

    private EnemyTraitText() {
    }

    /** All of it as one row's faces. */
    static List<SheetIcon> icons(EnemyInspection inspection) {
        return Stream.of(affixes(inspection), traits(inspection.traitEntries()), abilities(inspection.abilityEntries()),
                keptOut(inspection)).flatMap(List::stream).map(TitledIcon::icon).toList();
    }

    /** All of it as groups with titles, what it has apart from what it does and from what it is immune to; no empty group. */
    static List<SheetLine> groups(EnemyInspection inspection) {
        List<TraitEntry> entries = inspection.traitEntries();
        List<TitledIcon> traits = traits(entries);
        List<TitledIcon> has = new ArrayList<>(affixes(inspection));
        List<TitledIcon> immune = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            (entries.get(i).immune() ? immune : has).add(traits.get(i));
        }
        immune.addAll(keptOut(inspection));
        return Stream.of(new SheetLine.TermGroup("Traits", has),
                        new SheetLine.TermGroup("Abilities", abilities(inspection.abilityEntries())),
                        new SheetLine.TermGroup("Immune to", immune))
                .filter(group -> !group.terms().isEmpty()).<SheetLine>map(group -> group).toList();
    }

    private static List<TitledIcon> affixes(EnemyInspection inspection) {
        return inspection.affixes().stream().map(EnemyTraitText::affix).toList();
    }

    /** An affix, opening what it does and, as faces, what it adds. */
    private static TitledIcon affix(EnemyInspection.AffixEntry entry) {
        List<SheetIcon> added = Stream.concat(traits(entry.traits()).stream(), abilities(entry.abilities()).stream())
                .map(TitledIcon::icon).toList();
        List<SheetLine> more = added.isEmpty() ? List.of() : List.of(new SheetLine.IconRow("Adds", added));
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
                .filter(immunity -> inspection.traitEntries().stream()
                        .noneMatch(entry -> entry.immune() && entry.term() == immunity.kind()))
                .flatMap(immunity -> immunity.keptOutBy().map(keeper -> keptOut(immunity.kind(),
                        TermText.format("immune to {} while it has {}", immunity.kind(), keeper))).stream())
                .toList();
    }

    private static TitledIcon keptOut(EffectKind kind, TermText why) {
        return new TitledIcon(new SheetIcon(TermLooks.faceOf(kind).withWard(IconFace.Ward.IMMUNE),
                TooltipKey.ofTerm("immune", kind), TermSheets.of(kind, why, List.of())), kind.title());
    }
}
