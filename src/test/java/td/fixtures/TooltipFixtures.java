package td.fixtures;

import td.ui.sheet.TooltipDelays;

/** Tooltip values for tests that open and close tooltips themselves. */
public final class TooltipFixtures {

    /** No timer opens or closes a tooltip for the test, while it runs or after. */
    public static final TooltipDelays NEVER = new TooltipDelays(Integer.MAX_VALUE, Integer.MAX_VALUE);

    private TooltipFixtures() {
    }
}
