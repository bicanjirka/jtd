package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyRimDraw;

import java.util.Set;

/** Describes the rim a boon lays along a live enemy's edge. Returns {@code null} when there is nothing to draw. */
final class EnemyRimFrameBuilder {

    private EnemyRimFrameBuilder() {
    }

    /** Nothing builds one yet. */
    static EnemyRimDraw rim(DefinedEnemyMob mob, Set<EffectKind> active, EnemyBodyDraw body, EnemyStatusSpot at) {
        return null;
    }
}
