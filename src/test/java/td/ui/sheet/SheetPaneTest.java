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
    void aWrappedMentionIsHitOnlyOnItsOwnTextOnEachLine() throws BadLocationException {
        SheetPane pane = wrappedMentionPane();
        String text = pane.getDocument().getText(0, pane.getDocument().getLength());
        Rectangle title = pane.modelToView2D(text.indexOf("Zone") + 2).getBounds();
        Rectangle face = pane.modelToView2D(text.indexOf("Dead") + 1).getBounds();
        Rectangle lineStart = pane.modelToView2D(0).getBounds();

        Optional<HoverTarget> onTitle = pane.hoverAt(new Point(title.x, title.y + title.height / 2));
        Optional<HoverTarget> onFace = pane.hoverAt(new Point(face.x + 2, face.y + face.height / 2));
        Optional<HoverTarget> beforeIt = pane.hoverAt(new Point(lineStart.x + 2, face.y + face.height / 2));

        assertThat(onTitle).isPresent();
        assertThat(onFace).isPresent();
        assertThat(onFace.get().key()).isEqualTo(onTitle.get().key());
        assertThat(beforeIt).isEmpty();
    }

    @Test
    void aWrappedMentionLightsEachLineItCoversApart() throws BadLocationException {
        SheetPane pane = wrappedMentionPane();
        String text = pane.getDocument().getText(0, pane.getDocument().getLength());
        Rectangle title = pane.modelToView2D(text.indexOf("Zone") + 2).getBounds();

        List<Rectangle> areas = pane.hoverAt(new Point(title.x, title.y + title.height / 2)).orElseThrow().areas();

        assertThat(areas).hasSize(2);
        assertThat(areas.get(0).y).isLessThan(areas.get(1).y);
        assertThat(areas).noneMatch(area -> area.width >= WIDTH / 2);
    }

    /** A sentence whose mention starts at the end of its first line and wraps its title's second word onto the next. */
    private static SheetPane wrappedMentionPane() throws BadLocationException {
        for (int words = 1; words < 40; words++) {
            SheetPane pane = paneWith(SheetLine.Sentence.of(TermText.of("ab ".repeat(words)).plus(EffectKind.DEAD_ZONE)
                    .plus(" tail")));
            String text = pane.getDocument().getText(0, pane.getDocument().getLength());
            int title = text.indexOf("Zone");
            if (pane.modelToView2D(title).getY() > pane.modelToView2D(text.indexOf("Dead")).getY()) {
                return pane;
            }
        }
        throw new IllegalStateException("No prefix wraps the mention");
    }

    @Test
    void aPointOnPlainTextHitsNothing() {
        SheetPane pane = paneWith(SheetLine.Sentence.of(TermText.of("applies ").plus(EffectKind.UNRAVELED)));

        assertThat(pane.hoverAt(new Point(2, 6))).isEmpty();
    }

    @Test
    void everyIconOfARowIsHoverableNotOnlyThoseInTheLeftHalf() throws BadLocationException {
        List<SheetIcon> icons = Stream.of(EffectKind.CHILL, EffectKind.BURN, EffectKind.POISON, EffectKind.FREEZE,
                        EffectKind.UNRAVELED)
                .map(kind -> new SheetIcon(TermLooks.faceOf(kind), TooltipKey.ofTerm("applies", kind),
                        new InfoSheet(List.of()))).toList();
        SheetLine.IconRow row = new SheetLine.IconRow("Applies", icons);
        SheetPane pane = paneWith(row);
        IconRowLayout layout = IconRowLayout.of(icons.size(), false, WIDTH);
        Rectangle first = pane.modelToView2D(0).getBounds();

        for (int i = 0; i < icons.size(); i++) {
            Point cell = layout.cell(i);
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
