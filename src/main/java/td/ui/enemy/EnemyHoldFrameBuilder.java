package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyHoldDraw;
import td.ui.render.MarkerLook;

import java.util.List;
import java.util.Set;

/**
 * Describes what grips a live enemy from outside while a status holds it: what lies at its feet or behind it, drawn
 * before its body, and the frost that clings to a chilled one. Returns {@code null} when there is nothing to draw.
 */
final class EnemyHoldFrameBuilder {

    /** Every kind that grips from outside, each drawn on its own, so a body held twice shows both. */
    static final List<EffectKind> HOLDS = List.of(EffectKind.AMBERED, EffectKind.TARRED, EffectKind.ANCHORED, EffectKind.DRAGGED);

    private EnemyHoldFrameBuilder() {
    }

    /** What {@code kind} grips the body with, if it holds it. */
    static EnemyHoldDraw hold(Set<EffectKind> active, EffectKind kind, EnemyBodyDraw body,
                              EnemyStatusSpot at) {
        if (!active.contains(kind)) {
            return null;
        }
        return new EnemyHoldDraw(EffectMarkerLooks.of(kind), body, 1f, at.middle(), at.hull(), at.seed(),
                at.seconds(), at.signAlpha());
    }

    /** The frost on a chilled body, as deep as the slow, swelling for a moment as it lands and fading as it runs out. */
    static EnemyHoldDraw chill(DefinedEnemyMob mob, Set<EffectKind> active, EnemyBodyDraw body, EnemyStatusSpot at,
                               int gameTime, double interpolationAlpha) {
        if (!active.contains(EffectKind.CHILL)) {
            return null;
        }
        float hull = at.hull() * SignNews.swell(SignNews.landing(mob, EffectKind.CHILL, gameTime, interpolationAlpha));
        return new EnemyHoldDraw(MarkerLook.CHILL, body, EnemyRisingFrameBuilder.fullness(mob, EffectKind.CHILL),
                at.middle(), hull, at.seed(), at.seconds(), at.signAlpha() * (1f - SignNews.ending(mob, EffectKind.CHILL)));
    }
}
