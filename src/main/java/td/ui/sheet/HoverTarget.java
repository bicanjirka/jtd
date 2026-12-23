package td.ui.sheet;

import td.term.TermText;
import td.ui.render.InfoSheet;
import td.ui.render.SheetIcon;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;

import java.awt.Rectangle;
import java.util.List;

/** What the pointer rests on in a sheet, where it is, and the tooltip it opens. */
sealed interface HoverTarget {

    TooltipKey key();

    InfoSheet sheet();

    /** In the pane's coordinates; where its tooltip anchors. */
    Rectangle bounds();

    /** What lights up while it is hovered, in the pane's coordinates. */
    default List<Rectangle> areas() {
        return List.of(this.bounds());
    }

    /**
     * A term named in running text.
     *
     * @param bounds the part the pointer is on
     * @param areas  one part per line the mention covers, as it can wrap
     */
    record Mention(TermText.Mention mention, Rectangle bounds, List<Rectangle> areas) implements HoverTarget {

        public Mention {
            bounds = new Rectangle(bounds);
            areas = areas.stream().map(Rectangle::new).toList();
        }

        @Override
        public Rectangle bounds() {
            return new Rectangle(this.bounds);
        }

        @Override
        public List<Rectangle> areas() {
            return this.areas.stream().map(Rectangle::new).toList();
        }

        @Override
        public TooltipKey key() {
            return TooltipKey.ofTerm("term", this.mention.term());
        }

        @Override
        public InfoSheet sheet() {
            return TermSheets.of(this.mention);
        }
    }

    /** One face of an icon row. */
    record Icon(SheetIcon icon, Rectangle bounds) implements HoverTarget {

        public Icon {
            bounds = new Rectangle(bounds);
        }

        @Override
        public TooltipKey key() {
            return this.icon.key();
        }

        @Override
        public InfoSheet sheet() {
            return this.icon.tooltip();
        }
    }

    /**
     * One term of a group, or one key figure.
     *
     * @param bounds the whole line it stands on, so its tooltip opens beside the sheet and not over the next column
     * @param cell   its own face and words
     */
    record Cell(SheetIcon icon, Rectangle bounds, Rectangle cell) implements HoverTarget {

        public Cell {
            bounds = new Rectangle(bounds);
            cell = new Rectangle(cell);
        }

        @Override
        public List<Rectangle> areas() {
            return List.of(new Rectangle(this.cell));
        }

        @Override
        public TooltipKey key() {
            return this.icon.key();
        }

        @Override
        public InfoSheet sheet() {
            return this.icon.tooltip();
        }
    }

    /** A whole line that opens a tooltip. */
    record Row(SheetTooltip tooltip, Rectangle bounds) implements HoverTarget {

        public Row {
            bounds = new Rectangle(bounds);
        }

        @Override
        public TooltipKey key() {
            return this.tooltip.key();
        }

        @Override
        public InfoSheet sheet() {
            return this.tooltip.sheet();
        }
    }
}
