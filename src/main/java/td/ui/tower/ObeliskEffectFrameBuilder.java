package td.ui.tower;

import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.path.Bearing;
import td.tower.Tower;
import td.tower.obelisk.MenhirMark;
import td.tower.obelisk.MenhirMechanic;
import td.tower.obelisk.ObeliskTower;
import td.tower.obelisk.ShadowHit;
import td.tower.obelisk.StoneLook;
import td.tower.obelisk.StoneSky;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.EffectLook;
import td.ui.render.MenhirDraw;
import td.ui.render.RingDraw;
import td.ui.render.RuneMark;
import td.ui.render.ShadowDraw;
import td.ui.render.TowerLook;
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
    /**
     * A knell rings out as a front of a few close lines, so it reads as a band, and ripples behind it, each so far
     * behind it in cells and so strong.
     */
    private static final float[] KNELL_FRONT_CELLS = {0f, 0.03f, 0.06f};
    private static final float[] KNELL_RIPPLE_CELLS = {0.22f, 0.44f};
    private static final float[] KNELL_RIPPLE_STRENGTH = {0.55f, 0.3f};
    /** Yesterday's colour crosses over across this many moments, so many ticks apart. */
    private static final int YESTERDAY_SAMPLES = 9;
    private static final int YESTERDAY_SAMPLE_TICKS = 3;
    /** A strike's flash opens from this share of its reach to all of it as it fades. */
    private static final int STRIKE_TICKS = MomentLength.QUICK.ticks();
    private static final float STRIKE_CELLS = 0.42f;
    private static final float STRIKE_OPENS_FROM = 0.35f;
    /**
     * A Menhir drops in over this long and settles over this long once down; once it ended it sinks, or splits when it was
     * worn through, over this long, and its burst rings out to its reach.
     */
    private static final int MENHIR_FALL_TICKS = MomentLength.BLINK.ticks();
    private static final int MENHIR_SETTLE_TICKS = MomentLength.BEAT.ticks();
    private static final int MENHIR_END_TICKS = MomentLength.LONG.ticks();
    private static final int MENHIR_BURST_TICKS = MomentLength.BEAT.ticks();

    private final SharedEffectFrameBuilder frame;
    private final TowerCalm calm;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final List<ZoneDraw> wards = new ArrayList<>();
    /** Whom the runes of this frame's stones reach, as each stone says; one that two reach is here twice. */
    private final List<EnemyMob> runeReached = new ArrayList<>();

    ObeliskEffectFrameBuilder(SharedEffectFrameBuilder frame, TowerCalm calm) {
        this.frame = frame;
        this.calm = calm;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
    }

    /**
     * The field itself is a ground patch; over it a Hush's rune circle, the knell's ring and the Sundial's veil, which
     * fades as a wave's end settles the stone and comes back with the next.
     */
    void add(Tower tower, ObeliskTower obelisk) {
        float x = tower.getX();
        float y = tower.getY();
        float field = tower.getRangeReal();
        if (obelisk.silences()) {
            this.wards.add(new ZoneDraw(x, y, field - this.scale * WARD_INSET_CELLS, 1f, 0f, 0f));
        }
        int rang = obelisk.ticksSinceKnell(this.gameTime);
        if (rang < KNELL_RING_TICKS) {
            this.knell(x, y, field, Math.min(1f, (rang + (float) this.interpolationAlpha) / KNELL_RING_TICKS));
        }
        float shadowReach = obelisk.shadowReach();
        float awake = 1f - this.calm.calmOf(tower);
        if (shadowReach > 0f && awake > 0f) {
            double heading = obelisk.shadowRadians(this.gameTime, this.interpolationAlpha);
            float yesterday = this.yesterdayOf(obelisk);
            this.frame.add(new ShadowDraw(x, y, (float) heading, shadowReach, this.scale, awake, false, yesterday));
            if (obelisk.raisesMoon()) {
                this.frame.add(new ShadowDraw(x, y, (float) Bearing.normalized(heading + Math.PI), shadowReach,
                        this.scale, awake, true, yesterday));
            }
        }
        this.strikes(obelisk.shadowStrikes().recent());
        obelisk.addRuneReached(this.runeReached);
        this.menhirs(obelisk.menhir().marks(), lookOf(obelisk.stoneLook()));
    }

    /**
     * Each Menhir standing or just fallen: dropping in and settling as it falls, sinking or splitting once it ended, its
     * burst ringing out to everyone it reaches.
     */
    private void menhirs(List<MenhirMark> marks, TowerLook look) {
        float now = this.gameTime + (float) this.interpolationAlpha;
        for (int i = 0; i < marks.size(); i++) {
            MenhirMark mark = marks.get(i);
            float x = (float) mark.at().x();
            float y = (float) mark.at().y();
            float since = now - mark.fellAt();
            float fall = Math.clamp(since / MENHIR_FALL_TICKS, 0f, 1f);
            float settle = Math.clamp((since - MENHIR_FALL_TICKS) / MENHIR_SETTLE_TICKS, 0f, 1f);
            float ended = mark.ended().isPresent() ? now - mark.ended().getAsInt() : -1f;
            if (ended >= 0f && ended < MENHIR_BURST_TICKS) {
                this.knell(x, y, MenhirMechanic.SPREAD_CELLS * this.scale, ended / MENHIR_BURST_TICKS);
            }
            float gone = ended >= 0f ? Math.clamp(ended / MENHIR_END_TICKS, 0f, 1f) : 0f;
            if (gone < 1f) {
                this.frame.addAt(new MenhirDraw(x, y, this.scale, mark.worn(), fall, settle, gone, mark.worn() >= 1f, look),
                        y);
            }
        }
    }

    private static TowerLook lookOf(StoneLook rune) {
        return switch (rune) {
            case PLAIN -> TowerLook.OBELISK;
            case STILLNESS -> TowerLook.RUNE_OF_STILLNESS;
            case AGES -> TowerLook.RUNE_OF_AGES;
            case SHADOW -> TowerLook.RUNE_OF_SHADOW;
        };
    }

    /**
     * How far each enemy a rune reaches has counted toward its next strike: every enemy with Toll taken that a stone's
     * rune reached, as the stone says. Read once every tower is added.
     */
    Map<EnemyMob, RuneMark> runeMarks() {
        if (this.runeReached.isEmpty()) {
            return Map.of();
        }
        Map<EnemyMob, RuneMark> marks = new IdentityHashMap<>();
        for (int i = 0; i < this.runeReached.size(); i++) {
            EnemyMob enemy = this.runeReached.get(i);
            int taken = enemy.tally(EffectKind.TOLL);
            if (taken > 0 && !marks.containsKey(enemy)) {
                marks.put(enemy, new RuneMark(StoneSky.TOLLS_PER_STRIKE, taken % StoneSky.TOLLS_PER_STRIKE));
            }
        }
        return marks;
    }

    /** A knell's rings {@code progress} 0..1 of the way out to {@code reach}: a front of close lines, ripples behind. */
    private void knell(float x, float y, float reach, float progress) {
        float front = reach * progress;
        for (float behind : KNELL_FRONT_CELLS) {
            this.knellRing(x, y, front - behind * this.scale, 1f - progress);
        }
        for (int i = 0; i < KNELL_RIPPLE_CELLS.length; i++) {
            this.knellRing(x, y, front - KNELL_RIPPLE_CELLS[i] * this.scale, (1f - progress) * KNELL_RIPPLE_STRENGTH[i]);
        }
    }

    private void knellRing(float x, float y, float radius, float alpha) {
        if (radius > 0f) {
            this.frame.add(new RingDraw(EffectLook.KNELL, x, y, radius, alpha));
        }
    }

    /**
     * How far {@code obelisk}'s shadow has taken Yesterday's colour: the share of the moments round this one at which its
     * sun runs back, so the colour crosses over at a backward day's ends.
     */
    private float yesterdayOf(ObeliskTower obelisk) {
        int back = 0;
        for (int i = 0; i < YESTERDAY_SAMPLES; i++) {
            int at = this.gameTime + (i - YESTERDAY_SAMPLES / 2) * YESTERDAY_SAMPLE_TICKS;
            if (obelisk.shadowRunsBackward(at, this.interpolationAlpha)) {
                back++;
            }
        }
        return back / (float) YESTERDAY_SAMPLES;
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
}
