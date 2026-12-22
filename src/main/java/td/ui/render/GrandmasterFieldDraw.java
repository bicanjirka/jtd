package td.ui.render;

import java.util.List;

/**
 * The chequered field round the feet of the Grandmaster and of its order: the same squares of the board wherever they go.
 *
 * @param spent how far the colour its ledger took has run up out of the ground into a shield, 0 to 1
 * @param bright how much its phase lights the squares under the feet, 0 to 1
 * @param finer how much of the finer squares of its last phase shows round the first foot's, 0 to 1
 * @param clock how far round the first foot's squares a hand of light has come, 0 to 1
 */
public record GrandmasterFieldDraw(List<Foot> feet, Ledger ledger, float spent, float bright, float finer, float clock, float alpha) implements GrandmasterBossDraw {

    public GrandmasterFieldDraw {
        feet = List.copyOf(feet);
    }

    /** Where one stands, how far its squares reach, and how bright a hit on it flares in them, 0 to 1. */
    public record Foot(float x, float y, float reach, float flare) {
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
