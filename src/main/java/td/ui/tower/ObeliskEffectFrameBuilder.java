package td.ui.tower;

import td.tower.Tower;
import td.tower.obelisk.ObeliskTower;
import td.tower.obelisk.StoneLook;
import td.ui.paint.MomentLength;
import td.ui.render.RingDraw;
import td.ui.render.ShadowDraw;
import td.ui.render.WardOutlineDraw;
import td.ui.render.ZoneDraw;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;

/** Builds what an Obelisk shows over its field: a Ward's rune circle, the knell's ring and the Sundial's veil. */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class ObeliskEffectFrameBuilder {

    /** A Ward's rune circle runs just inside its field's outline. */
    private static final float WARD_INSET_CELLS = 0.07f;
    /** The knell's ring runs out to the field's edge in this long. */
    private static final int KNELL_RING_TICKS = MomentLength.BEAT.ticks();
    /** The veil keeps its strength for most of its turn and fades over the rest. */
    private static final float SHADOW_FADE_SHARE = 0.3f;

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

    /** The field itself is a ground patch; over it a Ward's rune circle, the knell's ring and the Sundial's veil. */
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
    }

    /** The rune circles of every Ward, traced as one outline over the ground. */
    void finish() {
        if (!this.wards.isEmpty()) {
            this.frame.addAt(new WardOutlineDraw(ZoneOutlineTracer.trace(this.wards), this.scale), 0f);
        }
    }
}
