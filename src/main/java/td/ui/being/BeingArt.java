package td.ui.being;

/**
 * A being and the seed its uneven paint comes from: what one set of kept pictures shows. {@link BeingArts} gives equal
 * beings the same one for as long as anything holds it, so an art lives with the pictures made of it and its being
 * goes when the last of them does. Whoever keeps arts holds their beings too, so what keeps them must be bounded.
 *
 * <p>Arts are told apart by identity: a being is slow to hash, and every kept picture is looked up by its art.
 */
public final class BeingArt {

    private final Name name;
    private final int number;
    private final double reach;

    BeingArt(Name name, int number) {
        this.name = name;
        this.number = number;
        this.reach = name.being().extent().reach();
    }

    /** What equal arts have in common. Only its art holds it, so a weak key of it lasts as long as the art. */
    record Name(Being being, long seed) {
    }

    public Being being() {
        return this.name.being();
    }

    /** Never given to another art: names it in the key of what must not hold its being. */
    public int number() {
        return this.number;
    }

    long seed() {
        return this.name.seed();
    }

    /** How far the being reaches, in body radii. */
    double reach() {
        return this.reach;
    }
}
