package td.enemy;

import java.util.Optional;

/** An enemy as a shot that will break its cast claims it, so that only one is spent on the cast at a time. */
public interface CastClaimTaker {

    /**
     * Claims the cast it winds up for the one shot that will break it; empty while it casts nothing, while a hit is
     * already breaking the cast, or while another shot holds it.
     */
    Optional<CastClaim> claimCast();
}
