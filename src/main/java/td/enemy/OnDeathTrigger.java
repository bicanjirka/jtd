package td.enemy;

/** Fires once, when the mob dies. */
public record OnDeathTrigger() implements AbilityTrigger {

    @Override
    public Occasion occasion() {
        return Occasion.DEATH;
    }
}
