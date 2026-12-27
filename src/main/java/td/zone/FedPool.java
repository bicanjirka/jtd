package td.zone;

import td.damage.Damage;
import td.damage.DamageType;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;

import java.util.function.BiFunction;

/** A pool a zone's pulse adds its strength to, and the damage its fuel burns as. */
enum FedPool {
    BURN(EffectKind.BURN, DamageType.MAGIC, Effect::burn),
    POISON(EffectKind.POISON, DamageType.PHYSICAL, Effect::poison);

    private final EffectKind kind;
    private final DamageType type;
    private final BiFunction<Damage, DamageSink, Effect> fed;

    FedPool(EffectKind kind, DamageType type, BiFunction<Damage, DamageSink, Effect> fed) {
        this.kind = kind;
        this.type = type;
        this.fed = fed;
    }

    EffectKind kind() {
        return this.kind;
    }

    /** The pool holding {@code strength} damage units of fuel. */
    Effect fedWith(int strength, DamageSink sink) {
        return this.fed.apply(Damage.of(this.type, strength), sink);
    }
}
