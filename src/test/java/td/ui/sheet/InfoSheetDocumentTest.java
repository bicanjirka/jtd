package td.ui.sheet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import td.effect.EffectKind;
import td.fixtures.EventDispatchThreadExtension;
import td.term.TermText;
import td.ui.paint.Hud;
import td.ui.paint.TermIconPainter;
import td.ui.render.GaugeReadout;
import td.ui.render.IconFace;
import td.ui.render.InfoSheet;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.ui.render.SheetLine.Glyph;
import td.ui.render.SheetLine.Row;
import td.ui.render.SheetLine.Trend;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;

import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(EventDispatchThreadExtension.class)
class InfoSheetDocumentTest {

    private static StyledDocument layOut(Row... rows) {
        FontMetrics metrics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics()
                .getFontMetrics(new Font(Font.DIALOG, Font.PLAIN, 12));
        return InfoSheetDocument.of(new InfoSheet(List.of(rows)), new InfoSheetDocument.Pen(new GlyphPainter(), 170, metrics), Optional.empty()).document();
    }

    private static Color colourOf(StyledDocument doc, String text) throws BadLocationException {
        int at = doc.getText(0, doc.getLength()).indexOf(text);
        return StyleConstants.getForeground(doc.getCharacterElement(at).getAttributes());
    }

    @Test
    void onlyAValueWorseThanItsBaseTakesAColour() throws BadLocationException {
        StyledDocument doc = layOut(
                Row.plain(Glyph.RING, "Range", "3.2 → 3.7").withTrend(Trend.BETTER),
                Row.plain(Glyph.CHEVRON, "Fire rate", "0.5 → 0.4/s").withTrend(Trend.WORSE),
                Row.plain(Glyph.DOT, "Targets", "first"));

        assertThat(colourOf(doc, "3.2 → 3.7")).isEqualTo(Hud.FOREGROUND);
        assertThat(colourOf(doc, "0.5 → 0.4/s")).isEqualTo(new Color(255, 120, 120));
        assertThat(colourOf(doc, "first")).isEqualTo(Hud.FOREGROUND);
    }

    private static StyledDocument layOutLines(SheetLine... lines) {
        FontMetrics metrics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics()
                .getFontMetrics(new Font(Font.DIALOG, Font.PLAIN, 12));
        return InfoSheetDocument.of(new InfoSheet(List.of(lines)), new InfoSheetDocument.Pen(new GlyphPainter(), 170, metrics), Optional.empty()).document();
    }

    @Test
    void onAWidePaneARunOfStatRowsFillsTheLeftColumnFirstAcrossTheGapsBetweenThem() throws BadLocationException {
        FontMetrics metrics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics()
                .getFontMetrics(new Font(Font.DIALOG, Font.PLAIN, 12));
        InfoSheet sheet = new InfoSheet(List.of(Row.plain(Glyph.RING, "Range", "3"), Row.plain(Glyph.DOT, "Blast", "1"),
                new SheetLine.Gap(), Row.plain(Glyph.CHEVRON, "Fire rate", "2")));

        StyledDocument wide = InfoSheetDocument.of(sheet,
                new InfoSheetDocument.Pen(new GlyphPainter(), SheetBlocks.TWO_COLUMN_WIDTH, metrics), Optional.empty())
                .document();
        StyledDocument narrow = layOutLines(sheet.lines().toArray(SheetLine[]::new));

        List<String> wideLines = wide.getText(0, wide.getLength()).lines().toList();
        assertThat(wideLines).hasSize(2);
        assertThat(wideLines.getFirst()).contains("Range", "Fire rate");
        assertThat(narrow.getText(0, narrow.getLength()).lines()).hasSize(4);
    }

    @Test
    void aMentionIsItsFaceThenItsTitleInItsInk() {
        StyledDocument doc = layOutLines(SheetLine.Sentence.of(TermText.of("applies ").plus(EffectKind.UNRAVELED)));

        Element face = doc.getCharacterElement(doc.getLength() - "Unravel".length() - 1);
        Element title = doc.getCharacterElement(doc.getLength() - 1);
        Object faceRun = face.getAttributes().getAttribute(HoverKey.INSTANCE);
        Object titleRun = title.getAttributes().getAttribute(HoverKey.INSTANCE);
        assertThat(StyleConstants.getIcon(face.getAttributes())).isNotNull();
        assertThat(faceRun).isInstanceOf(HoverRun.MentionRun.class).isSameAs(titleRun);
        assertThat(StyleConstants.getForeground(title.getAttributes()))
                .isEqualTo(TermIconPainter.ink(TermLooks.faceOf(EffectKind.UNRAVELED).tone()));
    }

    @Test
    void aBandOfTermsIsOneEmbeddedIconAsTallAsItsLayout() {
        IconFace face = TermLooks.faceOf(EffectKind.CHILL);
        List<SheetIcon> icons = IntStream.range(0, 7)
                .mapToObj(i -> new SheetIcon(face, TooltipKey.of("effect", "e" + i), new InfoSheet(List.of()))).toList();

        StyledDocument doc = layOutLines(SheetLine.TermBand.of(SheetLine.BandGroup.faces("Debuffs", SheetLine.BandGroup.PARTS, icons)));

        AttributeSet attributes = doc.getCharacterElement(0).getAttributes();
        Icon icon = StyleConstants.getIcon(attributes);
        TermBandLayout layout = ((HoverRun.TermBandRun) attributes.getAttribute(HoverKey.INSTANCE)).layout();
        assertThat(layout.cells()).hasSize(7);
        assertThat(icon.getIconHeight()).isEqualTo(layout.height());
    }

    @Test
    void aGaugeHoversAsOneLineToItsEnd() {
        IconFace face = TermLooks.faceOf(EffectKind.CHILL);
        SheetTooltip tooltip = new SheetTooltip(TooltipKey.of("ability", "bolt"), new InfoSheet(List.of()));

        StyledDocument doc = layOutLines(new SheetLine.Gauge(face, "Bolt", GaugeReadout.Meter.of(face.tone(), 1f, "ready"), tooltip),
                Row.plain(Glyph.DOT, "Targets", "first"));

        Object bar = doc.getCharacterElement(0).getAttributes().getAttribute(HoverKey.INSTANCE);
        Object end = doc.getCharacterElement(1).getAttributes().getAttribute(HoverKey.INSTANCE);
        Object next = doc.getCharacterElement(2).getAttributes().getAttribute(HoverKey.INSTANCE);
        assertThat(bar).isEqualTo(new HoverRun.RowRun(tooltip)).isSameAs(end);
        assertThat(next).isNull();
    }

    @Test
    void aSheetWrittenOverTheOneShownReadsAsTheSameSheetWrittenAlone() {
        FontMetrics metrics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics()
                .getFontMetrics(new Font(Font.DIALOG, Font.PLAIN, 12));
        List<InfoSheet> sheets = List.of(
                sheetOf("3", "1", "5", "applies ", 0.25f),
                sheetOf("4", "1", "6", "applies ", 0.25f),
                sheetOf("4", "1", "6", "applies ", 0.75f),
                sheetOf("4", "2", "6", "now applies ", 0.5f),
                sheetOf("12", "2", "7", "now applies ", 0.5f),
                new InfoSheet(List.of(Row.plain(Glyph.RING, "Range", "4"), new SheetLine.Gap())),
                sheetOf("5", "3", "8", "applies ", 1f));

        for (int width : List.of(170, SheetBlocks.TWO_COLUMN_WIDTH)) {
            InfoSheetDocument.Pen pen = new InfoSheetDocument.Pen(new GlyphPainter(), width, metrics);
            InfoSheetDocument.WrittenSheet shown = InfoSheetDocument.of(sheets.getFirst(), pen, Optional.empty());
            for (InfoSheet next : sheets) {
                shown = InfoSheetDocument.over(shown, next, pen, Optional.empty());

                assertThat(describe(shown.document()))
                        .isEqualTo(describe(InfoSheetDocument.of(next, pen, Optional.empty()).document()));
            }
        }
    }

    /**
     * An odd stat run, a gap, a row that says what it means, a rule, a sentence naming a term, a group, a bar wound
     * up as far as {@code cast} and a last row.
     */
    private static InfoSheet sheetOf(String range, String blast, String kills, String sentence, float cast) {
        IconFace face = TermLooks.faceOf(EffectKind.CHILL);
        return new InfoSheet(List.of(
                Row.plain(Glyph.RING, "Range", range), Row.plain(Glyph.DOT, "Blast", blast),
                Row.plain(Glyph.PIERCE, "Pierce", "1"), new SheetLine.Gap(),
                Row.plain(Glyph.CHEVRON, "Fire rate", "2").withGloss("/s", "per second"),
                new SheetLine.Divider(),
                SheetLine.Sentence.of(TermText.of(sentence).plus(EffectKind.UNRAVELED)),
                SheetLine.TermBand.of(SheetLine.BandGroup.faces("Debuffs", SheetLine.BandGroup.PARTS, List.of(new SheetIcon(face, TooltipKey.of("effect", "e"),
                        new InfoSheet(List.of()))))),
                new SheetLine.Gauge(face, "Winding", GaugeReadout.Meter.of(face.tone(), cast, "idle"), new SheetTooltip(TooltipKey.of("cast", "c"),
                        new InfoSheet(List.of()))),
                Row.plain(Glyph.SKULL, "Kills", kills)));
    }

    /** Every paragraph with its tab stops, and every run in it with its text and what it carries. */
    private static List<String> describe(StyledDocument doc) {
        List<String> lines = new ArrayList<>();
        Element root = doc.getDefaultRootElement();
        for (int p = 0; p < root.getElementCount(); p++) {
            Element paragraph = root.getElement(p);
            lines.add("paragraph " + paragraph.getStartOffset() + "-" + paragraph.getEndOffset() + " "
                    + StyleConstants.getTabSet(paragraph.getAttributes()));
            for (int r = 0; r < paragraph.getElementCount(); r++) {
                Element run = paragraph.getElement(r);
                lines.add("  " + textOf(doc, run) + " " + carried(run.getAttributes()));
            }
        }
        return lines;
    }

    private static int picture(Icon icon) {
        BufferedImage image = new BufferedImage(icon.getIconWidth(), icon.getIconHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        icon.paintIcon(new JLabel(), g2, 0, 0);
        g2.dispose();
        return Arrays.hashCode(image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth()));
    }

    private static String textOf(StyledDocument doc, Element run) {
        try {
            return "'" + doc.getText(run.getStartOffset(), run.getEndOffset() - run.getStartOffset()) + "'";
        } catch (BadLocationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The run's attributes by name; an icon by its size and what it paints, since each writing makes a fresh one. */
    private static String carried(AttributeSet attributes) {
        List<String> carried = new ArrayList<>();
        for (Enumeration<?> names = attributes.getAttributeNames(); names.hasMoreElements(); ) {
            Object name = names.nextElement();
            Object value = attributes.getAttribute(name);
            carried.add(name + "=" + (value instanceof Icon icon ? icon.getIconWidth() + "x" + icon.getIconHeight()
                    + " painting " + picture(icon) : value));
        }
        return carried.stream().sorted().toList().toString();
    }
}
