package td.tower.aerie;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * How the Aerie's nest makes each new missile: a round of places made in a fixed order, Frost in the plain places and
 * a kind of its own in each special place, which come last. A round is three places, two with a rich brood; each kind
 * owned beside Frost takes one special place, and a stone that fills every special place puts its own missile in
 * each. Every missile the tower makes, a load or a Release's, takes the next place, and the order starts over each
 * wave. Each copy adds to what it holds, so the spec is the same whichever owned node made its copy first; two specs
 * that make alike are equal.
 *
 * @param rich     whether a round is the shorter one
 * @param specials the kinds that have a special place, in their own order
 * @param filling  the kind every special place holds in place of its own, when a stone fills them
 */
record BroodSpec(boolean rich, List<MissileKind> specials, Optional<MissileKind> filling) {

    private static final int ROUND = 3;
    private static final int RICH_ROUND = 2;

    BroodSpec {
        specials = List.copyOf(specials);
    }

    /** Frost missiles only. */
    public static BroodSpec frostOnly() {
        return new BroodSpec(false, List.of(), Optional.empty());
    }

    /** {@code kind} made beside Frost, in a special place of its own. */
    public BroodSpec withSecond(MissileKind kind) {
        return new BroodSpec(this.rich, Stream.concat(this.specials.stream(), Stream.of(kind)).distinct().sorted()
                .toList(), this.filling);
    }

    /** A round one place shorter: the special places come round more often. */
    public BroodSpec richer() {
        return new BroodSpec(true, this.specials, this.filling);
    }

    /** Every special place holds {@code kind}, whichever kind owns it. */
    public BroodSpec fillingEverySpecialPlace(MissileKind kind) {
        return new BroodSpec(this.rich, this.specials, Optional.of(kind));
    }

    /** One missile in how many takes each special place: the length of a round. */
    public int oneIn() {
        return this.rich ? RICH_ROUND : ROUND;
    }

    /** The kind each place of a round holds, in the order they are made. */
    public List<MissileKind> places() {
        List<MissileKind> places = new ArrayList<>();
        int plain = Math.max(0, this.oneIn() - this.specials.size());
        for (int i = 0; i < plain; i++) {
            places.add(MissileKind.FROST);
        }
        this.specials.forEach(kind -> places.add(this.filling.orElse(kind)));
        return List.copyOf(places);
    }

    /** The kind of the {@code made}-th missile it makes, counting from 1. */
    public MissileKind kindOf(int made) {
        List<MissileKind> places = this.places();
        return places.get((made - 1) % places.size());
    }

    /** Whether a missile of {@code kind} may stay in the nest: Frost always, any other kind while a place holds it. */
    public boolean owns(MissileKind kind) {
        // Asked of every Aerie on every tick, so it reads the places off the specials rather than listing them.
        if (kind == MissileKind.FROST) {
            return true;
        }
        for (MissileKind special : this.specials) {
            if (this.filling.orElse(special) == kind) {
                return true;
            }
        }
        return false;
    }
}
