package td.ui.sheet;

import td.term.Term;
import td.term.TermText;
import td.tower.AppliedEffect;
import td.tower.TowerInspection;
import td.tower.ability.AbilityState;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.TitledIcon;
import td.ui.render.TooltipKey;

import java.util.ArrayList;
import java.util.List;

/** What a placed tower leaves on enemies, but for its spells, whose gauges say so. Pure. */
final class TowerTermText {

    private TowerTermText() {
    }

    /**
     * All it is built from.
     *
     * @param spells  the spells that have a gauge
     * @param carries what its light carries onto the enemies in it
     */
    record Applied(List<AppliedEffect> applies, List<Term> spells, List<Term> carries) {

        static Applied of(TowerInspection tower) {
            return new Applied(tower.applies(), tower.abilities().stream().map(AbilityState::term).toList(),
                    tower.carries());
        }
    }

    static List<SheetLine> bands(Applied tower) {
        List<SheetLine> bands = new ArrayList<>();
        band(bands, "Applies", tower.applies().stream().filter(applied -> !tower.spells().contains(applied.term()))
                .map(TowerTermText::applied).toList());
        band(bands, "Light carries", tower.carries().stream().map(TowerTermText::carried).toList());
        return bands;
    }

    private static void band(List<SheetLine> bands, String caption, List<TitledIcon> terms) {
        if (terms.isEmpty()) {
            return;
        }
        if (!bands.isEmpty()) {
            bands.add(new SheetLine.Gap());
        }
        bands.add(SheetLine.TermBand.of(SheetLine.BandGroup.named(caption, SheetLine.BandGroup.PARTS, terms)));
    }

    private static TitledIcon carried(Term term) {
        return new TitledIcon(new SheetIcon(TermLooks.faceOf(term), TooltipKey.ofTerm("carries", term),
                TermSheets.of(term, term.describe(), List.of())), term.title());
    }

    private static TitledIcon applied(AppliedEffect applied) {
        List<SheetLine> rows = new ArrayList<>();
        rows.add(new SheetLine.Divider());
        applied.sources().forEach(source -> rows.add(SheetLine.Sentence.of(
                TermText.of(source.name() + ": ").plus(source.how()).asSentence())));
        return new TitledIcon(new SheetIcon(TermLooks.faceOf(applied.term()), TooltipKey.ofTerm("applies", applied.term()),
                TermSheets.of(applied.term(), applied.term().describe(), rows)), applied.term().title());
    }
}
