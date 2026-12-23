package td.tower.aerie;

import td.path.Vec2;

/**
 * A missile that hit.
 *
 * @param at   where its enemy stood
 * @param tick when it landed
 */
public record MissileHit(Vec2 at, int tick) {
}
