package td.ui.enemy;

import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.Rank;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.util.Optional;

/** An enemy's body as its art reads it: where it stands, its heading, its rank, its stride and its cast. */
final class EnemyBodyFrameBuilder {

    private EnemyBodyFrameBuilder() {
    }

    /** {@code mob}'s body at ({@code x}, {@code y}), its stride {@code interpolationAlpha} of the way into this tick. */
    static EnemyBodyDraw drawn(EnemyLook look, DefinedEnemyMob mob, float x, float y, double heading,
            float scale, float cloak, double interpolationAlpha) {
        Optional<CastWindUp> windUp = mob.moments().casting().windUp();
        float cast = windUp.isPresent() ? windUp.get().fill() : 0f;
        return new EnemyBodyDraw(look, x, y, heading, scale, cloak, rankOf(mob.getRank()),
                (float) mob.appearance().walked(interpolationAlpha), cast,
                mob.appearance().phase().isFight() ? BossFrameBuilder.wears(mob, look) : 0);
    }

    static RankLook rankOf(Rank rank) {
        return switch (rank) {
            case GRUNT -> RankLook.GRUNT;
            case SOLDIER -> RankLook.SOLDIER;
            case VETERAN -> RankLook.VETERAN;
            case ELITE -> RankLook.ELITE;
            case CHAMPION, BOSS -> RankLook.CHAMPION;
        };
    }
}
