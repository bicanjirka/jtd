package td.ui.enemy;

import td.effect.EffectKind;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyHoldDraw;

import java.util.List;
import java.util.Set;

/**
 * Describes what grips a live enemy from outside while a status holds it: what lies at its feet or behind it, drawn
 * before its body. Returns {@code null} when there is nothing to draw.
 */
final class EnemyHoldFrameBuilder {

    /** Every kind that grips from outside, each drawn on its own, so a body held twice shows both. */
    static final List<EffectKind> HOLDS = List.of(EffectKind.TARRED, EffectKind.ANCHORED, EffectKind.DRAGGED);

    private EnemyHoldFrameBuilder() {
    }

    /** What {@code kind} grips the body with, if it holds it. */
    static EnemyHoldDraw hold(Set<EffectKind> active, EffectKind kind, EnemyBodyDraw body,
                              EnemyStatusSpot at) {
        if (!active.contains(kind)) {
            return null;
        }
        return new EnemyHoldDraw(EnemyFrameBuilder.markerLookFor(kind), body, 1f, at.seed(), at.seconds(), at.signAlpha());
    }
}
