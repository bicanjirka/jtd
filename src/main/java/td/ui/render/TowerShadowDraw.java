package td.ui.render;

/**
 * The shadow a settled tower casts on the ground at ({@code centerX}, {@code centerY}), as wide as its foundation of
 * {@code tier}, edged by the {@code light} it stands in. It lies in the ground's kept
 * picture, so the frame lists only what that picture depends on.
 */
public record TowerShadowDraw(int tier, float centerX, float centerY, FootingLight light) {

    public static TowerShadowDraw of(TowerSpriteDraw tower) {
        return new TowerShadowDraw(tower.tier(), tower.centerX(), tower.centerY(),
                tower.life().footingLight());
    }
}
