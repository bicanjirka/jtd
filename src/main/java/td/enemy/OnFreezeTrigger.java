package td.enemy;

/** Fires once for every Freeze that lands on this mob, even while it holds it: one kept out fires nothing. */
public record OnFreezeTrigger() implements AbilityTrigger {
}
