package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.ui.render.CritSparkDraw;
import td.ui.render.EnemyDotLook;
import td.ui.render.EnemyDotsDraw;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.MarkerLook;
import td.ui.render.SilenceMarkDraw;
import td.ui.render.TollMarkDraw;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Describes the signs of a live enemy's statuses that are symbols rather than art on its body: the dots under it, the
 * Toll ring, the Silence mark over its head and Exposed's glint. Each returns {@code null} when there is nothing to
 * draw.
 */
final class EnemySignFrameBuilder {

    /** Where Exposed's glint sits off the body's centre, and its size, as shares of the body. */
    private static final float GLINT_OFFSET_SHARE = 0.75f;
    private static final float GLINT_SIZE_SHARE = 0.45f;
    /** Toll's ring has a segment for each stack a plain field builds, just outside the selection ring. */
    private static final int TOLL_SEGMENTS = 5;
    private static final float TOLL_RING_MARGIN = 2f;
    private static final float SILENCE_MARK_SIZE = 7f;
    private static final float SILENCE_MARK_GAP = 4f;

    private EnemySignFrameBuilder() {
    }

    static CritSparkDraw exposedGlint(Set<EffectKind> active, float x, float middle, float scale) {
        return active.contains(EffectKind.EXPOSED)
                ? new CritSparkDraw(MarkerLook.EXPOSED_GLINT, x + scale * GLINT_OFFSET_SHARE,
                        middle - scale * GLINT_OFFSET_SHARE, scale * GLINT_SIZE_SHARE, 0f, 0f)
                : null;
    }

    static TollMarkDraw toll(DefinedEnemyMob mob, Set<EffectKind> active, float x, float y, float ringRadius,
                             float visibility) {
        if (!active.contains(EffectKind.TOLL)) {
            return null;
        }
        int stacks = mob.effectStacks(EffectKind.TOLL);
        return new TollMarkDraw(x, y, ringRadius + TOLL_RING_MARGIN, Math.min(stacks, TOLL_SEGMENTS),
                stacks >= TOLL_SEGMENTS, visibility);
    }

    /** Over the head, clear of the badge row and of the Toll ring. */
    static SilenceMarkDraw silence(Set<EffectKind> active, float x, float y, float above, float ringRadius,
                                   float visibility) {
        if (!active.contains(EffectKind.SILENCED)) {
            return null;
        }
        float top = Math.max(above + EnemyBadgeFrameBuilder.RANK_BADGE_GAP + EnemyBadgeFrameBuilder.RANK_BADGE_SIZE,
                ringRadius + TOLL_RING_MARGIN);
        return new SilenceMarkDraw(x, y - top - SILENCE_MARK_GAP - SILENCE_MARK_SIZE / 2f, SILENCE_MARK_SIZE,
                visibility);
    }

    /** The row of signs under the body: one dot per kind of dot the enemy's effects call for, in a fixed order. */
    static EnemyOverlayDraw belt(DefinedEnemyMob mob, Set<EffectKind> active, float x, float y, float visibility) {
        if (active.isEmpty()) {
            return null;
        }
        Set<EnemyDotLook> dots = EnumSet.noneOf(EnemyDotLook.class);
        for (EffectKind kind : active) {
            dotFor(kind).ifPresent(dots::add);
        }
        return dots.isEmpty() ? null : new EnemyDotsDraw(x, y, visibility, List.copyOf(dots));
    }

    /** The dot an effect with no picture of its own earns, if it earns one; every kind is decided here. */
    static Optional<EnemyDotLook> dotFor(EffectKind kind) {
        return switch (kind) {
            case VULNERABLE, SUNDERED, CRACKED, SINGED, TARRED,
                 UNRAVELED, IRRADIATED, WITHERED -> Optional.of(EnemyDotLook.DEBUFF);
            case PRIORITY -> Optional.of(EnemyDotLook.SPOTTED);
            case SPRINTING, HASTENED, SPELLPROOF, UNYIELDING, RESOLVE -> Optional.of(EnemyDotLook.BUFF);
            // Drawn on the enemy.
            case BURN, SOULFIRE, POISON, BLEEDING, HEAL, SHIELD, CHILL, FREEZE, DAZED, INVISIBLE, TOLL,
                 SILENCED, EXPOSED -> Optional.empty();
            // Its aura, which its Hexer draws.
            case DOOM, BLIGHT, BACKLASH -> Optional.empty();
            // The Info pane's, or the field on the ground says it.
            case SCORCHED, SICKENED, REVEALED, ANCHORED, DRAGGED, DEAD_ZONE -> Optional.empty();
        };
    }
}
