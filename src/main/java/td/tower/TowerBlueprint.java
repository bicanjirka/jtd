package td.tower;

import td.tower.upgrade.UpgradeTree;

import java.util.function.Function;

/**
 * What a tower of one kind is built from.
 *
 * @param type its type
 * @param tree its upgrade tree
 * @param base its stats as authored
 * @param kind builds its kind's behaviour from the parts that behaviour uses
 */
public record TowerBlueprint<K extends TowerKind>(TowerFactory.Type type, UpgradeTree tree, TowerBaseStats base,
                                                  Function<TowerParts, K> kind) {
}
