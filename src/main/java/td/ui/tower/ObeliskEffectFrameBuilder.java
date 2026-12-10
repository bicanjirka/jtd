package td.ui.tower;

import td.tower.Tower;
import td.tower.obelisk.ObeliskTower;
import td.tower.obelisk.ShadowHit;
import td.tower.obelisk.StoneLook;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.EffectLook;
import td.ui.render.RingDraw;
import td.ui.render.ShadowDraw;
import td.ui.render.WardOutlineDraw;
import td.ui.render.ZoneDraw;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * Builds what an Obelisk shows over its field: a Hush's rune circle, the knell's ring, the Sundial's veil and a flash
 * where the shadow strikes, wider where a field deepens the strike.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class ObeliskEffectFrameBuilder {

    /** A Hush's rune circle runs just inside its field's outline. */
    private static final float WARD_INSET_CELLS = 0.07f;
    /** The knell's ring runs out to the field's edge in this long. */
    private static final int KNELL_RING_TICKS = MomentLength.BEAT.ticks();
    /** The veil keeps its strength for most of its turn and fades over the rest. */
    private static final float SHADOW_FADE_SHARE = 0.3f;
    /** A strike's flash opens from this share of its reach to all of it as it fades. */
    private static final int STRIKE_TICKS = MomentLength.QUICK.ticks();
    private static final float STRIKE_CELLS = 0.42f;
    private static final float DEEP_STRIKE_CELLS = 0.68f;
    private static final float STRIKE_OPENS_FROM = 0.35f;

    private final SharedEffectFrameBuilder frame;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final List<ZoneDraw> wards = new ArrayList<>();

    ObeliskEffectFrameBuilder(SharedEffectFrameBuilder frame) {
        this.frame = frame;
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
        if (obelisk.isCastingShadow()) {
            float alpha = Math.min(1f, obelisk.shadowShareLeft() / SHADOW_FADE_SHARE);
            this.frame.add(new ShadowDraw(x, y, (float) obelisk.shadowRadians(this.interpolationAlpha),
                    obelisk.shadowReach(), this.scale, alpha, field, obelisk.stoneLook() == StoneLook.UMBRA));
        }
        this.strikes(obelisk.shadowStrikes().recent());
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
            boolean deep = hit.factor() > 1f;
            float reach = this.scale * (deep ? DEEP_STRIKE_CELLS : STRIKE_CELLS);
            float opened = (float) Easing.stepped(STRIKE_OPENS_FROM + (1f - STRIKE_OPENS_FROM) * progress);
            this.frame.add(new RingDraw(deep ? EffectLook.SHADOW_STRIKE_DEEP : EffectLook.SHADOW_STRIKE, (float) hit.at().x(),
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
