package td.enemy;

/** Fires once for every Freeze that lands on this mob, even while it holds it: one kept out fires nothing. */
public record OnFreezeTrigger() implements AbilityTrigger {

    @Override
    public Occasion occasion() {
        return Occasion.EVENT;
    }

    @Override
    public boolean evenWhileHeld() {
        return true;
    }
}
