package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.AbilityTerm;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobKinCallBack;
import td.enemy.MobMoments.Moment;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.StormTwinsDraw;
import td.ui.render.StormTwinsDraw.Piece;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes the storm's bond: while a survivor counts, a stepped white arc grows from it toward the star at the
 * crossing where its kin will rise, the seconds left round the star, the arc hanging and flickering while the survivor
 * is held. The kin rises in a bolt that sends one pulse over the board. A survivor killed in time drops its arc in a few
 * dim pieces that lie there.
 */
final class StormTwinsFrameBuilder implements BossBody {

    /** The one there is, for both twins: it keeps nothing of its own. */
    static final StormTwinsFrameBuilder BOND = new StormTwinsFrameBuilder();

    private static final int STRIKE_TICKS = MomentLength.SLOW.ticks();
    private static final int DROP_TICKS = MomentLength.LONG.ticks();
    /** The arc shows a little even before the count has run at all, so the star it points to is read at once. */
    private static final float ARC_LEAST = 0.08f;

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        float cell = mob.cellSize();
        List<BossDraw> draws = new ArrayList<>(3);
        Optional<MobKinCallBack.Rising> rising = risingOf(mob);
        if (rising.isPresent()) {
            float toX = (float) rising.get().at().x();
            float toY = (float) rising.get().at().y();
            float waited = mob.appearance().waited(AbilityTerm.BOND);
            boolean held = mob.hasEffect(EffectKind.FREEZE) || mob.hasEffect(EffectKind.SILENCED);
            // Held, the count hangs: the arc flickers on the wall clock, which runs while the tick does not.
            float alpha = held ? 0.45f + 0.35f * (float) Math.abs(Math.sin(at.seconds() * 9.0)) : 1f;
            draws.add(new StormTwinsDraw(Piece.ARC, at.x(), at.middle(), toX, toY, Math.max(ARC_LEAST, waited), alpha * at.signAlpha(),
                    cell, seedOf(mob)));
            draws.add(new StormTwinsDraw(Piece.STAR, toX, toY, toX, toY, waited, 1f, cell, 0));
        }
        float struck = fight.since(Moment.ABILITY_SPAWN, STRIKE_TICKS);
        if (struck >= 0f) {
            draws.add(new StormTwinsDraw(Piece.STRIKE, at.x(), footY, at.x(), footY, struck / STRIKE_TICKS, 1f, cell, seedOf(mob)));
        }
        return draws;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        Optional<MobKinCallBack.Rising> rising = risingOf(mob);
        if (rising.isEmpty()) {
            return List.of();
        }
        OptionalInt since = mob.moments().ticksSince(Moment.DEATH, fight.gameTime());
        float dropped = since.isEmpty() ? 0f : Math.min(1f, (since.getAsInt() + fight.into()) / DROP_TICKS);
        // What lies is the arc as far as it had grown: from where it fell to the arc's tip then.
        float grown = Math.max(ARC_LEAST, mob.appearance().waited(AbilityTerm.BOND));
        float tipX = x + ((float) rising.get().at().x() - x) * grown;
        float tipY = footY + ((float) rising.get().at().y() - footY) * grown;
        return List.of(new StormTwinsDraw(Piece.BROKEN, x, footY, tipX, tipY, dropped, 1f, mob.cellSize(), seedOf(mob)));
    }

    private static Optional<MobKinCallBack.Rising> risingOf(DefinedEnemyMob mob) {
        Optional<MobKinCallBack> bond = mob.appearance().mechanic(MobKinCallBack.class);
        return bond.isPresent() ? bond.get().rising() : Optional.empty();
    }

    private static int seedOf(DefinedEnemyMob mob) {
        return Long.hashCode(mob.id());
    }
}
