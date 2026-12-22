package td.ui.being;


/** The parts of a being made larger or smaller, their places and their sizes alike. */
final class PartGrowth {

    private PartGrowth() {
    }

    /** {@code point}, {@code by} as far from {@code round}. */
    static BeingPoint grown(BeingPoint point, double by, BeingPoint round) {
        return new BeingPoint(round.x() + (point.x() - round.x()) * by, round.y() + (point.y() - round.y()) * by,
                round.z() + (point.z() - round.z()) * by);
    }

    /** {@code part} with it all {@code by} as far from {@code round} and as large; a halo keeps its reach. */
    static BeingPart grown(BeingPart part, double by, BeingPoint round) {
        return switch (part) {
            case BeingPart.Ball b -> new BeingPart.Ball(grown(b.at(), by, round), b.radius() * by, b.color(), b.material(),
                    b.face(), b.alpha(), b.bite());
            case BeingPart.Limb l -> new BeingPart.Limb(grown(l.from(), by, round), l.fromRadius() * by,
                    grown(l.to(), by, round), l.toRadius() * by, l.color(), l.material(), l.alpha(), l.upright());
            case BeingPart.Plate p -> new BeingPart.Plate(grown(p.middle(), by, round), scaled(p.across(), by),
                    scaled(p.up(), by), p.squareness(), p.front(), p.back());
            case BeingPart.Veil v -> new BeingPart.Veil(grown(v.middle(), by, round), scaled(v.across(), by),
                    scaled(v.up(), by), v.color(), v.alpha());
            case BeingPart.Halo h -> new BeingPart.Halo(grown(h.at(), by, round), h.radius(), h.color(), h.alpha());
            case BeingPart.Mark m -> new BeingPart.Mark(m.path().stream().map(point -> grown(point, by, round)).toList(),
                    m.normal(), m.width() * by, m.color());
            case BeingPart.Facet f -> new BeingPart.Facet(f.corners().stream().map(point -> grown(point, by, round)).toList(),
                    f.color(), f.finish());
            case BeingPart.Band b -> new BeingPart.Band(grown(b.from(), by, round), grown(b.to(), by, round), b.color());
            case BeingPart.Bend b -> new BeingPart.Bend(b.path().stream()
                    .map(knot -> grown(knot, by, round)).toList(), b.color(), b.tip(),
                    b.tipFrom());
        };
    }

    /** {@code part} shrunk round its own middle, its light with it. */
    static BeingPart shrunk(BeingPart part, double size) {
        return switch (grown(part, size, part.middle())) {
            case BeingPart.Halo halo -> new BeingPart.Halo(halo.at(), halo.radius() * size, halo.color(), halo.alpha());
            case BeingPart other -> other;
        };
    }

    private static BeingPart.Knot grown(BeingPart.Knot knot, double by, BeingPoint round) {
        return new BeingPart.Knot(grown(knot.at(), by, round), knot.radius() * by);
    }

    private static BeingPoint scaled(BeingPoint vector, double by) {
        return new BeingPoint(vector.x() * by, vector.y() * by, vector.z() * by);
    }
}
