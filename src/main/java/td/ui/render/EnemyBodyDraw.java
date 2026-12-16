package td.ui.render;

/**
 * A live enemy's body, position already interpolated.
 *
 * @param headingRadians the way its path runs where it stands, which its being faces
 * @param cloakProgress  from 0 (solid) to 1 (cloaked)
 * @param walked         how far it has walked, in board pixels, which sets where it is in its stride
 * @param cast           how far its cast has wound up, from 0 (not casting) to 1
 * @param body           which of its bodies it wears, by the number its being draws it from; 0 for one with a single body
 */
public record EnemyBodyDraw(EnemyLook look, float x, float y, double headingRadians, float scale,
                            float cloakProgress, RankLook rank, float walked, float cast, int body) implements EnemyDraw {

    /** What a sign on a hidden enemy keeps of itself: faint, never gone. */
    public static final float HIDDEN_SIGN_ALPHA = 0.45f;

    /** A body standing still at rank Grunt, not casting, facing {@code headingRadians}. */
    public static EnemyBodyDraw standing(EnemyLook look, float x, float y, double headingRadians, float scale) {
        return new EnemyBodyDraw(look, x, y, headingRadians, scale, 0f, RankLook.GRUNT, 0f, 0f, 0);
    }

    /** The row it is painted at, where all that is laid on it goes too. */
    public float row() {
        return PlacedDraw.rowOf(this.y, this.scale);
    }
}
