package td.tower.ability;

import td.term.Term;

/** One ability as it stands now, as the tower's pane and pips show it: what it waits for differs, what they ask does not. */
public sealed interface AbilityState {

    /** What the player calls the ability. */
    Term term();

    /** Whether it may be cast, by its bar or cooldown alone. */
    boolean isReady();

    /** How far toward ready it is, 0 to 1: 1 once it is ready. */
    float readyShare();

    /** An ability that charges with its tower's currency, and its bar now. */
    record Charging(Ability ability, AbilityBar bar) implements AbilityState {

        @Override
        public Term term() {
            return this.ability.term();
        }

        @Override
        public boolean isReady() {
            return this.bar.isReady();
        }

        @Override
        public float readyShare() {
            return this.bar.readyShare();
        }
    }

    /**
     * A spell the player casts, and its cooldown now.
     *
     * @param totalTicks     how long this one lasts: the cooldown's length less what was cut as it started
     * @param remainingTicks how much of it is left; none once the spell is ready
     * @param readySince     the tick it ended on; 0 while it lasts
     */
    record Cooling(Cooldown cooldown, int totalTicks, int remainingTicks, int readySince) implements AbilityState {

        @Override
        public Term term() {
            return this.cooldown.spell();
        }

        @Override
        public boolean isReady() {
            return this.remainingTicks == 0;
        }

        @Override
        public float readyShare() {
            return 1f - this.remainingTicks / (float) this.totalTicks;
        }
    }
}
