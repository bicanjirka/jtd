package td.ui.render;

/**
 * The scene in which a stage of a place comes that turns it over: told where the round before it was played to its end,
 * and by nothing that holds a round up, so a round sent early runs what is left of it out.
 *
 * @param before  the stage it turns from
 * @param seconds how far it has run on the game's own clock; it goes on counting once the scene is over
 */
public record PlaceScene(PlaceStage before, double seconds) {

    /** Whether the roads turn with it: another act begins. */
    public boolean turnsRoads(PlaceStage to) {
        return this.before.act() != to.act();
    }
}
