package td.enemy;

import td.damage.AttackOrigin;
import td.util.ThreadConfined;
import td.world.GameWorld;
import td.world.LoadedLevel;

import java.util.List;
import java.util.Optional;

/** The mechanics of one mob, in the order its definition lists them; nearly every mob has none. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MobMechanics {

    private static final MobMechanics NONE = new MobMechanics(List.of());

    private final List<MobMechanic> all;

    private MobMechanics(List<MobMechanic> all) {
        this.all = all;
    }

    /** Those a mob of {@code definition} begins with on lane {@code pathIndex} of {@code level}. */
    static MobMechanics of(EnemyDefinition definition, LoadedLevel level, int pathIndex) {
        List<EnemyMechanic> mechanics = definition.fight().mechanics();
        return mechanics.isEmpty() ? NONE
                : new MobMechanics(mechanics.stream().map(mechanic -> mechanic.begin(definition, level, pathIndex)).toList());
    }

    void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        for (MobMechanic mechanic : this.all) {
            mechanic.follow(mob, world, gameTime);
        }
    }

    void lies(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        for (MobMechanic mechanic : this.all) {
            mechanic.lies(mob, world, gameTime);
        }
    }

    void hurtBy(DefinedEnemyMob mob, AttackOrigin attacker, int units) {
        for (MobMechanic mechanic : this.all) {
            mechanic.hurtBy(mob, attacker, units);
        }
    }

    boolean letOthersRestore() {
        for (MobMechanic mechanic : this.all) {
            if (mechanic.letsOthersRestore()) {
                return true;
            }
        }
        return false;
    }

    /** The one kept as {@code type}, if the mob has it. */
    <T extends MobMechanic> Optional<T> find(Class<T> type) {
        for (MobMechanic mechanic : this.all) {
            if (type.isInstance(mechanic)) {
                return Optional.of(type.cast(mechanic));
            }
        }
        return Optional.empty();
    }

    /** What the sheet of {@code mob}, whose they are, says of them among its traits. */
    List<TraitEntry> traitEntries(DefinedEnemyMob mob) {
        return this.all.stream().flatMap(mechanic -> mechanic.traitEntry(mob).stream()).toList();
    }
}
