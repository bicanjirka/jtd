package td.ui.sheet;

import td.ui.render.SheetTooltip;

import java.awt.Rectangle;

/** A part of a source the pointer rests on, in the source's coordinates, and the tooltip it opens. */
public record TooltipSpot(SheetTooltip tooltip, Rectangle bounds) {

    public TooltipSpot {
        bounds = new Rectangle(bounds);
    }
}
