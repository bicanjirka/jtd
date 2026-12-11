package td.enemy;

/** Fires once, when the mob dies. */
public record OnDeathTrigger() implements AbilityTrigger {

    @Override
    public boolean answersDeath() {
        return true;
    }
}
