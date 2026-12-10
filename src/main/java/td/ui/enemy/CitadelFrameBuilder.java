package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.CitadelPlanDraw;
import td.ui.render.CitadelWallDraw;
import td.ui.render.CitadelWallDraw.Kind;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes the Citadel's walls: one for every Bulwark on it, each phase's on a ring of its own, their plan on the
 * ground as it gathers for a turn, their flying apart, and the ruin it stands Dazed in. With no shield on it the plan of
 * its ramparts lies round it, for as long as they stand.
 */
final class CitadelFrameBuilder implements BossBody {

    /** By phase: how far out, and how tall, its wall stands, in body radii; the later, the tighter and the taller. */
    private static final float[] RADII = {1.4f, 2.06f, 1.78f, 1.56f};
    private static final float[] HEIGHTS = {0f, 0.62f, 0.86f, 1.4f};
    private static final float RUIN_LEFT = 0.3f;
    private static final float RAMPARTS_STRENGTH = 0.3f;
    /** How much of a turn's second half its wall takes to rise. */
    private static final float RISE_SHARE = 0.85f;
    private static final int FLASH_TICKS = MomentLength.BLINK.ticks();

    @Override
    public boolean showsShield(DefinedEnemyMob mob) {
        return mob.appearance().phase().shieldedSince() > 0;
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        this.addPlan(draws, fight, at, footY);
        this.addWalls(draws, fight, at, new Side(footY, true));
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        this.addWalls(draws, fight, at, new Side(footY, false));
        return draws;
    }

    /** The plan of the wall about to rise; with none about to, of its ramparts. */
    private void addPlan(List<BossDraw> draws, BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        int shown = mob.appearance().phase().shown();
        float gathered = BossFight.gathered(mob);
        if (gathered < 1f && shown + 1 < RADII.length) {
            draws.add(new CitadelPlanDraw(at.x(), footY, at.hull() * RADII[shown + 1], (float) Easing.inOut(gathered),
                    shown + 2 == RADII.length, 0.4f + 0.6f * gathered));
        } else if (!mob.hasEffect(EffectKind.SHIELD) && !mob.hasEffect(EffectKind.DAZED) && !mob.hasEffect(EffectKind.FREEZE)) {
            draws.add(new CitadelPlanDraw(at.x(), footY, at.hull() * RADII[0], 1f, fight.isLast(),
                    RAMPARTS_STRENGTH * at.signAlpha()));
        }
    }

    private void addWalls(List<BossDraw> draws, BossFight fight, EnemyStatusSpot at, Side side) {
        DefinedEnemyMob mob = fight.mob();
        MobPhase phase = mob.appearance().phase();
        int shown = Math.min(phase.shown(), RADII.length - 1);
        boolean shielded = mob.hasEffect(EffectKind.SHIELD);
        if (mob.hasEffect(EffectKind.DAZED) && !shielded && shown > 0) {
            draws.add(side.ring(at, shown, Kind.RUIN, RUIN_LEFT, 1f, 0f, 0f));
        }
        int first = phase.shieldedSince();
        float broken = fight.shieldBroken();
        if (first == 0 || !shielded && (broken < 0f || broken >= 1f)) {
            return;
        }
        float walls = shielded ? mob.appearance().shield().remaining() / mob.appearance().shield().max() * (shown - first + 1) : 1f;
        float flash = Math.clamp(1f - Math.abs(fight.since(Moment.SHIELD_HIT, FLASH_TICKS)) / FLASH_TICKS, 0f, 1f);
        // The one nearest the eye last.
        for (int k = 0; k <= shown - first; k++) {
            int ring = side.behind() ? first + k : shown - k;
            // Hits wear the outermost down first.
            float left = shielded ? Math.clamp(walls - (shown - ring), 0f, 1f) : 1f;
            float risen = ring == shown ? Math.min(1f, fight.broken() / RISE_SHARE) : 1f;
            draws.add(side.ring(at, ring, ring + 1 == RADII.length ? Kind.LAST_BULWARK : Kind.BULWARK, left, risen,
                    shielded ? 0f : broken, shielded ? flash : 1f - broken));
        }
    }

    /** The half of every wall behind it, or before it, round its foot. */
    private record Side(float footY, boolean behind) {

        CitadelWallDraw ring(EnemyStatusSpot at, int phase, Kind kind, float left, float risen, float fallen, float flash) {
            return new CitadelWallDraw(kind, at.x(), this.footY, at.hull() * RADII[phase], at.hull() * HEIGHTS[phase], left,
                    risen, fallen, flash, at.signAlpha(), this.behind);
        }
    }
}
