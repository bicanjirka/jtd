package td.ui.tower;

import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.tower.burst.BacklashStrike;
import td.tower.burst.BurstTower;
import td.tower.burst.DoomBite;
import td.tower.burst.EffigyHold;
import td.tower.burst.HexHold;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.DoomHeadDraw;
import td.ui.render.EffigyDollDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.HexAuraDraw;
import td.ui.render.HexGlyph;
import td.ui.render.MarkerLook;
import td.ui.render.RingDraw;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Builds what a Hexer's hexes show on the enemies that carry them: each hexed enemy's aura, one for every Hexer on it,
 * and a Doom's head as it rises, bites and fades, which covers the shield's egg for the bite; and tells each enemy's
 * health bar what its Dooms will take.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class HexEffectFrameBuilder {

    /** A Doom's head rises this long before its bite; a quick bite, of a Doom ended early, lasts this long. */
    private static final float RISE_SECONDS = 0.75f;
    private static final float QUICK_BITE_SECONDS = 0.3f;
    /** A Backlash strike's flare dies away over this; strikes adding up to this share of its health flare it full. */
    private static final float FLARE_SECONDS = 0.35f;
    private static final float FLARE_FULL_SHARE = 0.1f;
    /** However small, a strike flares this much of the way. */
    private static final float FLARE_LEAST = 0.25f;
    /** An Effigy's ring shows this strong, and fades over its last ticks. */
    private static final float EFFIGY_RING_ALPHA = 0.6f;
    private static final float EFFIGY_FADE_TICKS = MomentLength.BEAT.ticks();
    /** How far the doll stands aside of its enemy's outline, in cells. */
    /** The doll is pinned to the front of its enemy, this far right of and up from its middle, in its radii. */
    private static final float DOLL_ACROSS = 0.45f;
    private static final float DOLL_UP = 0.35f;
    /** Lifts a head over a shock and the ice at the same spot. */
    private static final float OVER_SHOCK = 0.01f;
    /** Sinks an aura under the ice round its enemy, which stands at the enemy's own row, so the ice keeps its facets. */
    private static final float UNDER_ICE = 0.001f;
    private static final Comparator<HexAuraDraw.Glow> BY_GLYPH = Comparator.comparing(HexAuraDraw.Glow::glyph);

    private final SharedEffectFrameBuilder frame;
    private final EnemyFrameBuilder.HexMarks marks;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    /** Each hexed enemy's glows, from every Hexer, until the frame is finished. */
    private final Map<EnemyMob, List<HexAuraDraw.Glow>> auras = new LinkedHashMap<>();

    HexEffectFrameBuilder(SharedEffectFrameBuilder frame, EnemyFrameBuilder.HexMarks marks) {
        this.frame = frame;
        this.marks = marks;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
    }

    /** Each hexed enemy's aura, one for all the Hexers holding hexes on it. */
    void finish() {
        for (Map.Entry<EnemyMob, List<HexAuraDraw.Glow>> aura : this.auras.entrySet()) {
            EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(aura.getKey(), this.interpolationAlpha);
            List<HexAuraDraw.Glow> glows = aura.getValue();
            glows.sort(BY_GLYPH);
            this.frame.addOn(aura.getKey(), body, new HexAuraDraw(body, List.copyOf(glows)), -UNDER_ICE);
        }
    }

    /**
     * The glow of each hex {@code burst} holds, and a Doom's head as it rises, bites and fades; each enemy it binds in an
     * Effigy glows too, and the ground whose losses it shares is ringed round it.
     */
    void add(BurstTower burst) {
        double now = this.gameTime + this.interpolationAlpha;
        this.hold(burst.scene().heldHexes(), burst.scene().recentBacklashStrikes(), now);
        List<EffigyHold> effigies = burst.scene().effigies();
        for (int i = 0; i < effigies.size(); i++) {
            this.effigy(effigies.get(i));
        }
        for (DoomBite bite : burst.scene().recentDoomBites()) {
            double since = (now - bite.tick()) / TickRate.TICKS_PER_SECOND;
            if (!bite.ranItsTime()) {
                if (since < QUICK_BITE_SECONDS) {
                    this.head(bite.enemy(), bite.strength(), since / QUICK_BITE_SECONDS, true);
                }
            } else if (RISE_SECONDS + since < headLife()) {
                this.head(bite.enemy(), bite.strength(), (RISE_SECONDS + since) / headLife(), false);
            }
        }
    }

    /**
     * {@code hold}'s enemy glows as long as its Effigy has to run, its area is ringed and its doll is pinned to it,
     * fading as it ends.
     */
    private void effigy(EffigyHold hold) {
        float ticksLeft = (float) Math.max(0, hold.ticksLeft() - this.interpolationAlpha);
        float left = Math.min(1f, ticksLeft / Math.max(1, hold.castTicks()));
        this.glow(hold.enemy(), new HexAuraDraw.Glow(HexGlyph.EFFIGY, left, 0f));
        EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(hold.enemy(), this.interpolationAlpha);
        float fade = Math.min(1f, ticksLeft / EFFIGY_FADE_TICKS);
        this.frame.add(new RingDraw(MarkerLook.EFFIGY, body.x(), body.y(), hold.radius(), EFFIGY_RING_ALPHA * fade));
        this.frame.addOn(hold.enemy(), body, new EffigyDollDraw(body.x() + body.scale() * DOLL_ACROSS, body.y() - body.scale() * DOLL_UP, fade,
                this.scale));
    }

    /** The glow of each hex laid with no Hexer behind it, and a Doom's head as it rises. */
    void addTowerless(List<HexHold> holds) {
        this.hold(holds, List.of(), this.gameTime + this.interpolationAlpha);
    }

    /** The glow of each of {@code holds}, a Backlash's flared by {@code strikes}, and a Doom's head as it rises. */
    private void hold(List<HexHold> holds, List<BacklashStrike> strikes, double now) {
        for (HexHold hold : holds) {
            Optional<HexGlyph> rune = HexRunes.runeFor(hold.kind());
            if (rune.isPresent()) {
                this.glow(hold.enemy(), new HexAuraDraw.Glow(rune.get(), hold.strength(),
                        rune.get() == HexGlyph.BACKLASH ? flare(strikes, hold.enemy(), now) : 0f));
            }
            if (hold.kind() == EffectKind.DOOM) {
                this.marks.doom(hold.enemy(), hold.strength());
            }
            double toBite = (hold.ticksLeft() - this.interpolationAlpha) / TickRate.TICKS_PER_SECOND;
            if (hold.kind() == EffectKind.DOOM && hold.strength() > 0 && toBite < RISE_SECONDS) {
                this.head(hold.enemy(), hold.strength(), (RISE_SECONDS - Math.max(0, toBite)) / headLife(), false);
            }
        }
    }

    /** A Doom's head lives from the start of its rise to the end of its fade, the bite where its draw says. */
    private static double headLife() {
        return RISE_SECONDS / DoomHeadDraw.BITE;
    }

    /** {@code glow} on {@code enemy}; where two Hexers hold the same hex on it, the stronger shows. */
    private void glow(EnemyMob enemy, HexAuraDraw.Glow glow) {
        List<HexAuraDraw.Glow> glows = this.auras.computeIfAbsent(enemy, _ -> new ArrayList<>());
        for (int i = 0; i < glows.size(); i++) {
            HexAuraDraw.Glow held = glows.get(i);
            if (held.glyph() == glow.glyph()) {
                glows.set(i, new HexAuraDraw.Glow(glow.glyph(), Math.max(held.strength(), glow.strength()),
                        Math.max(held.flare(), glow.flare())));
                return;
            }
        }
        glows.add(glow);
    }

    /**
     * How far the Backlash on {@code enemy} flares {@code now}: each strike flares it by its share of the enemy's health
     * and dies away, so a run of small strikes holds a steady flare and one big strike a bright blink.
     */
    private static float flare(List<BacklashStrike> strikes, EnemyMob enemy, double now) {
        float sum = 0f;
        float latest = 0f;
        for (BacklashStrike strike : strikes) {
            double age = (now - strike.tick()) / TickRate.TICKS_PER_SECOND;
            if (strike.enemy() == enemy && age < FLARE_SECONDS) {
                float fall = (float) (1 - age / FLARE_SECONDS);
                sum += strike.share() * fall;
                latest = Math.max(latest, fall);
            }
        }
        return Math.max(latest * FLARE_LEAST, Math.min(1f, sum / FLARE_FULL_SHARE));
    }

    private void head(EnemyMob enemy, float strength, double progress, boolean quick) {
        EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, this.interpolationAlpha);
        float p = (float) Math.clamp(progress, 0, 1);
        this.frame.addOn(enemy, body, new DoomHeadDraw(body, strength, p, quick), OVER_SHOCK * 2);
        this.marks.cover(enemy, eggCovered(p, quick));
    }

    /**
     * How far a head at {@code p} covers the shield's egg, which is larger than the shut head: fully for the bite's few
     * frames, coming and going round them, so no lip of the egg shows under the shut jaw.
     */
    private static float eggCovered(float p, boolean quick) {
        float bite = DoomHeadDraw.BITE;
        if (quick) {
            return p < 0.35f ? 1f : Math.max(0f, 1f - (p - 0.35f) / 0.2f);
        }
        if (p < bite - 0.06f) {
            return 0f;
        }
        if (p < bite - 0.02f) {
            return (p - bite + 0.06f) / 0.04f;
        }
        return p < bite + 0.06f ? 1f : Math.max(0f, 1f - (p - bite - 0.06f) / 0.1f);
    }
}
