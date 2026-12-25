package td.fixtures;

import td.tower.ability.AbilityState;
import td.tower.ability.AbilityUnits;

/** What an ability's bar holds, for a test of how it charges. */
public final class AbilityFills {

    private AbilityFills() {
    }

    /** What the bar of {@code state} holds; a spell on a cooldown has no bar to read, which fails the test. */
    public static AbilityUnits of(AbilityState state) {
        return switch (state) {
            case AbilityState.Charging charging -> charging.bar().fill();
            case AbilityState.Cooling cooling -> throw new AssertionError("No bar: " + cooling);
        };
    }
}
