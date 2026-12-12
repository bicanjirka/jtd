package td.ui.render;

/**
 * Talos fallen to its knees round its feet at ({@code x, y}), as a statue.
 *
 * @param size   how tall it knelt, in board pixels
 * @param facing which way it faces, in radians
 * @param knelt  how far it has sunk to its knees, 0 to 1
 * @param nail   how far the nail has flown out of its ankle, 0 to 1; 1 once it lies
 * @param vein   how much of its vein still glows, 1 to 0 drained
 * @param heat   how hot its bronze still is, in steps from 1 down to 0 cooled
 */
public record TalosDraw(float x, float y, float size, float facing, float knelt, float nail, float vein, float heat)
        implements TalosBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
