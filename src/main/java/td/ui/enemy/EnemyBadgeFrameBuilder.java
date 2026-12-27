package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.AffixPower;
import td.enemy.BodyArchetype;
import td.enemy.CarriedAffix;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;
import td.enemy.Rank;
import td.stat.EnemyStat;
import td.ui.paint.MomentLength;
import td.ui.render.AffixPip;
import td.ui.render.AffixPipsDraw;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.RankBadge;
import td.ui.render.RankBadgeDraw;
import td.ui.render.RankLook;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * What an enemy shows of what it is, and how much of its body shows: the rank badge and affix pips over it, and how far
 * it is cloaked. A hidden enemy keeps a faint badge row, so the player still reads what walks past unseen.
 */
public final class EnemyBadgeFrameBuilder {

    static final int CLOAK_FADE_DURATION_TICKS = MomentLength.SHORT.ticks();
    /** How long a boss that broke into a phase is seen before what hides it closes over it. */
    private static final int TURN_SEEN_TICKS = MomentLength.BEAT.ticks();
    /** From the head to the bottom of the badge row. */
    static final float RANK_BADGE_GAP = 1.5f;
    /** From one full pip's centre to the next, against a pip's height. */
    private static final float AFFIX_PIP_STEP_PER_HEIGHT = 1.2f;
    /** Pips shrink with a body smaller than this, so a swarm's members aren't buried under them. */
    private static final float AFFIX_PIP_FULL_BODY_SCALE = 6f;
    private static final float AFFIX_PIP_LEAST_SHARE = 0.5f;
    /** Chevrons shrink with a body smaller than this, so a swarm is not one band of them; a rarer badge never does. */
    private static final float CHEVRON_FULL_BODY_SCALE = 13f;
    private static final float CHEVRON_LEAST_SHARE = 0.5f;
    /** The least percent of a stat affix's strong value its pip shows as medium. */
    private static final int MEDIUM_AFFIX_PERCENT = 50;
    /** What a hidden enemy's badge row keeps of itself. */
    static final float HIDDEN_ROW_ALPHA = 0.45f;

    private EnemyBadgeFrameBuilder() {
    }

    /**
     * How far over a body of {@code scale} and {@code archetype}, on a board of {@code cell} pixels a cell, the top of its
     * badge row stands, from its centre.
     */
    public static float badgeRowTop(BodyArchetype archetype, float scale, float cell) {
        return scale * EnemyExtents.of(EnemyBodyLooks.lookFor(archetype), RankLook.GRUNT).signs() + rowHeight(cell);
    }

    /** From the head to the top of the badge row, on a board of {@code cell} pixels a cell. */
    static float rowHeight(float cell) {
        return RANK_BADGE_GAP + laidOut(cell);
    }

    /** A badge's and a full pip's height as the row is laid out: a belt symbol's at 1x. */
    private static float laidOut(float cell) {
        return BeltDetail.laidOut(BeltDetail.symbolHeightInCells(cell));
    }

    public static RankBadge badgeFor(Rank rank) {
        return switch (rank) {
            case GRUNT -> RankBadge.NONE;
            case SOLDIER -> RankBadge.ONE_CHEVRON;
            case VETERAN -> RankBadge.TWO_CHEVRON;
            case ELITE -> RankBadge.STAR;
            case CHAMPION -> RankBadge.CROWN;
            case BOSS -> RankBadge.SKULL;
        };
    }

    /**
     * The rank badge and the affix pips as one row centred over the body, its bottom at {@code bottom}, added to
     * {@code into}; its badge, {@code null} for one without. A chevron and the pips shrink with a small body, every other badge keeps its size.
     * Both are belt symbols in size: the row is laid out for them at 1x, and the painter draws it at their size on screen.
     */
    static RankBadgeDraw addRow(DefinedEnemyMob mob, float scale, float x, float bottom, float visibility,
            List<EnemyOverlayDraw> into) {
        return addRow(mob, mob.definition().affixes(), mob.cellSize(), scale, x, bottom, visibility, into);
    }

    /** {@code mob}'s rank badge alone, for a preview that writes the affixes out; signs as on a board of {@code cell} pixels a cell. */
    public static List<EnemyOverlayDraw> badge(DefinedEnemyMob mob, int cell, float x, float bottom) {
        return previewRow(mob, List.of(), cell, x, bottom);
    }

    /** {@code mob}'s badge row for a preview, its signs as on a board of {@code cell} pixels a cell. */
    public static List<EnemyOverlayDraw> badgeAndPips(DefinedEnemyMob mob, int cell, float x, float bottom) {
        return previewRow(mob, mob.definition().affixes(), cell, x, bottom);
    }

    private static List<EnemyOverlayDraw> previewRow(DefinedEnemyMob mob, List<CarriedAffix> affixes, int cell, float x,
            float bottom) {
        List<EnemyOverlayDraw> row = new ArrayList<>();
        addRow(mob, affixes, cell, mob.getBodyScale(), x, bottom, mob.isHidden() ? 0f : 1f, row);
        return List.copyOf(row);
    }

    private static RankBadgeDraw addRow(DefinedEnemyMob mob, List<CarriedAffix> affixes, float cell, float scale, float x,
            float bottom, float visibility, List<EnemyOverlayDraw> into) {
        RankBadge badge = badgeFor(mob.getRank());
        float alpha = Math.max(visibility, HIDDEN_ROW_ALPHA);
        float share = Math.clamp(scale / AFFIX_PIP_FULL_BODY_SCALE, AFFIX_PIP_LEAST_SHARE, 1f);
        float laidOut = laidOut(cell);
        float fullStep = AFFIX_PIP_STEP_PER_HEIGHT * laidOut;
        float pipStep = fullStep * share;
        boolean ranked = badge != RankBadge.NONE;
        float badgeToPips = ranked && !affixes.isEmpty() ? (fullStep + pipStep) / 2f : 0f;
        float width = badgeToPips + Math.max(0, affixes.size() - 1) * pipStep;
        float left = x - width / 2f;
        float y = bottom - laidOut / 2f;
        float height = BeltDetail.symbolHeightInCells(cell);
        RankBadgeDraw shown = ranked ? new RankBadgeDraw(badge, left, y, x, height, badgeShare(badge, scale), alpha) : null;
        if (shown != null) {
            into.add(shown);
        }
        if (!affixes.isEmpty()) {
            into.add(new AffixPipsDraw(left + badgeToPips, y, x, height, share, pipStep, alpha,
                    pipsOf(affixes)));
        }
        return shown;
    }

    private static float badgeShare(RankBadge badge, float scale) {
        return switch (badge) {
            case ONE_CHEVRON, TWO_CHEVRON -> Math.clamp(scale / CHEVRON_FULL_BODY_SCALE, CHEVRON_LEAST_SHARE, 1f);
            case NONE, STAR, CROWN, SKULL -> 1f;
        };
    }

    private static List<AffixPip> pipsOf(List<CarriedAffix> affixes) {
        List<AffixPip> pips = new ArrayList<>(affixes.size());
        for (CarriedAffix carried : affixes) {
            Optional<AffixPower> power = carried.power();
            pips.add(new AffixPip(carried.affix(), power.isPresent() ? notches(power.get()) : 0));
        }
        return pips;
    }

    /** The strength band a power falls in: weak, medium, or the standard power and up. */
    private static int notches(AffixPower power) {
        if (power.percent() >= AffixPower.standard().percent()) {
            return 3;
        }
        return power.percent() >= MEDIUM_AFFIX_PERCENT ? 2 : 1;
    }

    /**
     * 0 (solid) to 1 (cloaked), from whether towers can see it, so every way of hiding and every reveal reads alike. It
     * ramps as an invisibility comes or goes, and snaps for what has no such moment: a reveal, or a stealth of its own.
     * <p>
     * What an ability gives or takes is recorded a tick later; until then it stands where the ramp starts from.
     */
    static float cloakProgress(DefinedEnemyMob mob, int gameTime, double interpolationAlpha) {
        if (mob.isHidden()) {
            boolean fades = mob.activeEffectKinds().contains(EffectKind.INVISIBLE)
                    && mob.definition().baseStats().value(EnemyStat.STEALTH) < 1f;
            if (!fades) {
                return 1f;
            }
            if (!mob.moments().hadAsItsTickBegan(EffectKind.INVISIBLE)) {
                return 0f;
            }
            int gained = mob.moments().ticksSinceEffectGained(EffectKind.INVISIBLE, gameTime).orElse(0);
            return Math.min((float) Math.clamp((gained + interpolationAlpha) / CLOAK_FADE_DURATION_TICKS, 0, 1),
                    closedOver(mob, gameTime, interpolationAlpha));
        }
        if (mob.activeEffectKinds().contains(EffectKind.REVEALED)) {
            return 0f;
        }
        if (!mob.isDead() && mob.moments().hadAsItsTickBegan(EffectKind.INVISIBLE) && !mob.activeEffectKinds().contains(EffectKind.INVISIBLE)) {
            return 1f;
        }
        OptionalInt lost = mob.moments().effectLostWithin(EffectKind.INVISIBLE, gameTime, CLOAK_FADE_DURATION_TICKS - 1);
        return lost.isPresent() ? 1f - (float) ((lost.getAsInt() + interpolationAlpha) / CLOAK_FADE_DURATION_TICKS) : 0f;
    }

    /**
     * How far what hides a boss has closed over it since it broke into a phase, 0 to 1: its new form is seen first, hidden
     * or not.
     */
    private static float closedOver(DefinedEnemyMob mob, int gameTime, double interpolationAlpha) {
        MobPhase phase = mob.appearance().phase();
        if (!phase.isFight() || phase.reached() == 0 || phase.cameQuietly()) {
            return 1f;
        }
        OptionalInt began = mob.moments().ticksSince(Moment.PHASE_BEGAN, gameTime);
        return began.isEmpty() ? 1f
                : (float) Math.clamp((began.getAsInt() + interpolationAlpha - TURN_SEEN_TICKS) / CLOAK_FADE_DURATION_TICKS, 0, 1);
    }
}
