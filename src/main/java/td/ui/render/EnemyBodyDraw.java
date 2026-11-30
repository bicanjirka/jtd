package td.ui.render;

/**
 * A live enemy's body, position already interpolated.
 *
 * @param facingRadians  the way its movement turns it: a spin, a swing, or along its path; a body of one outline faces
 *                       this way
 * @param headingRadians the way its path runs where it stands, which a being faces
 * @param cloakProgress  from 0 (solid) to 1 (cloaked)
 * @param walked         how far it has walked, in board pixels, which sets where it is in its stride
 * @param cast           how far its cast has wound up, from 0 (not casting) to 1
 */
public record EnemyBodyDraw(EnemyLook look, float x, float y, double facingRadians, double headingRadians, float scale,
                            float cloakProgress, RankLook rank, float walked, float cast) implements EnemyDraw {

    /** A body standing still at rank Grunt, not casting, its heading its facing. */
    public static EnemyBodyDraw standing(EnemyLook look, float x, float y, double facingRadians, float scale) {
        return new EnemyBodyDraw(look, x, y, facingRadians, facingRadians, scale, 0f, RankLook.GRUNT, 0f, 0f);
    }
}
