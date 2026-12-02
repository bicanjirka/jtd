package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyRimDraw;

import java.util.List;
import java.util.Set;

/** Describes the rim a boon lays along a live enemy's edge. Returns {@code null} when there is nothing to draw. */
final class EnemyRimFrameBuilder {

    /**
     * The boons, the one that changes most what a tower can do to its carrier first: a body wears one rim, so two would
     * never read apart.
     */
    static final List<EffectKind> BOONS_STRONGEST_FIRST = List.of(EffectKind.UNYIELDING, EffectKind.HASTENED,
            EffectKind.SPELLPROOF, EffectKind.RESOLVE, EffectKind.SPRINTING);

    private EnemyRimFrameBuilder() {
    }

    /**
     * The rim of the strongest boon {@code mob} holds. It is part of the body's solid picture, so it shows as much as the
     * solid body does: none of it on a hidden enemy's ghost.
     */
    static EnemyRimDraw rim(DefinedEnemyMob mob, Set<EffectKind> active, EnemyBodyDraw body, EnemyStatusSpot at) {
        for (EffectKind boon : BOONS_STRONGEST_FIRST) {
            if (active.contains(boon)) {
                return new EnemyRimDraw(body, EnemyFrameBuilder.markerLookFor(boon), at.visibility(), true);
            }
        }
        return null;
    }
}
