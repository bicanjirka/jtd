package td.tower.burst;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.tower.KeptAnswer;
import td.tower.SpellCooldowns;
import td.tower.ability.SpellCooldown;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A fork's spell as the player casts it: the Stormcaller's Storm Cloud, a circle anywhere that takes the enemy nearest
 * where it is cast, and the Hexer's Effigy, on one enemy anywhere. While a cloud stands no other is ready.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BurstSpellCaster {

    private final OwnedMechanics<BurstMechanic> mechanics;
    private final Supplier<BurstSpec> spec;
    private final EnemyRegistry enemies;
    private final SpellCooldowns cooldowns;
    private final BurstClouds clouds;
    private final BurstEffigies effigies;
    private final BurstCasts casts;
    private final Function<List<BurstMechanic>, Optional<SpellCaster>> make = this::casterOf;
    // Asked for every tick: made again only once the mechanics change.
    private final KeptAnswer<List<BurstMechanic>, Optional<SpellCaster>> made = KeptAnswer.byIdentity();

    BurstSpellCaster(OwnedMechanics<BurstMechanic> mechanics, Supplier<BurstSpec> spec, EnemyRegistry enemies,
                     SpellCooldowns cooldowns, BurstClouds clouds, BurstEffigies effigies, BurstCasts casts) {
        this.mechanics = mechanics;
        this.spec = spec;
        this.enemies = enemies;
        this.cooldowns = cooldowns;
        this.clouds = clouds;
        this.effigies = effigies;
        this.casts = casts;
    }

    /**
     * The caster of the player's spell it owns now, if it owns one: bound to that spell and its cooldown as its mechanic
     * holds them, so a change of its mechanics between two questions never makes them disagree.
     */
    Optional<SpellCaster> now() {
        return this.made.get(this.mechanics.all(), this.make);
    }

    private Optional<SpellCaster> casterOf(List<BurstMechanic> all) {
        return all.stream().flatMap(mechanic -> mechanic.playerSpell()
                .flatMap(spell -> mechanic.cooldown().<SpellCaster>map(cooldown -> new Held(spell, cooldown))).stream())
                .findFirst();
    }

    /** One spell and its cooldown. */
    private final class Held implements SpellCaster {

        private final BurstSpell spell;
        private final SpellCooldown cooldown;

        private Held(BurstSpell spell, SpellCooldown cooldown) {
            this.spell = spell;
            this.cooldown = cooldown;
        }

        @Override
        public SpellOffer offer() {
            AimShape shape = switch (this.spell) {
                case BurstSpell.Cloud _ -> AimShape.CIRCLE;
                case BurstSpell.Effigy _ -> AimShape.ENEMY;
            };
            return SpellCooldowns.offer(this.cooldown.state().term(), shape, this.ready(), Optional.of(this.cooldown));
        }

        @Override
        public AimPreview preview(SpellAim aim) {
            float cell = BurstSpellCaster.this.clouds.cellPixels();
            return switch (this.spell) {
                case BurstSpell.Cloud cloud -> {
                    float reach = cloud.radiusCells() * cell;
                    yield AimPreview.of(this.ready(), cloudTakes(aim).map(enemy -> around(enemy, reach))
                            .orElseGet(() -> List.of(new AimMark.Ring(aim.at(), reach, AimMark.Role.REACH),
                                    new AimMark.Ring(aim.at(), StormCloudMechanic.SNAP_CELLS * cell, AimMark.Role.SNAP))));
                }
                case BurstSpell.Effigy effigy -> AimPreview.atUnit(this.ready() && aim.enemy().isPresent(),
                        aim.enemy().flatMap(BurstEffigies::refusalOf),
                        aim.enemy().map(enemy -> around(enemy, effigy.radiusCells() * cell)).orElse(List.of()));
            };
        }

        @Override
        public boolean cast(SpellAim aim) {
            if (!this.preview(aim).valid()) {
                return false;
            }
            boolean marks = BurstSpellCaster.this.spec.get().spellsMark();
            Optional<Vec2> shown = switch (this.spell) {
                case BurstSpell.Cloud cloud -> BurstSpellCaster.this.clouds.formAt(aim.at(), cloudTakes(aim), cloud, marks);
                case BurstSpell.Effigy effigy -> aim.enemy().flatMap(enemy -> BurstSpellCaster.this.effigies.bind(enemy, effigy, marks)
                        ? Optional.of(enemy.position()) : Optional.empty());
            };
            shown.ifPresent(at -> {
                BurstSpellCaster.this.cooldowns.startOver(this.cooldown, at);
                BurstSpellCaster.this.casts.notePlayerCast(this.cooldown.state().term());
            });
            return shown.isPresent();
        }

        @Override
        public Optional<SpellAim> ownAim() {
            if (!this.ready()) {
                return Optional.empty();
            }
            List<EnemyMob> inReach = BurstSpellCaster.this.spec.get().reach().matching(BurstSpellCaster.this.enemies);
            return switch (this.spell) {
                case BurstSpell.Cloud cloud -> BurstSpellCaster.this.clouds.thickest(inReach, cloud.radiusCells()).map(SpellAim::on);
                case BurstSpell.Effigy effigy -> BurstSpellCaster.this.effigies.pick(inReach, effigy.radiusCells()).map(SpellAim::on);
            };
        }

        /** Whether the cooldown is over and the spell is free to cast: while a cloud stands, none other forms. */
        @Override
        public boolean ready() {
            boolean atWork = switch (this.spell) {
                case BurstSpell.Cloud _ -> BurstSpellCaster.this.clouds.standing();
                case BurstSpell.Effigy _ -> false;
            };
            return this.cooldown.isReady() && !atWork;
        }
    }

    /** What a spell standing on {@code enemy} shows: it, and the spell's reach round it. */
    private static List<AimMark> around(EnemyMob enemy, float reach) {
        return List.of(new AimMark.Unit(enemy), new AimMark.Around(enemy, reach, AimMark.Role.REACH));
    }

    /** The enemy a cloud cast at {@code aim} takes: the one aimed at, else the visible one nearest within its snap. */
    private Optional<EnemyMob> cloudTakes(SpellAim aim) {
        return aim.enemy().or(() -> this.clouds.takenAt(aim.at(), StormCloudMechanic.SNAP_CELLS));
    }
}
