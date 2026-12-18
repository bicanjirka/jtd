package td.tower.targeting;

import td.enemy.EnemyMob;
import td.enemy.Rank;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Picks an Elite, a Champion or a Boss first, then the candidate closest to leaking. */
public final class HuntedFirstSelector implements TargetSelector {

    @Override
    public Optional<EnemyMob> selectFrom(List<EnemyMob> candidates) {
        Comparator<EnemyMob> hunted = Comparator.comparing(enemy -> hunts(enemy.getRank()));
        return candidates.stream().max(hunted.thenComparingInt(EnemyMob::getProgression));
    }

    /** Whether {@code rank} is hunted: Elite and every rank above it. */
    public static boolean hunts(Rank rank) {
        return rank.compareTo(Rank.ELITE) >= 0;
    }
}
