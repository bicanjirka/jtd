package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.CalderaDraw;
import td.ui.render.CalderaDraw.Piece;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes the Caldera's fire: the smoke that trails from its crater, the light that breaks out of it as it gathers
 * itself to erupt, the fire it throws up and the cracks of lava it leaves round it for a while.
 */
final class CalderaFrameBuilder implements BossBody {

    private static final float FISSURES_CELLS = 2.6f;
    private static final float SMOKE_CELLS = 1.5f;
    private static final float SMOKE_ERUPTED_CELLS = 3f;
    private static final float RAYS_CELLS = 3.2f;
    private static final float ERUPTION_CELLS = 5f;
    /** How long the eruption lasts: what is left of the turn once it breaks, and then on the tick clock. */
    private static final float TURN_SECONDS = 1.2f;
    private static final int AFTER_TICKS = MomentLength.SLOW.ticks();
    private static final float ERUPTION_SECONDS = TURN_SECONDS + (float) MomentLength.SLOW.seconds();
    private static final int COOLING_TICKS = 3 * MomentLength.LINGER.ticks();

    @Override
    public int wears(DefinedEnemyMob mob) {
        return CalderaPoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        float gathered = BossFight.gathered(fight.mob());
        float open = gathered < 1f ? gathered * gathered : cooling(fight);
        return open > 0f ? List.of(piece(Piece.FISSURES, fight, at, footY, FISSURES_CELLS, open)) : List.of();
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        float craterY = footY - fight.mob().getBodyScale() * CalderaPoses.CRATER_UP;
        float gathered = BossFight.gathered(fight.mob());
        CalderaPoses worn = CalderaPoses.of(fight.mob());
        List<BossDraw> draws = new ArrayList<>();
        if (worn.crust() == CalderaPoses.Crust.FROZEN) {
            draws.add(piece(Piece.CORE, fight, at, craterY, 1f, 1f));
        } else {
            float cells = worn.erupted() ? SMOKE_ERUPTED_CELLS : SMOKE_CELLS;
            draws.add(piece(Piece.SMOKE, fight, at, craterY, cells, worn.crust() == CalderaPoses.Crust.WARM ? 1f : 0f));
        }
        if (gathered < 1f) {
            draws.add(piece(Piece.RAYS, fight, at, craterY, RAYS_CELLS, gathered));
        }
        float erupted = erupted(fight);
        if (erupted < 1f) {
            draws.add(piece(Piece.ERUPTION, fight, at, craterY, ERUPTION_CELLS, erupted));
        }
        return draws;
    }

    /** How far through its eruption it is, 0 as its crust breaks; 1 before it and once it is over. */
    private static float erupted(BossFight fight) {
        if (fight.mob().appearance().phase().shown() == 0) {
            return 1f;
        }
        float broken = fight.broken();
        if (broken < 1f) {
            return broken * TURN_SECONDS / ERUPTION_SECONDS;
        }
        float since = fight.since(Moment.PHASE_BEGAN, AFTER_TICKS);
        return since < 0f ? 1f : Math.min(1f, (TURN_SECONDS + since / TickRate.TICKS_PER_SECOND) / ERUPTION_SECONDS);
    }

    /** How open the ground it broke still is, 1 as it erupts down to 0 once it has cooled. */
    private static float cooling(BossFight fight) {
        if (fight.mob().appearance().phase().shown() == 0) {
            return 0f;
        }
        float since = fight.since(Moment.PHASE_BEGAN, COOLING_TICKS);
        return since < 0f ? 0f : 1f - (float) Easing.inOut(0.5, 1, since / COOLING_TICKS);
    }

    private static CalderaDraw piece(Piece piece, BossFight fight, EnemyStatusSpot at, float y, float cells, float share) {
        return new CalderaDraw(piece, at.x(), y, cells * fight.mob().cellSize(), fight.mob().appearance().headingRadians(),
                share, at.seconds(), at.signAlpha());
    }
}
