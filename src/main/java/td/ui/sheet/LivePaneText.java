package td.ui.sheet;

import td.ui.render.InfoSheet;
import td.ui.render.SheetLine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The one order a selected tower's and a selected enemy's panes are read in, and what sets their parts apart. Pure. */
final class LivePaneText {

    private LivePaneText() {
    }

    /** What a pane is made of, from its top down. */
    enum Part {
        HEADING,
        /** How it stands: the one bar that counts most. */
        STANDING,
        STATS,
        GAUGES,
        /** What it is and what it does by itself, whatever acts on it. */
        OWN,
        /** What is on it now. */
        HOLDING,
        /** What it has come to so far. */
        RECORD,
        DESCRIPTION
    }

    /** {@code parts} in their order; one that is missing or empty leaves no trace. */
    static InfoSheet of(Map<Part, List<SheetLine>> parts) {
        List<SheetLine> lines = new ArrayList<>();
        for (Part part : Part.values()) {
            List<SheetLine> group = parts.getOrDefault(part, List.of());
            if (group.isEmpty()) {
                continue;
            }
            switch (part) {
                case HEADING, STANDING -> {
                }
                case RECORD -> lines.add(new SheetLine.Divider());
                case STATS, GAUGES, OWN, HOLDING, DESCRIPTION -> lines.add(new SheetLine.Gap());
            }
            lines.addAll(group);
        }
        return new InfoSheet(lines);
    }
}
