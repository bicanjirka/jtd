package td.ui.enemy;

import td.effect.EffectKind;
import td.effect.ShieldGauge;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.MonolithDraw;
import td.ui.render.MonolithDraw.Piece;
import td.ui.render.MonolithStonesDraw;
import td.ui.render.MonolithStonesDraw.Half;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes what the Monolith brings with it: the standing stones that circle it, more in each phase, which burn
 * down one by one with its health or with the shield they rise round it for, and in its last phase stand up as a gate; the rift that opens under it and
 * where it is going; and how the rift takes it back as it falls.
 */
final class MonolithFrameBuilder implements BossBody {

    private static final int FALL_TICKS = MomentLength.LINGER.ticks();
    private static final float STONES_TURN_RATE = 0.28f;
    /** By phase, in cells: how far out its stones are and how tall each is. */
    private static final float[] RADII = {1f, 1.25f, 1.5f};
    private static final float[] SIZES = {0.8f, 0.95f, 0.98f};
    /** How much farther out it draws them in from as it winds up its shield, and a break flings them. */
    private static final float GATHERED_FROM = 0.4f;
    private static final float FLUNG = 0.55f;
    private static final float GATE_LIFT_CELLS = 0.35f;
    private static final float VOID_CELLS = 0.85f;
    private static final float MAW_CELLS = 0.95f;
    private static final float MAW_OPENS_CELLS = 9f;
    private static final float TAKEN_CELLS = 3f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return BossPoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        float cell = mob.cellSize();
        double ahead = mob.distanceToExit();
        float near = 1f - (float) Math.min(1, ahead / (MAW_OPENS_CELLS * cell));
        draws.add(piece(Piece.MAW, fight, at, mob.appearance().stoodBack(-ahead), MAW_CELLS * cell, 0.3f + 0.7f * near));
        int phase = mob.appearance().phase().shown();
        draws.add(piece(Piece.VOID, fight, at, new Vec2(at.x(), footY), VOID_CELLS * cell * (0.75f + 0.4f * phase),
                phase == 0 ? 0.5f : fight.turned()));
        draws.add(stones(fight, at, footY, Half.BEHIND));
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        draws.add(stones(fight, at, footY, Half.BEFORE));
        draws.addAll(fight.shed(at.x(), footY));
        return draws;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        float gone = fight.fallen(FALL_TICKS);
        return gone < 0f ? List.of() : List.of(new MonolithDraw(Piece.TAKEN, x, footY, TAKEN_CELLS * fight.mob().cellSize(),
                gone, 0f, true, 1f));
    }

    private static MonolithDraw piece(Piece piece, BossFight fight, EnemyStatusSpot at, Vec2 where, float reach, float share) {
        return new MonolithDraw(piece, (float) where.x(), (float) where.y(), reach, share, at.seconds(), fight.isLast(),
                at.signAlpha());
    }

    private static MonolithStonesDraw stones(BossFight fight, EnemyStatusSpot at, float footY, Half half) {
        DefinedEnemyMob mob = fight.mob();
        int phase = Math.min(mob.appearance().phase().shown(), RADII.length - 1);
        float turned = (float) Easing.out(fight.turned());
        float gate = phase + 1 == RADII.length ? (float) Easing.inOut(fight.turned()) : 0f;
        int count = MonolithStonesDraw.JOINING * (phase + 1);
        Wall wall = Wall.of(fight, count);
        float y = footY + (at.middle() - footY) * Math.max(gate, wall.up()) - gate * GATE_LIFT_CELLS * mob.cellSize();
        float was = RADII[Math.max(0, phase - 1)];
        float radius = (was + (RADII[phase] - was) * turned) * mob.cellSize() * wall.reach();
        return new MonolithStonesDraw(at.x(), y, radius, SIZES[phase] * mob.cellSize(), at.seconds() * STONES_TURN_RATE, count,
                phase == 0 ? 1f : turned, wall.lit(), gate, fight.isLast(), at.signAlpha(), half);
    }

    /**
     * What its shield makes of its stones.
     *
     * @param up    how far they have risen round its body, 0 to 1
     * @param reach how far out they are, as a share of where they circle
     * @param lit   how many burn
     */
    private record Wall(float up, float reach, int lit) {

        static Wall of(BossFight fight, int count) {
            DefinedEnemyMob mob = fight.mob();
            ShieldGauge shield = mob.appearance().shield();
            float gathered = BossFight.gathered(mob);
            if (gathered < 1f) {
                return new Wall(0.6f * gathered, 1f - 0.25f * gathered * gathered, Math.round(count * gathered));
            }
            if (mob.hasEffect(EffectKind.SHIELD) && shield.max() > 0f) {
                return new Wall(1f, 1f, Math.clamp((int) Math.ceil(shield.remaining() / shield.max() * count), 1, count));
            }
            Optional<CastWindUp> cast = mob.moments().casting().windUp();
            if (cast.isPresent() && cast.get().gives().equals(Optional.of(EffectKind.SHIELD))) {
                float fill = (float) Easing.inOut(cast.get().fill());
                return new Wall(fill, 1f + GATHERED_FROM * (float) Math.sin(Math.PI * fill), Math.round(count * fill));
            }
            float broken = fight.shieldBroken();
            float flung = broken >= 0f && broken < 1f ? 1f - broken : 0f;
            // With no shield they burn down with its health.
            int lit = Math.max(1, (int) Math.ceil(mob.appearance().phase().left() * count));
            return new Wall(flung * flung, 1f + FLUNG * (float) Math.sin(Math.PI * flung), lit);
        }
    }
}
