package td.sound.listen;

import org.junit.jupiter.api.Test;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.term.Term;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeNode;
import td.world.GameWorld;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class SpellCuesTest {

    private static final int ANY_PRICE = 1_000_000;

    private final GameWorld world = WorldFixtures.newWorld();

    @Test
    void everySpellThePlayerCastsThroughATowerIsHeardAsItIsReadyAndAsItIsCast() {
        SpellCues cues = SpellCues.builtIn();

        Set<Term> spells = this.everySpellOfATower();

        assertThat(spells).isNotEmpty().allSatisfy(spell -> assertThat(cues.of(spell)).as(spell.title())
                .hasValueSatisfying(row -> assertThat(row).hasNoNullFieldsOrProperties()));
    }

    /**
     * What the towers offer to cast, each built once for every node of its tree, which it buys before all it still can,
     * with every tier's own nodes granted.
     */
    private Set<Term> everySpellOfATower() {
        this.world.playtestRules().setUpgradeGatesIgnored(true);
        this.world.playtestRules().setTiersGranted(true);
        Set<Term> spells = new LinkedHashSet<>();
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            List<UpgradeNode> nodes = TowerFixtures.tower(type, this.world, 0, 0).upgradeTree().nodes();
            for (UpgradeNode first : nodes) {
                this.world.economy().startEconomy(ANY_PRICE, 1);
                Tower tower = TowerFixtures.tower(type, this.world, 0, 0);
                Stream.concat(Stream.of(first), nodes.stream())
                        .forEach(node -> tower.upgradeTree().pathTo(node).forEach(tower::buyUpgrade));
                assertThat(tower.upgrades().owns(first.id())).as("%s owns %s", type, first.displayName()).isTrue();
                // A tower takes up what it was granted as its turn begins, and reads what it bought as its turn comes.
                tower.beginTick(1);
                tower.doTick(1);
                tower.spellCaster().ifPresent(caster -> spells.add(caster.offer().spell()));
            }
        }
        return spells;
    }
}
