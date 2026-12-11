package td.balance;

import td.GameEngine;
import td.enemy.Ability;
import td.enemy.ApplyEffectAction;
import td.enemy.BirthAction;
import td.enemy.BlackoutAction;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.FellCalledAction;
import td.enemy.FreezeTowersAction;
import td.enemy.LeaveZoneAction;
import td.enemy.Rank;
import td.enemy.RestoringAction;
import td.enemy.ShoveAlliesAction;
import td.enemy.SignalAction;
import td.enemy.SquadAction;
import td.level.LevelDefinition;
import td.util.RandomSource;
import td.wave.Wave;
import td.world.GameHost;
import td.world.LoadedLevel;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The enemy kinds a level can send, and the key a kind at a rank goes by in the balance sheets. */
public final class LevelKinds {

    /** The kind every other is compared with: the plain mob. */
    public static final String PLAIN = "walker";
    private static final long SEED = 1L;

    private LevelKinds() {
    }

    /**
     * Every enemy a round can send: the catalog's kinds but those only ever spawned by another enemy (eggs,
     * reinforcements, broods), unless a round of this level sends one itself.
     */
    static List<String> probedKinds(LevelDefinition level) {
        EnemyCatalog catalog = catalogOf(level);
        Set<String> spawned = new LinkedHashSet<>();
        for (String id : catalog.ids()) {
            for (Rank rank : Rank.values()) {
                for (Ability ability : catalog.get(id, rank).abilities()) {
                    switch (ability.action()) {
                        // It calls enemies that stand on their own.
                        case SquadAction _ -> {
                        }
                        case BirthAction birth -> spawned.add(birth.definitionId());
                        case ApplyEffectAction _ -> {
                        }
                        case LeaveZoneAction _ -> {
                        }
                        case ShoveAlliesAction _ -> {
                        }
                        case FreezeTowersAction _ -> {
                        }
                        case RestoringAction _ -> {
                        }
                        case FellCalledAction _ -> {
                        }
                        case BlackoutAction _ -> {
                        }
                        case SignalAction _ -> {
                        }
                    }
                }
            }
        }
        Set<String> sent = new LinkedHashSet<>(kindsIn(level));
        return catalog.ids().stream().filter(id -> sent.contains(id) || !spawned.contains(id)).toList();
    }

    private static EnemyCatalog catalogOf(LevelDefinition level) {
        EnemyCatalog catalog = EnemyCatalog.builtIn();
        level.customEnemies().forEach(catalog::register);
        level.customRankedEnemies().forEach(catalog::register);
        return catalog;
    }

    /** The kinds the level's rounds send, in the order they first appear. */
    private static List<String> kindsIn(LevelDefinition level) {
        GameEngine engine = new GameEngine(GameHost.noOp(), RandomSource.seeded(SEED));
        engine.loadLevel(level);
        LoadedLevel loaded = engine.getGameWorld().level();
        Set<String> kinds = new LinkedHashSet<>();
        for (int round = 0; round < loaded.waveCount(); round++) {
            for (Wave wave : loaded.wavesAt(round)) {
                wave.enemySet().stream().map(EnemyDefinition::id).forEach(kinds::add);
            }
        }
        return List.copyOf(kinds);
    }
}
