package td.tower.burst;

import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.Effect;
import td.effect.EffectCategory;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.HealthReadout;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.NearestSelector;
import td.util.ThreadConfined;

import java.util.List;

/**
 * The hexes one caster has out, and what they pay: a Doom that ran out lands its share of what it recorded, and with
 * Contagion a hex whose carrier was killed moves on whole, a Doom with its record. The caster records each hex it puts
 * on and runs this at the start of its tick.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class HexKeeper {

    private final HexCaster caster;
    private final HexLedger ledger = new HexLedger();

    public HexKeeper(HexCaster caster) {
        this.caster = caster;
    }

    /** A hex of {@code kind}, cast for {@code castTicks}, just went on {@code enemy}. */
    public void record(EnemyMob enemy, EffectKind kind, int castTicks) {
        this.ledger.record(enemy, kind, castTicks);
    }

    /** A hex of {@code kind} jumped onto {@code enemy} carrying {@code stored}; it merges with one already there. */
    public void recordJump(EnemyMob enemy, EffectKind kind, int castTicks, long stored) {
        this.ledger.recordJump(enemy, kind, castTicks, stored);
    }

    /**
     * Whether {@code enemy} carries a Doom another caster laid. That one alone pays it out: a second Doom landing there
     * may lengthen it, and records nothing of its own.
     */
    boolean anothersDoom(EnemyMob enemy, EffectKind kind) {
        return kind == EffectKind.DOOM && enemy.hasEffect(kind)
                && this.ledger.watched().stream().noneMatch(watched -> watched.enemy() == enemy && watched.kind() == kind);
    }

    /** Pays out what happened to the hexes since the last tick, as {@code spec} has them bite. */
    public void doTick(HexSpec spec) {
        if (this.ledger.isEmpty()) {
            return;
        }
        for (HexEvent event : this.ledger.settle()) {
            switch (event) {
                case HexEvent.Ended ended -> {
                    if (ended.kind() == EffectKind.DOOM) {
                        this.payDoom(ended.enemy(), ended.stored(), ended.ranItsTime(), spec);
                    }
                }
                case HexEvent.Gone gone -> {
                    if (spec.contagion() && gone.enemy().wasKilled()) {
                        gone.hexes().forEach(hex -> this.spread(gone.enemy(), hex));
                    }
                }
            }
        }
    }

    /** Doom's payout: its share of the {@code stored} damage, as one shadow hit of true damage. */
    private void payDoom(EnemyMob enemy, long stored, boolean ranItsTime, HexSpec spec) {
        int payout = Math.round(stored * spec.doomShare());
        if (payout > 0) {
            this.caster.payDoom(enemy, Damage.trueDamage(DamageType.MAGIC, payout), ranItsTime);
        }
    }

    /** Each hex it watches on a living enemy, as strong as {@code spec} makes it. */
    public List<HexHold> held(HexSpec spec) {
        return this.ledger.watched().stream()
                .map(watched -> new HexHold(watched.enemy(), watched.kind(), strength(watched, spec),
                        watched.enemy().activeEffect(watched.kind()).map(Effect::remainingTicks).orElse(0)))
                .toList();
    }

    private static float strength(HexLedger.Watched watched, HexSpec spec) {
        if (watched.kind() == EffectKind.DOOM) {
            return doomShare(watched.enemy(), Math.round(watched.stored() * spec.doomShare()));
        }
        if (watched.kind() == EffectKind.BLIGHT) {
            return Math.clamp(watched.enemy().activeEffect(EffectKind.BLIGHT).map(Effect::grownSlow).orElse(0f)
                    / BlightHex.SLOW_AT_END, 0f, 1f);
        }
        return 0f;
    }

    /** What a Doom of {@code payout} units takes of {@code enemy}'s maximum health now, at most {@code 1}. */
    static float doomShare(EnemyMob enemy, int payout) {
        return share(enemy, Math.round(payout * enemy.trueDamageShare()));
    }

    /** {@code units} against {@code enemy}'s maximum health, at most {@code 1}. */
    static float share(HealthReadout enemy, long units) {
        return Math.min(1f, (float) units / Math.max(1, DamageUnits.ofPoints(enemy.getMaxHealthPoints())));
    }

    /** How many hexes of {@code kind} it watches on living enemies. */
    public int holding(EffectKind kind) {
        return (int) this.ledger.watched().stream().filter(watched -> watched.kind() == kind).count();
    }

    /**
     * The hex on the dead enemy moves on whole, with the time it had left as it was cast, the slow it had grown to and
     * what it recorded, to the nearest enemy within reach that carries no hex; with none there it ends.
     */
    private void spread(EnemyMob dead, HexEvent.CarriedHex carried) {
        dead.activeEffect(carried.kind()).ifPresent(effect -> {
            int ticks = Math.max(1, Math.round((float) effect.remainingTicks() * carried.castTicks()
                    / Math.max(1, effect.authoredDurationTicks())));
            new NearestSelector(dead.getX(), dead.getY()).selectFrom(
                    InRangeTargetQuery.around(dead, this.caster.distance(HexSpec.SPREAD_CELLS))
                            .matching(this.caster.enemies()).stream()
                            .filter(enemy -> !enemy.isDead() && !hexed(enemy))
                            .toList())
                    .ifPresent(next -> this.caster.jump(new HexJump(new HexEvent.CarriedHex(carried.kind(), ticks,
                            carried.stored()), dead.position(), next, effect.grownSlow())));
        });
    }

    private static boolean hexed(EnemyMob enemy) {
        return enemy.activeEffectKinds().stream().anyMatch(kind -> kind.category() == EffectCategory.HEX);
    }
}
