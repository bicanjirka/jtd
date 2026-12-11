package td.ui.render;

/**
 * The half of the Grandmaster's shield that is behind it, or before it: the squares that closed round it.
 *
 * @param against  the damage it keeps out
 * @param left     how much of it hits have left, 0 to 1
 * @param risen    how far it has closed, 0 to 1
 * @param fallen   how far its squares have flown apart, 0 standing to 1 gone
 * @param flash    how bright a hit on it flares, 0 to 1
 */
public record GrandmasterPlatesDraw(float x, float y, float ring, float height, Against against, float left, float risen,
                                    float fallen, float flash, float seconds, float alpha, boolean behind)
        implements GrandmasterBossDraw {

    /** What damage a shield keeps out. */
    public enum Against { PHYSICAL, MAGIC, ALL }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.STANDING;
    }
}
