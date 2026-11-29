package td.tower;

import java.util.Optional;

/** The mark a kind of tower leaves, which a light that carries marks takes from the towers it lights. */
public interface KindMark {
    /** The mark it leaves; empty for a kind that leaves none. */
    Optional<PrismMark> prismMark();
}
