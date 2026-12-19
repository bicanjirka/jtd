package td.ui.tower;

import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Bearing;
import td.tower.Tower;
import td.tower.obelisk.ObeliskTower;
import td.tower.obelisk.ShadowHit;
import td.tower.obelisk.StoneSky;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.EffectLook;
import td.ui.render.RingDraw;
import td.ui.render.RuneMark;
import td.ui.render.ShadowDraw;
import td.ui.render.WardOutlineDraw;
import td.ui.render.ZoneDraw;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Builds what an Obelisk shows over its field: a Hush's rune circle, the knell's ring, the Sundial's veil, the moon's
 * opposite it, and a flash where a shadow strikes.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class ObeliskEffectFrameBuilder {

    /** A Hush's rune circle runs just inside its field's outline. */
    private static final float WARD_INSET_CELLS = 0.07f;
    /** The knell's ring runs out to the field's edge in this long. */
    private static final int KNELL_RING_TICKS = MomentLength.BEAT.ticks();
    /** A strike's flash opens from this share of its reach to all of it as it fades. */
    private static final int STRIKE_TICKS = MomentLength.QUICK.ticks();
    private static final float STRIKE_CELLS = 0.42f;
    private static final float STRIKE_OPENS_FROM = 0.35f;

    private final SharedEffectFrameBuilder frame;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final EnemyRegistry enemies;
    private final List<ZoneDraw> wards = new ArrayList<>();
    /** Each rune-bearing stone's reach this frame: its centre and how far its field or its shadow reaches. */
    private final List<RuneReach> runeReaches = new ArrayList<>();

    ObeliskEffectFrameBuilder(SharedEffectFrameBuilder frame, EnemyRegistry enemies) {
        this.frame = frame;
        this.enemies = enemies;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
    }

    /** The field itself is a ground patch; over it a Hush's rune circle, the knell's ring and the Sundial's veil. */
    void add(Tower tower, ObeliskTower obelisk) {
        float x = tower.getX();
        float y = tower.getY();
        float field = tower.getRangeReal();
        if (obelisk.silences()) {
            this.wards.add(new ZoneDraw(x, y, field - this.scale * WARD_INSET_CELLS, 1f, 0f));
        }
        int rang = obelisk.ticksSinceKnell(this.gameTime);
        if (rang < KNELL_RING_TICKS) {
            float progress = Math.min(1f, (rang + (float) this.interpolationAlpha) / KNELL_RING_TICKS);
            this.frame.add(new RingDraw(ZoneFrameBuilder.fieldLookFor(obelisk.stoneLook()), x, y, field * progress,
                    1f - progress));
        }
        float shadowReach = obelisk.shadowReach();
        if (shadowReach > 0f) {
            double heading = obelisk.shadowRadians(this.gameTime, this.interpolationAlpha);
            boolean backward = obelisk.shadowRunsBackward(this.gameTime, this.interpolationAlpha);
            this.frame.add(new ShadowDraw(x, y, (float) heading, shadowReach, this.scale, 1f, false, backward));
            if (obelisk.raisesMoon()) {
                this.frame.add(new ShadowDraw(x, y, (float) Bearing.normalized(heading + Math.PI), shadowReach,
                        this.scale, 1f, true, backward));
            }
        }
        this.strikes(obelisk.shadowStrikes().recent());
        if (obelisk.bearsRune()) {
            this.runeReaches.add(new RuneReach(x, y, Math.max(field, shadowReach)));
        }
    }

    /**
     * How far each enemy a rune reaches has counted toward its next strike: every enemy with Toll taken in the field or
     * the shadow's reach of a stone that bears a rune. Read once every tower is added.
     */
    Map<EnemyMob, RuneMark> runeMarks() {
        if (this.runeReaches.isEmpty()) {
            return Map.of();
        }
        Map<EnemyMob, RuneMark> marks = new IdentityHashMap<>();
        for (EnemyMob enemy : this.enemies.getEnemies()) {
            int taken = enemy.tally(EffectKind.TOLL);
            if (taken > 0 && this.inRuneReach(enemy)) {
                marks.put(enemy, new RuneMark(StoneSky.TOLLS_PER_STRIKE, taken % StoneSky.TOLLS_PER_STRIKE));
            }
        }
        return marks;
    }

    private boolean inRuneReach(EnemyMob enemy) {
        for (int i = 0; i < this.runeReaches.size(); i++) {
            RuneReach reach = this.runeReaches.get(i);
            double dx = enemy.getX() - reach.x();
            double dy = enemy.getY() - reach.y();
            if (dx * dx + dy * dy <= (double) reach.radius() * reach.radius()) {
                return true;
            }
        }
        return false;
    }

    /** A flash round each enemy the shadow struck a moment ago, opening, holding its strength, then fading. */
    private void strikes(List<ShadowHit> hits) {
        for (int i = 0; i < hits.size(); i++) {
            ShadowHit hit = hits.get(i);
            OptionalInt since = hit.ticksSince(this.gameTime, STRIKE_TICKS);
            if (since.isEmpty()) {
                continue;
            }
            float progress = Math.min(1f, (since.getAsInt() + (float) this.interpolationAlpha) / STRIKE_TICKS);
            float reach = this.scale * STRIKE_CELLS;
            float opened = (float) Easing.stepped(STRIKE_OPENS_FROM + (1f - STRIKE_OPENS_FROM) * progress);
            this.frame.add(new RingDraw(EffectLook.SHADOW_STRIKE, (float) hit.at().x(),
                    (float) hit.at().y(), reach * opened, 1f - progress * progress));
        }
    }

    /** The rune circles of every Hush, for one line round them all over the ground. */
    void finish() {
        if (!this.wards.isEmpty()) {
            this.frame.addAt(new WardOutlineDraw(this.wards, this.scale), 0f);
        }
    }

    /** A rune-bearing stone's centre and how far its field or its shadow reaches, in board pixels. */
    private record RuneReach(float x, float y, float radius) {
    }
}
