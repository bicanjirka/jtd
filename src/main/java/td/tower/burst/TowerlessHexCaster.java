package td.tower.burst;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.util.ThreadConfined;

import java.util.List;
import java.util.function.IntSupplier;

/**
 * A Hexer with no tower: the hexes put on through it are paid out by the Hexer's own rules, at a bare Hexer's
 * strength, as shadow hits of the attack it is given, and end where they were put.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class TowerlessHexCaster implements HexCaster {

    private static final HexSpec SPEC = HexSpec.bare();

    private final EnemyRegistry enemies;
    private final IntSupplier boardScale;
    private final AttackProfile attack;
    private final HexKeeper keeper = new HexKeeper(this);

    /** Pays out as {@code attack}'s shadow; {@code boardScale} is the pixels of a cell on the board now. */
    public TowerlessHexCaster(EnemyRegistry enemies, IntSupplier boardScale, AttackProfile attack) {
        this.enemies = enemies;
        this.boardScale = boardScale;
        this.attack = attack;
    }

    /** A hex of {@code kind} just put on {@code enemy}, paid out over the length it was put on for. */
    public void record(EnemyMob enemy, EffectKind kind) {
        enemy.activeEffect(kind).ifPresent(effect -> this.keeper.record(enemy, kind, effect.authoredDurationTicks()));
    }

    /** Each hex it holds on a living enemy, and how strong it is now. */
    public List<HexHold> heldHexes() {
        return this.keeper.held(SPEC);
    }

    /** Pays out every hex it keeps for this tick. */
    public void doTick() {
        this.keeper.doTick(SPEC);
    }

    @Override
    public void payDoom(EnemyMob target, Damage damage, boolean ranItsTime) {
        target.doDamage(damage, this.attack.asShadow());
    }

    @Override
    public float distance(float cells) {
        return cells * this.boardScale.getAsInt();
    }

    @Override
    public EnemyRegistry enemies() {
        return this.enemies;
    }

    @Override
    public void jump(HexJump jump) {
        // Its hexes end where they were put.
    }
}
