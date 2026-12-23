package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPhase;
import td.enemy.RampartsTrait;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.CitadelFallDraw;
import td.ui.render.CitadelPlanDraw;
import td.ui.render.CitadelTracksDraw;
import td.ui.render.CitadelTracksDraw.Print;
import td.ui.render.CitadelWallDraw;
import td.ui.render.CitadelWallDraw.Kind;
import td.ui.render.EnemyLook;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes the Citadel's walls: one for every Bulwark on it, each phase's on a ring of its own, their plan on the
 * ground as it gathers for a turn, their flying apart, and the ruin it stands Dazed in. With no shield on it its low
 * ramparts stand round it, for as long as they hold. Its feet break the ground, and where it falls a flag goes up.
 */
final class CitadelFrameBuilder implements BossBody {

    /** By phase: how far out, and how tall, its wall stands, in body radii; the later, the tighter and the taller. */
    private static final float[] RADII = {1.4f, 2.06f, 1.78f, 1.56f};
    private static final float[] HEIGHTS = {0.3f, 0.62f, 0.86f, 1.4f};
    private static final float RUIN_LEFT = 0.3f;
    /** The ground it breaks: how far apart its steps are, how far aside, how wide each is and how many lie. */
    private static final float STEP_CELLS = 0.8f;
    private static final float ASIDE_CELLS = 0.4f;
    private static final float PRINT_CELLS = 0.25f;
    private static final int STEPS = 9;
    /** How far what a broken wall throws lands, and when, and how long it can lie while the boss is Dazed. */
    private static final float RUBBLE_CELLS = 2.6f;
    private static final int RUBBLE_LANDS_TICKS = MomentLength.LONG.ticks();
    private static final int RUBBLE_LIES_TICKS = 4 * MomentLength.LINGER.ticks();
    private static final float RUBBLE_GOES = 0.15f;
    private static final float HEAP_CELLS = 1.35f;
    private static final float WRECK_CELLS = 4f;
    private static final float HEAP_DOWN_CELLS = 0.3f;
    private static final int COLLAPSE_TICKS = MomentLength.SLOW.ticks();
    private static final int FALL_TICKS = 3 * MomentLength.LINGER.ticks();
    private static final float WRECK_LIES = 0.5f;
    /** How much of a turn's second half its wall takes to rise. */
    private static final float RISE_SHARE = 0.85f;
    private static final int FLASH_TICKS = MomentLength.BLINK.ticks();

    @Override
    public int wears(DefinedEnemyMob mob) {
        return BossPoses.of(mob).number();
    }

    @Override
    public boolean showsShield(DefinedEnemyMob mob) {
        return mob.appearance().phase().shieldedSince() > 0;
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        draws.add(tracks(fight, at));
        this.addPlan(draws, fight, at, footY);
        this.addRubble(draws, fight, at, footY);
        this.addWalls(draws, fight, at, new Side(footY, true));
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        this.addWalls(draws, fight, at, new Side(footY, false));
        draws.addAll(fight.shed(at.x(), footY));
        return draws;
    }

    @Override
    public int collapseTicks() {
        return Math.round(CitadelFallDraw.FLAG_UP * FALL_TICKS);
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        float gone = fight.fallen(FALL_TICKS);
        if (gone < 0f) {
            return List.of();
        }
        float cell = fight.mob().cellSize();
        float y = footY + HEAP_DOWN_CELLS * cell;
        float flown = Math.min(1f, gone * FALL_TICKS / COLLAPSE_TICKS);
        return List.of(new BossDebrisDraw(EnemyLook.CITADEL, x, y, WRECK_CELLS * cell, flown,
                        1f - (float) Easing.inOut(WRECK_LIES, 1, gone), 0f),
                new CitadelFallDraw(x, y, HEAP_CELLS * cell, gone, seconds));
    }

    /** The ground its last steps broke, each where it trod. */
    private static CitadelTracksDraw tracks(BossFight fight, EnemyStatusSpot at) {
        float cell = fight.mob().cellSize();
        List<Print> prints = new ArrayList<>();
        for (BossWake mark : BossWake.of(fight, STEPS, STEP_CELLS * cell, ASIDE_CELLS * cell)) {
            prints.add(new Print((float) mark.at().x(), (float) mark.at().y(), PRINT_CELLS * cell, mark.gone(STEPS), mark.seed()));
        }
        return new CitadelTracksDraw(prints, fight.isLast(), at.signAlpha());
    }

    /** What the wall a hit broke threw round it, lying there for as long as it stands Dazed. */
    private void addRubble(List<BossDraw> draws, BossFight fight, EnemyStatusSpot at, float footY) {
        float since = fight.since(Moment.SHIELD_BROKEN, RUBBLE_LIES_TICKS);
        if (since >= 0f && fight.mob().hasEffect(EffectKind.DAZED)) {
            draws.add(new BossDebrisDraw(EnemyLook.CITADEL, at.x(), footY, RUBBLE_CELLS * fight.mob().cellSize(),
                    Math.min(1f, since / RUBBLE_LANDS_TICKS),
                    Math.min(1f, fight.mob().appearance().timeLeftShare(EffectKind.DAZED) / RUBBLE_GOES), 0f));
        }
    }

    /** The plan of the wall about to rise. */
    private void addPlan(List<BossDraw> draws, BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        int shown = mob.appearance().phase().shown();
        float gathered = BossFight.gathered(mob);
        if (gathered < 1f && shown + 1 < RADII.length) {
            draws.add(new CitadelPlanDraw(at.x(), footY, at.hull() * RADII[shown + 1], (float) Easing.inOut(gathered),
                    shown + 2 == RADII.length, 0.4f + 0.6f * gathered));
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
        if (!shielded && mob.stats().works(RampartsTrait.class)) {
            draws.add(side.ring(at, 0, Kind.RAMPART, 1f, 1f, 0f, 0f));
        }
        int first = phase.shieldedSince();
        float broken = fight.shieldBroken();
        if (first == 0 || !shielded && (broken < 0f || broken >= 1f)) {
            return;
        }
        float walls = shielded ? mob.appearance().shield().remaining() / mob.appearance().shield().max() * (shown - first + 1) : 1f;
        float flash = fight.flash(Moment.SHIELD_HIT, FLASH_TICKS);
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
