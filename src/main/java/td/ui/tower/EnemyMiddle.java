package td.ui.tower;

import td.enemy.EnemyMob;
import td.ui.enemy.EnemyExtents;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.render.EnemyBodyDraw;

/**
 * Where an enemy's body stands round its point, for a shot aimed at it: {@code feet} is how far below its point its
 * ground is, {@code lift} how far above its feet the middle of its art is, in pixels.
 */
record EnemyMiddle(float feet, float lift) {

    static EnemyMiddle of(EnemyMob enemy) {
        EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, 1.0);
        float feet = EnemyExtents.of(body.look(), body.rank()).feet() * enemy.getBodyScale();
        return new EnemyMiddle(feet, feet + EnemyExtents.of(body.look(), body.rank()).centre() * enemy.getBodyScale());
    }

    /** How far below its point the middle of its art is, in pixels: above it for a body that stands tall. */
    float below() {
        return this.feet - this.lift;
    }
}
