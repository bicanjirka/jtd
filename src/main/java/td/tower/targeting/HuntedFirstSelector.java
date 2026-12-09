package td.tower.targeting;

import td.enemy.EnemyMob;
import td.enemy.Rank;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Picks an Elite or a Champion first, then the candidate closest to leaking. */
public final class HuntedFirstSelector implements TargetSelector {

    @Override
    public Optional<EnemyMob> selectFrom(List<EnemyMob> candidates) {
        Comparator<EnemyMob> hunted = Comparator.comparing(enemy -> hunts(enemy.getRank()));
        return candidates.stream().max(hunted.thenComparingInt(EnemyMob::getProgression));
    }

    /** Whether {@code rank} is hunted: the top of the ladder, Elite and Champion, and never a Boss, which is off it. */
    public static boolean hunts(Rank rank) {
        return rank == Rank.ELITE || rank == Rank.CHAMPION;
    }
}
