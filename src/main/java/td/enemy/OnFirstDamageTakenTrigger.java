package td.enemy;

/** Fires once, the tick the first damage is observed. */
public record OnFirstDamageTakenTrigger() implements AbilityTrigger {

    @Override
    public Occasion occasion() {
        return Occasion.ONE_EVENT;
    }
}
