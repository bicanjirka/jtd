package td.result;

import td.tower.TowerBests;
import td.tower.TowerFactory;

import java.util.Optional;

/** The biggest single hit and the biggest blast any tower of the level landed; empty where none did. */
public record HitRecords(Optional<BestHit> hit, Optional<BestBlast> blast) {

    private static final HitRecords NONE = new HitRecords(Optional.empty(), Optional.empty());

    /** @param damage in hundredths */
    public record BestHit(long damage, TowerFactory.Type by) {
    }

    /**
     * @param damage what it dealt across every enemy it caught, in hundredths
     * @param caught how many those were
     */
    public record BestBlast(long damage, int caught, TowerFactory.Type by) {
    }

    public static HitRecords none() {
        return NONE;
    }

    /** These and {@code bests}, which towers of type {@code by} landed; the earlier stands on a tie. */
    public HitRecords or(TowerFactory.Type by, TowerBests bests) {
        boolean harder = bests.hit() > this.hit.map(BestHit::damage).orElse(0L);
        boolean wider = bests.blast() > this.blast.map(BestBlast::damage).orElse(0L);
        return new HitRecords(
                harder ? Optional.of(new BestHit(bests.hit(), by)) : this.hit,
                wider ? Optional.of(new BestBlast(bests.blast(), bests.blastCaught(), by)) : this.blast);
    }
}
