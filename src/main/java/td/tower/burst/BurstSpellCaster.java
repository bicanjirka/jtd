package td.tower.burst;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.tower.ability.AbilityCharge;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * A fork's spell as the player casts it: the Stormcaller's Storm Cloud, a circle anywhere that takes the enemy nearest
 * where it is cast, and the Hexer's Effigy, on one enemy anywhere. While a cloud stands no other charge is ready.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class BurstSpellCaster implements SpellCaster {

    private final OwnedMechanics<BurstMechanic> mechanics;
    private final Supplier<BurstSpec> spec;
    private final EnemyRegistry enemies;
    private final BurstParts parts;

    BurstSpellCaster(OwnedMechanics<BurstMechanic> mechanics, Supplier<BurstSpec> spec, EnemyRegistry enemies,
                     BurstParts parts) {
        this.mechanics = mechanics;
        this.spec = spec;
        this.enemies = enemies;
        this.parts = parts;
    }

    /** Whether it owns a spell the player casts now. */
    boolean owned() {
        return this.spell().isPresent();
    }

    @Override
    public SpellOffer offer() {
        Optional<Owned> owned = this.spell();
        Owned held = owned.orElseThrow();
        AimShape shape = switch (held.spell()) {
            case BurstSpell.Cloud _ -> AimShape.CIRCLE;
            case BurstSpell.Effigy _ -> AimShape.ENEMY;
        };
        return new SpellOffer(held.charge().ability().term(), shape, this.ready(held), held.charge().readySince());
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        return this.spell().map(held -> this.preview(held, aim)).orElse(AimPreview.invalid(List.of()));
    }

    private AimPreview preview(Owned held, SpellAim aim) {
        float cell = this.parts.clouds().cellPixels();
        List<AimMark> marks = new ArrayList<>(2);
        boolean valid = this.ready(held);
        switch (held.spell()) {
            case BurstSpell.Cloud cloud -> {
                marks.add(new AimMark.Ring(aim.at(), cloud.radiusCells() * cell, AimMark.Role.REACH));
                this.cloudTakes(aim).ifPresent(enemy -> marks.add(new AimMark.Unit(enemy)));
            }
            case BurstSpell.Effigy effigy -> {
                aim.enemy().ifPresent(enemy -> {
                    marks.add(new AimMark.Unit(enemy));
                    marks.add(new AimMark.Ring(enemy.position(), effigy.radiusCells() * cell, AimMark.Role.REACH));
                });
                valid &= aim.enemy().filter(BurstEffigies::bindable).isPresent();
            }
        }
        return AimPreview.of(valid, marks);
    }

    @Override
    public boolean cast(SpellAim aim) {
        Optional<Owned> owned = this.spell().filter(this::ready);
        if (owned.isEmpty()) {
            return false;
        }
        Owned held = owned.get();
        boolean marks = this.spec.get().spellsMark() && SpellMarkMechanic.isSpell(held.charge().ability());
        boolean cast = switch (held.spell()) {
            case BurstSpell.Cloud cloud -> this.parts.clouds().formAt(aim.at(), this.cloudTakes(aim), cloud, marks);
            case BurstSpell.Effigy effigy -> aim.enemy().filter(enemy -> this.parts.effigies().bind(enemy, effigy, marks))
                    .isPresent();
        };
        if (cast) {
            held.charge().spend();
            this.parts.casts().notePlayerCast(held.charge().ability().term());
        }
        return cast;
    }

    @Override
    public Optional<SpellAim> ownAim() {
        Optional<Owned> owned = this.spell().filter(this::ready);
        if (owned.isEmpty()) {
            return Optional.empty();
        }
        List<EnemyMob> inReach = this.spec.get().reach().matching(this.enemies);
        return switch (owned.get().spell()) {
            case BurstSpell.Cloud cloud -> this.parts.clouds().thickest(inReach, cloud.radiusCells()).map(SpellAim::on);
            case BurstSpell.Effigy effigy -> this.parts.effigies().pick(inReach, effigy.radiusCells()).map(SpellAim::on);
        };
    }

    /** The enemy a cloud cast at {@code aim} takes: the one aimed at, else the visible one nearest within its snap. */
    private Optional<EnemyMob> cloudTakes(SpellAim aim) {
        return aim.enemy().or(() -> this.parts.clouds().takenAt(aim.at(), StormCloudMechanic.SNAP_CELLS));
    }

    private boolean ready(Owned held) {
        boolean atWork = switch (held.spell()) {
            case BurstSpell.Cloud _ -> this.parts.clouds().standing();
            case BurstSpell.Effigy _ -> false;
        };
        return held.charge().isReady() && !atWork;
    }

    /** The player's spell it owns and the charge that pays for it, if it owns one. */
    private Optional<Owned> spell() {
        for (BurstMechanic mechanic : this.mechanics.all()) {
            Optional<BurstSpell> spell = mechanic.playerSpell();
            Optional<AbilityCharge> charge = mechanic.ability();
            if (spell.isPresent() && charge.isPresent()) {
                return Optional.of(new Owned(spell.get(), charge.get()));
            }
        }
        return Optional.empty();
    }

    private record Owned(BurstSpell spell, AbilityCharge charge) {
    }
}
