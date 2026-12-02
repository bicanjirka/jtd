package td.tower.obelisk;

import td.path.Vec2;
import td.tower.MomentMemory;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;

/** Where the Sundial's shadow struck over the last {@link MomentMemory#TICKS}, kept for the board to draw. */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class ShadowStrikes {

    private final List<ShadowHit> hits = new ArrayList<>();

    /** Lets go of the strikes the board no longer draws. */
    void forgetOld(int gameTime) {
        this.hits.removeIf(hit -> MomentMemory.forgets(hit.atTick(), gameTime));
    }

    void struck(Vec2 at, float factor, int gameTime) {
        this.hits.add(new ShadowHit(at, factor, gameTime));
    }

    /** The strikes kept, oldest first. */
    public List<ShadowHit> recent() {
        return this.hits.isEmpty() ? List.of() : List.copyOf(this.hits);
    }
}
