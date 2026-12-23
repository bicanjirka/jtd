package td.ui.sheet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import td.effect.EffectKind;
import td.fixtures.EventDispatchThreadExtension;
import td.term.TermText;
import td.ui.paint.TermIconPainter;
import td.ui.render.InfoSheet;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.TooltipKey;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.SecondaryLoop;
import java.awt.Toolkit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(EventDispatchThreadExtension.class)
class SheetPaneTest {

    private static final int WIDTH = 184;

    private static SheetPane paneWith(SheetLine... lines) {
        SheetPane pane = new SheetPane();
        pane.setSize(WIDTH, 200);
        pane.show(new InfoSheet(List.of(lines)), new GlyphPainter(), WIDTH);
        pane.setSize(WIDTH, 200);
        return pane;
    }

    @Test
    void hoverAtFindsTheMentionUnderThePoint() throws BadLocationException {
        SheetPane pane = paneWith(SheetLine.Sentence.of(TermText.of("applies ").plus(EffectKind.UNRAVELED)));
        int title = pane.getDocument().getText(0, pane.getDocument().getLength()).indexOf("Unravel");
        Rectangle box = pane.modelToView2D(title + 2).getBounds();

        Optional<HoverTarget> target = pane.hoverAt(new Point(box.x, box.y + box.height / 2));

        assertThat(target).isPresent();
        assertThat(target.get()).isInstanceOfSatisfying(HoverTarget.Mention.class,
                mention -> assertThat(mention.mention().term()).isEqualTo(EffectKind.UNRAVELED));
    }

    @Test
    void aPointOnPlainTextHitsNothing() {
        SheetPane pane = paneWith(SheetLine.Sentence.of(TermText.of("applies ").plus(EffectKind.UNRAVELED)));

        assertThat(pane.hoverAt(new Point(2, 6))).isEmpty();
    }

    @Test
    void everyIconOfAGroupIsHoverableNotOnlyThoseInTheLeftHalf() throws BadLocationException {
        List<SheetIcon> icons = Stream.of(EffectKind.CHILL, EffectKind.BURN, EffectKind.POISON, EffectKind.FREEZE,
                        EffectKind.UNRAVELED)
                .map(kind -> new SheetIcon(TermLooks.faceOf(kind), TooltipKey.ofTerm("applies", kind),
                        new InfoSheet(List.of()))).toList();
        SheetLine.TermBand band = SheetLine.TermBand.of(SheetLine.BandGroup.faces("Applies", SheetLine.BandGroup.PARTS, icons));
        SheetPane pane = paneWith(band);
        TermBandLayout layout = TermBandLayout.of(List.of(new TermBandLayout.Shape(true, SheetLine.BandGroup.PARTS,
                TermBandLayout.Stand.BARE, Collections.nCopies(icons.size(), 0))), WIDTH);
        Rectangle first = pane.modelToView2D(0).getBounds();

        for (int i = 0; i < icons.size(); i++) {
            Rectangle cell = layout.cell(i);
            Point centre = new Point(first.x + cell.x + TermIconPainter.ROW / 2, first.y + cell.y + TermIconPainter.ROW / 2);

            assertThat(pane.hoverAt(centre)).as("icon %d", i).isPresent();
            assertThat(pane.hoverAt(centre).get().key()).isEqualTo(icons.get(i).key());
        }
    }

    @Test
    void aSheetWrittenOverTheOneShownLeavesAScrolledPaneWhereItWas() {
        SheetPane pane = new SheetPane();
        JScrollPane scroll = new JScrollPane(pane);
        scroll.setSize(WIDTH, 80);
        GlyphPainter renderer = new GlyphPainter();
        pane.show(rowsEndingWith("1", "1"), renderer, WIDTH);
        layOut(scroll);
        settle();
        scroll.getViewport().setViewPosition(new Point(0, 200));

        pane.show(rowsEndingWith("2", "1"), renderer, WIDTH);
        pane.show(rowsEndingWith("2", "3"), renderer, WIDTH);
        layOut(scroll);
        settle();

        assertThat(scroll.getViewport().getViewPosition().y).isEqualTo(200);
    }

    /** A sheet taller than its pane: its first row's value {@code first}, its last row's {@code last}. */
    private static InfoSheet rowsEndingWith(String first, String last) {
        List<SheetLine> rows = new ArrayList<>();
        rows.add(Row.plain(Glyph.DOT, "First", first));
        IntStream.range(0, 30).forEach(i -> rows.add(Row.plain(Glyph.DOT, "Row " + i, "1")));
        rows.add(Row.plain(Glyph.DOT, "Last", last));
        return new InfoSheet(rows);
    }

    /** Lays the scroll pane and its view out, as a shown window would. */
    private static void layOut(JScrollPane scroll) {
        scroll.doLayout();
        scroll.getViewport().doLayout();
    }

    /** Runs what Swing queued on the event thread meanwhile, as the pulse's caller would after it. */
    private static void settle() {
        for (int i = 0; i < 3; i++) {
            SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
            SwingUtilities.invokeLater(loop::exit);
            loop.enter();
        }
    }
}
