package td.tower.aerie;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermText;
import td.tower.TowerTerm;

import java.util.LinkedHashSet;
import java.util.Set;

/** Ruby or Shade: adds a second kind of missile to the nest, in a special place of the nest's round beside Frost. */
public final class SecondMissileMechanic implements AerieMechanic {

    private final MissileKind kind;
    private final AerieLook look;

    /** {@code kind} beside Frost, the tower wearing {@code look}. */
    public SecondMissileMechanic(MissileKind kind, AerieLook look) {
        if (kind == MissileKind.FROST) {
            throw new IllegalArgumentException("Frost is no second missile");
        }
        this.kind = kind;
        this.look = look;
    }

    @Override
    public AerieSpec refineSpec(AerieSpec spec) {
        return spec.withBrood(spec.brood().withSecond(this.kind)).wearing(this.look);
    }

    @Override
    public Set<Term> applies() {
        Set<Term> applies = new LinkedHashSet<>();
        if (this.kind.withers()) {
            applies.add(EffectKind.WITHERED);
        }
        return Set.copyOf(applies);
    }

    @Override
    public TermText describe() {
        TermText missiles = TermText.of("adds ").plus(this.kind.term()).plus(" missiles");
        if (this.kind.shadow()) {
            missiles = missiles.plus(", which deal ").plus(TowerTerm.SHADOW).plus(" damage,");
        }
        return missiles.plus(" to the ").plus(TowerTerm.NEST)
                .plus(", one in " + BroodSpec.frostOnly().withSecond(this.kind).oneIn());
    }
}
