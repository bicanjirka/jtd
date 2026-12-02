package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyHoldDraw;

import java.util.Set;

/** Describes what grips a live enemy from outside while a status holds it. Returns {@code null} when there is nothing to draw. */
final class EnemyHoldFrameBuilder {

    private EnemyHoldFrameBuilder() {
    }

    /** Nothing builds one yet. */
    static EnemyHoldDraw hold(DefinedEnemyMob mob, Set<EffectKind> active, EnemyBodyDraw body, EnemyStatusSpot at) {
        return null;
    }
}
