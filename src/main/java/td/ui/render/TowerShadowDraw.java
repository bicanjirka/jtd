package td.ui.render;

/**
 * The shadow a settled tower casts on the ground at ({@code centerX}, {@code centerY}), as wide as its foundation of
 * {@code tier}, with the sheltering ring of a light it stands in when {@code sanctuary}. It lies in the ground's kept
 * picture, so the frame lists only what that picture depends on.
 */
public record TowerShadowDraw(TowerLook look, int tier, float centerX, float centerY, boolean sanctuary) {

    public static TowerShadowDraw of(TowerSpriteDraw tower) {
        return new TowerShadowDraw(tower.look(), tower.tier(), tower.centerX(), tower.centerY(),
                tower.life().sanctuary());
    }
}
