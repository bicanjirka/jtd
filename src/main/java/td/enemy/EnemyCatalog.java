package td.enemy;

import td.util.GameStartupException;
import td.wave.WaveScript;
import td.world.GameWorld;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The string-keyed source of buildable enemy types. {@link #builtIn()} returns a fresh catalog of
 * the built-ins; a level may register its own enemies or clone-and-adjust existing ones, scoped to
 * its catalog. Every id is a {@link RankedEnemy}; {@link #register(EnemyDefinition)} registers a
 * one-rank ladder.
 */
public final class EnemyCatalog {

    /** Kept from its first use on: a bench loads a level for every fight, and the ladders never change. */
    private static final EnemyCatalog BUILT_IN = registered();

    private final Map<String, RankedEnemy> rankedEnemies = new LinkedHashMap<>();

    /** A fresh catalog, never shared, so one level's registrations never leak into the next. */
    public static EnemyCatalog builtIn() {
        EnemyCatalog catalog = new EnemyCatalog();
        catalog.rankedEnemies.putAll(BUILT_IN.rankedEnemies);
        return catalog;
    }

    private static EnemyCatalog registered() {
        EnemyCatalog catalog = new EnemyCatalog();
        WalkerEnemy.registerIn(catalog);
        KnightEnemy.registerIn(catalog);
        RunnerEnemy.registerIn(catalog);
        GhostEnemy.registerIn(catalog);
        MenderEnemy.registerIn(catalog);
        RelayEnemy.registerIn(catalog);
        JuggernautEnemy.registerIn(catalog);
        MiteEnemy.registerIn(catalog);
        CourierEnemy.registerIn(catalog);
        SalamanderEnemy.registerIn(catalog);
        MagmaEnemy.registerIn(catalog);
        GolemEnemy.registerIn(catalog);
        YetiEnemy.registerIn(catalog);
        SkirmisherEnemy.registerIn(catalog);
        TemplarEnemy.registerIn(catalog);
        return catalog;
    }

    /**
     * Registers {@code definition} as a one-rank ladder, so every requested rank resolves to it.
     */
    public void register(EnemyDefinition definition) {
        this.register(RankedEnemy.startingAt(definition).build());
    }

    /**
     * @throws GameStartupException for a duplicate id, an id that is a
     * {@link WaveScript#RESERVED_TOKENS reserved token}, a definition {@link DefinitionCheck} rejects, or a spawn chain that
     * becomes cyclic
     */
    public void register(RankedEnemy rankedEnemy) {
        String id = rankedEnemy.id();
        if (WaveScript.isReserved(id)) {
            throw new GameStartupException(
                    "Enemy id '" + id + "' collides with a reserved wave-script token " + WaveScript.RESERVED_TOKENS
                            + ", the w<number> spacing token or a count");
        }
        if (this.rankedEnemies.containsKey(id)) {
            throw new GameStartupException("Duplicate enemy definition id '" + id + "'");
        }
        rankedEnemy.authoredDefinitions().forEach(DefinitionCheck::check);
        this.rankedEnemies.put(id, rankedEnemy);
        this.checkAcyclic(id);
    }

    public boolean contains(String id) {
        return this.rankedEnemies.containsKey(id);
    }

    /** Every registered id, in registration order. */
    public List<String> ids() {
        return List.copyOf(this.rankedEnemies.keySet());
    }

    public RankedEnemy ranked(String id) {
        if (!this.rankedEnemies.containsKey(id)) {
            throw new GameStartupException("No enemy definition registered for id '" + id + "'");
        }
        return this.rankedEnemies.get(id);
    }

    /** {@code id}'s {@link Rank#GRUNT} definition. */
    public EnemyDefinition get(String id) {
        return this.ranked(id).definitionFor(Rank.GRUNT);
    }

    /** {@code id}'s definition at {@code rank}, or at its highest authored rank below that. */
    public EnemyDefinition get(String id, Rank rank) {
        return this.ranked(id).definitionFor(rank);
    }

    /** Builds a live mob from {@code id}'s definition at {@code rank}, or at its ladder's top below that, in full. */
    public EnemyMob spawn(String id, GameWorld gameWorld, int delay, int health, int price, Rank rank) {
        EnemyDefinition definition = this.get(id, rank);
        SpawnParameters spawnParameters = SpawnParameters.atSlot(delay, definition.baseSpeed(), health, price);
        return new DefinedEnemyMob(definition, gameWorld, spawnParameters, this.ranked(id).effectiveRank(rank));
    }

    /**
     * Rejects {@code startId} if its spawn references can lead back to it. A reference to an
     * unregistered id is skipped: it is checked once that id registers.
     */
    private void checkAcyclic(String startId) {
        this.walk(startId, new HashSet<>());
    }

    private void walk(String id, Set<String> visiting) {
        if (!visiting.add(id)) {
            throw new GameStartupException("Enemy definition '" + id + "' has a cyclical spawn chain");
        }
        if (this.rankedEnemies.containsKey(id)) {
            this.rankedEnemies.get(id).authoredDefinitions().forEach(definition -> this.walkAbilities(definition, visiting));
        }
        visiting.remove(id);
    }

    private void walkAbilities(EnemyDefinition definition, Set<String> visiting) {
        for (Ability ability : definition.abilities()) {
            this.walkAction(ability.action(), visiting);
        }
        definition.fight().mechanics().forEach(mechanic -> this.walkBrought(mechanic, visiting));
    }

    private void walkBrought(EnemyMechanic mechanic, Set<String> visiting) {
        mechanic.brings().forEach(id -> this.walkSpawned(id, visiting));
    }

    /** A march names the ranks it calls, so its caster's own kind is no cycle by itself: only a rank called again is. */
    private void walkMarch(MarchAction march, Set<String> visiting) {
        if (!this.rankedEnemies.containsKey(march.definitionId())) {
            return;
        }
        for (Rank rank : march.ranks()) {
            String marched = march.definitionId() + " " + rank;
            if (!visiting.add(marched)) {
                throw new GameStartupException("Enemy definition '" + marched + "' has a cyclical spawn chain");
            }
            this.walkAbilities(this.rankedEnemies.get(march.definitionId()).definitionFor(rank), visiting);
            visiting.remove(marched);
        }
    }

    private void walkSpawned(String id, Set<String> visiting) {
        if (this.rankedEnemies.containsKey(id)) {
            this.walk(id, visiting);
        }
    }

    private void walkAction(AbilityAction action, Set<String> visiting) {
        switch (action) {
            case MarchAction march -> this.walkMarch(march, visiting);
            case BirthAction birth -> this.walkSpawned(birth.definitionId(), visiting);
            case FellCalledAction ignored -> {
            }
            case ApplyEffectAction ignored -> {
            }
            case LeaveZoneAction ignored -> {
            }
            case ShoveAlliesAction ignored -> {
            }
            case RestoringAction ignored -> {
            }
            case FreezeNearAction ignored -> {
            }
            case MechanicAction cast -> this.walkBrought(cast.mechanic(), visiting);
        }
    }
}
