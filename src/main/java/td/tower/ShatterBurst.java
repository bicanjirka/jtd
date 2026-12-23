package td.tower;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.IceKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;

/**
 * A Shatter: the ice a tower made bursting as it ends, on every other enemy close by, and the bursts the board still
 * draws, which outlast a wave's end. Which ice may burst is the tower's {@link IceLedger}; this part only bursts it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class ShatterBurst {

    private final TowerSite site;
    private final TurnClock clock;
    private final EnemyRegistry enemies;
    private final TowerHits hits;
    private final List<ShatterMark> marks = new ArrayList<>();

    public ShatterBurst(TowerSite site, TurnClock clock, EnemyRegistry enemies, TowerHits hits) {
        this.site = site;
        this.clock = clock;
        this.enemies = enemies;
        this.hits = hits;
    }

    /**
     * The {@code ice} round {@code frozen} bursts: every other enemy within {@code radiusCells} of it takes
     * {@code damage}, sent as {@code profile}.
     */
    public void burst(EnemyMob frozen, IceKind ice, Damage damage, AttackProfile profile, float radiusCells) {
        float radius = radiusCells * this.site.cellPixels();
        InRangeTargetQuery.around(frozen, radius).matching(this.enemies)
                .forEach(enemy -> this.hits.deal(enemy, damage, profile));
        this.marks.add(new ShatterMark(frozen.position(), radius, this.clock.now(), ice));
    }

    /** Lets go of the bursts the board no longer draws at {@code gameTime}. */
    public void forget(int gameTime) {
        this.marks.removeIf(mark -> MomentMemory.forgets(mark.startedAtTick(), gameTime));
    }

    /** The ice that burst lately, for the shards the board draws. */
    public List<ShatterMark> marks() {
        return this.marks.isEmpty() ? List.of() : List.copyOf(this.marks);
    }
}
