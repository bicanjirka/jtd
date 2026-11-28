package td.zone;

import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;

import java.util.function.BiFunction;

/** A pool a zone's pulse adds its strength to. */
enum FedPool {
    BURN(EffectKind.BURN, Effect::burn),
    POISON(EffectKind.POISON, Effect::poison);

    private final EffectKind kind;
    private final BiFunction<Damage, DamageSink, Effect> fed;

    FedPool(EffectKind kind, BiFunction<Damage, DamageSink, Effect> fed) {
        this.kind = kind;
        this.fed = fed;
    }

    EffectKind kind() {
        return this.kind;
    }

    Effect fedWith(Damage fuel, DamageSink sink) {
        return this.fed.apply(fuel, sink);
    }
}
