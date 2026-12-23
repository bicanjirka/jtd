package td.ui.enemy;

import td.enemy.Affix;
import td.enemy.CarriedAffix;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.KindAffix;
import td.enemy.Rank;
import td.enemy.StatAffix;
import td.enemy.TrickAffix;
import td.ui.render.AffixLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.util.List;
import java.util.Optional;

/** An enemy's body as its art reads it: where it stands, its heading, its rank, its affix, its stride and its cast. */
final class EnemyBodyFrameBuilder {

    /** What a body shows an affix by. */
    private record ShownAffix(Affix affix, AffixLook look) {
    }

    /** What it is before what it wears before what exalts it. */
    private static final List<ShownAffix> SHOWN = List.of(new ShownAffix(KindAffix.IRON, AffixLook.IRON),
            new ShownAffix(StatAffix.ARMORED, AffixLook.ARMORED), new ShownAffix(TrickAffix.EXALTED, AffixLook.EXALTED));

    private EnemyBodyFrameBuilder() {
    }

    /** {@code mob}'s body at ({@code x}, {@code y}), its stride {@code interpolationAlpha} of the way into this tick. */
    static EnemyBodyDraw drawn(EnemyLook look, DefinedEnemyMob mob, float x, float y, double heading,
            float scale, float cloak, double interpolationAlpha) {
        Optional<CastWindUp> windUp = mob.moments().casting().windUp();
        float cast = windUp.isPresent() ? windUp.get().fill() : 0f;
        return new EnemyBodyDraw(look, x, y, heading, scale, cloak, rankOf(mob.getRank()),
                (float) mob.appearance().walked(interpolationAlpha), cast,
                mob.appearance().phase().isFight() ? BossFrameBuilder.wears(mob, look) : 0,
                affixOf(mob.definition().affixes()));
    }

    /** The one of {@code affixes} its body shows: the pip tells the rest. */
    private static AffixLook affixOf(List<CarriedAffix> affixes) {
        for (ShownAffix row : SHOWN) {
            for (CarriedAffix carried : affixes) {
                if (carried.affix() == row.affix()) {
                    return row.look();
                }
            }
        }
        return AffixLook.NONE;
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
