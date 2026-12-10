package td.ui.enemy;

import td.effect.EffectKind;
import td.effect.ShieldGauge;
import td.enemy.CastWindUp;
import td.enemy.MobMoments.Moment;
import td.ui.paint.Easing;
import td.ui.render.BossDraw;
import td.ui.render.BossSlabsDraw;

import java.util.List;
import java.util.Optional;

/** Describes the stone the Monolith wears for a shield: its slabs rising, circling it and breaking away. */
final class MonolithFrameBuilder implements BossBody {

    /** How far up its stone is by the end of a turn, and how long after it a cast still counts as begun in it. */
    private static final float STONE_RISEN = 0.6f;
    private static final int TURNED_TICKS = 15;
    private static final float SLABS_TURN_RATE = 0.5f;
    private static final float SLABS_RADIUS = 1.2f;
    private static final float SLAB_SIZE = 0.72f;
    private static final float GATHER_REACH = 1.6f;
    private static final float BREAK_REACH = 1.9f;

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        return slabs(new Ring(fight, at, footY, BossSlabsDraw.Half.BEHIND));
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        return slabs(new Ring(fight, at, footY, BossSlabsDraw.Half.BEFORE));
    }

    private static List<BossDraw> slabs(Ring ring) {
        BossFight fight = ring.fight();
        ShieldGauge shield = fight.mob().appearance().shield();
        Optional<CastWindUp> cast = fight.mob().moments().casting().windUp();
        float broken = fight.shieldBroken();
        if (fight.mob().hasEffect(EffectKind.SHIELD) && shield.max() > 0f) {
            int count = Math.clamp((int) Math.ceil(shield.remaining() / shield.max() * BossSlabsDraw.MOST), 1, BossSlabsDraw.MOST);
            return List.of(slabs(ring, count, 0f, 1f, 1f));
        }
        if (cast.isPresent() && cast.get().gives().equals(Optional.of(EffectKind.SHIELD))) {
            float fill = (float) Easing.inOut(stoneUp(fight, cast.get().fill()));
            return List.of(slabs(ring, BossSlabsDraw.MOST, 1f - fill, 1f + (GATHER_REACH - 1f) * (1f - fill), Math.min(1f, fill * 3f)));
        }
        if (broken >= 0f && broken < 1f) {
            return List.of(slabs(ring, BossSlabsDraw.MOST, broken * broken,
                    1f + (BREAK_REACH - 1f) * (float) Easing.out(broken), 1f - broken * broken));
        }
        return List.of();
    }

    /** How far up the stone of a cast wound up by {@code fill} is: the turn into a phase already lifts it some of the way. */
    private static float stoneUp(BossFight fight, float fill) {
        float broken = fight.broken();
        if (broken < 1f) {
            return STONE_RISEN * broken;
        }
        boolean turned = fight.mob().appearance().phase().shown() > 0 && fight.since(Moment.PHASE_BEGAN, TURNED_TICKS) >= 0f;
        return turned ? STONE_RISEN + (1f - STONE_RISEN) * fill : fill;
    }

    /** Where the ring of slabs is, and the half of it described. */
    private record Ring(BossFight fight, EnemyStatusSpot at, float footY, BossSlabsDraw.Half half) {
    }

    private static BossSlabsDraw slabs(Ring ring, int count, float fallen, float reach, float alpha) {
        EnemyStatusSpot at = ring.at();
        float y = at.middle() + (ring.footY() - at.middle()) * fallen;
        return new BossSlabsDraw(ring.fight().look(), at.x(), y, EnemyStateFrameBuilder.eggWidth(at.hull()) * SLABS_RADIUS * reach,
                at.hull() * SLAB_SIZE, at.seconds() * SLABS_TURN_RATE, count, fallen, ring.fight().isLast(),
                alpha * at.signAlpha(), ring.half());
    }
}
