package td.ui.tower;

import td.tower.splash.Blast;
import td.tower.splash.Bolt;
import td.tower.splash.BoltKind;
import td.tower.splash.SplashTower;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.render.BeamDraw;
import td.ui.render.EffectLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.RingDraw;
import td.ui.render.ShockDraw;
import td.ui.render.SpellBlastDraw;
import td.ui.render.SpellBlastLook;
import td.ui.render.SplashDraw;
import td.ui.render.ThunderboltDraw;
import td.util.ThreadConfined;

import java.util.Optional;

/** Builds what a Burst's shots do where they land: each blast, a fork's impact, each bolt and the enemy it shocked. */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SplashImpactEffectFrameBuilder {

    /** How long a fork's impact, a Thunderstrike's bolt and the shock of a spell's hit are drawn. */
    /** A spell's blast is as brief as a heavy shell's. */
    private static final int SPELL_BLAST_TICKS = MomentLength.SHORT.ticks();
    private static final int THUNDERBOLT_TICKS = MomentLength.LONG.ticks();
    private static final int SHOCK_TICKS = MomentLength.BEAT.ticks();
    /** How long a blast's detonation and its arcs stay drawn. */
    private static final float DETONATION_TICKS = MomentLength.SHORT.ticks();
    /** The detonation's first flash lasts this share of it. */
    private static final float FLASH_SHARE = 0.25f;
    private static final float DARK_RING_ALPHA = 0.8f;
    /** An arc is drawn as this many zigzag segments, swinging out this share of its length. */
    private static final int ARC_SEGMENTS = 4;
    private static final float ARC_SWING = 0.12f;
    private static final float ARC_MAX_SWING_PIXELS = 6f;

    private final SharedEffectFrameBuilder frame;
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;

    SplashImpactEffectFrameBuilder(SharedEffectFrameBuilder frame) {
        this.frame = frame;
        this.scale = frame.scale();
        this.gameTime = frame.gameTime();
        this.interpolationAlpha = frame.interpolationAlpha();
    }

    /**
     * Each blast as a detonation that spreads as a ring to its edge and darkens as it grows, or a fork's impact.
     */
    void add(SplashTower splash) {
        Optional<SpellBlastLook> spellBlast = spellBlastOf(splash.fork());
        SplashBlastLook look = SplashBlastLook.of(splash.fork());
        for (Blast blast : splash.recentBlasts()) {
            float x = (float) blast.at().x();
            float y = (float) blast.at().y();
            spellBlast.ifPresentOrElse(spell -> {
                float progress = this.momentProgress(blast.tick(), SPELL_BLAST_TICKS);
                if (progress < 1f) {
                    this.frame.add(new SpellBlastDraw(spell, x, y, blast.core(), blast.edge(), progress, this.scale,
                            blast.tick()));
                }
            }, () -> {
                float progress = (this.gameTime - blast.tick()) / DETONATION_TICKS;
                if (progress < 1f) {
                    this.detonation(x, y, blast.edge(), progress, look);
                }
            });
        }
    }

    private static Optional<SpellBlastLook> spellBlastOf(SplashTower.Fork fork) {
        return switch (fork) {
            case NONE -> Optional.empty();
            case STORMCALLER -> Optional.of(SpellBlastLook.STORM);
            case HEXER -> Optional.of(SpellBlastLook.HEX);
        };
    }

    /** How far a moment of {@code ticks} that began at {@code tick} has run, between the last two ticks. */
    private float momentProgress(int tick, int ticks) {
        return (float) ((this.gameTime - tick + this.interpolationAlpha) / ticks);
    }

    /**
     * A bolt as jagged lightning, a Thunderstrike's from the sky, and the enemy it hit shocked; a Shockwave's leaves
     * the tower's crown, {@code crownHeight} over its centre.
     */
    void bolt(Bolt bolt, int order, float crownHeight) {
        if (bolt.kind() == BoltKind.THUNDERSTRIKE) {
            float progress = this.momentProgress(bolt.tick(), THUNDERBOLT_TICKS);
            if (progress < 1f) {
                this.frame.addAt(new ThunderboltDraw((float) bolt.to().x(), (float) bolt.to().y(), progress, this.scale,
                        bolt.tick() * 31 + order), (float) bolt.to().y());
            }
        } else {
            float progress = (this.gameTime - bolt.tick()) / DETONATION_TICKS;
            if (progress < 1f) {
                float lift = bolt.kind() == BoltKind.SHOCKWAVE ? crownHeight : 0f;
                this.lightning((float) bolt.from().x(), (float) bolt.from().y() - lift, (float) bolt.to().x(),
                        (float) bolt.to().y(), order, 1f - progress);
            }
        }
        float shocked = this.momentProgress(bolt.tick(), SHOCK_TICKS);
        if (shocked < 1f) {
            bolt.shocked().ifPresent(enemy -> {
                EnemyBodyDraw body = EnemyFrameBuilder.bodyOf(enemy, this.interpolationAlpha);
                this.frame.addAt(new ShockDraw(body, bolt.critical() || bolt.kind() == BoltKind.THUNDERSTRIKE, shocked,
                        bolt.tick() * 7 + order), body.y());
            });
        }
    }

    private void detonation(float centerX, float centerY, float edge, float progress, SplashBlastLook look) {
        float radius = edge * progress;
        if (progress < FLASH_SHARE) {
            this.frame.add(new SplashDraw(look.flash(), centerX, centerY, edge * (FLASH_SHARE + progress)));
        }
        this.frame.add(new RingDraw(look.detonation(), centerX, centerY, radius, 1f - progress));
        this.frame.add(new RingDraw(look.detonationDark(), centerX, centerY, radius,
                DARK_RING_ALPHA * progress * (1f - progress) * 4f));
    }

    /** The colours of a Burst's blast: the fork it took tints it like its body. */
    private record SplashBlastLook(EffectLook flash, EffectLook detonation, EffectLook detonationDark) {

        static SplashBlastLook of(SplashTower.Fork fork) {
            return switch (fork) {
                case NONE -> new SplashBlastLook(EffectLook.SPLASH_FLASH,
                        EffectLook.SPLASH_DETONATION, EffectLook.SPLASH_DETONATION_DARK);
                case STORMCALLER -> new SplashBlastLook(EffectLook.STORMCALLER_FLASH,
                        EffectLook.STORMCALLER_DETONATION, EffectLook.STORMCALLER_DETONATION_DARK);
                case HEXER -> new SplashBlastLook(EffectLook.HEXER_FLASH,
                        EffectLook.HEXER_DETONATION, EffectLook.HEXER_DETONATION_DARK);
            };
        }
    }

    /** One bolt as a zigzag; which way each segment swings alternates, starting by the bolt's order. */
    private void lightning(float fromX, float fromY, float toX, float toY, int order, float alpha) {
        float dx = toX - fromX;
        float dy = toY - fromY;
        float length = (float) Math.hypot(dx, dy);
        if (length == 0f) {
            return;
        }
        float swing = Math.min(ARC_MAX_SWING_PIXELS, length * ARC_SWING);
        float normalX = -dy / length * swing;
        float normalY = dx / length * swing;
        float x = fromX;
        float y = fromY;
        for (int i = 1; i <= ARC_SEGMENTS; i++) {
            float t = (float) i / ARC_SEGMENTS;
            float side = i == ARC_SEGMENTS ? 0f : ((i + order) % 2 == 0 ? 1f : -1f);
            float nextX = fromX + dx * t + normalX * side;
            float nextY = fromY + dy * t + normalY * side;
            this.frame.add(new BeamDraw(EffectLook.ARC, x, y, nextX, nextY, 2f, alpha));
            x = nextX;
            y = nextY;
        }
    }
}
