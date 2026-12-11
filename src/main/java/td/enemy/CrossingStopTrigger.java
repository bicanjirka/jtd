package td.enemy;

/**
 * Fires while its mob waits to open at a crossing its {@link CrossingStopRule} stops it at: kept from it by what holds
 * it, it opens once free, unless it has walked on by then.
 */
public record CrossingStopTrigger() implements AbilityTrigger {

    @Override
    public Occasion occasion() {
        return Occasion.RECURS;
    }
}
