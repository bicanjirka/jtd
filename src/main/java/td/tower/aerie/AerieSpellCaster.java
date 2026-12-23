package td.tower.aerie;

import td.enemy.EnemyMob;
import td.path.Lane;
import td.path.Vec2;
import td.tower.AbilityBars;
import td.tower.KeptAnswer;
import td.tower.TowerSite;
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
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The spell of an Aerie's stone as the player casts it: Eagles on one enemy near its exit, whose aim lights the end of
 * every lane where they may take one; the Ice Shockwave at once, with no aim. While what a spell sent is still out, no
 * other charge is ready.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class AerieSpellCaster {

    /** How each spell is aimed. */
    private static final SpellActions<AimShape> SHAPE = new SpellActions<>() {
        @Override
        public AimShape eagles(float nearCells, float flyCells, float backCells, float carryCells) {
            return AimShape.ENEMY;
        }

        @Override
        public AimShape ring(float cellsPerSecond, float points) {
            return AimShape.GLOBAL;
        }
    };

    private final OwnedMechanics<AerieMechanic> mechanics;
    private final AerieSpells spells;
    private final AbilityBars bars;
    private final TowerSite site;
    private final Supplier<List<Lane>> lanes;

    /** Where the tower's own eye would cast: eagles for the enemy nearest its exit, a ring while one is in range. */
    private final SpellActions<Optional<SpellAim>> ownAim = new SpellActions<>() {
        @Override
        public Optional<SpellAim> eagles(float nearCells, float flyCells, float backCells, float carryCells) {
            return AerieSpellCaster.this.spells.prey(nearCells).map(SpellAim::on);
        }

        @Override
        public Optional<SpellAim> ring(float cellsPerSecond, float points) {
            return AerieSpellCaster.this.spells.seesAnEnemy()
                    ? Optional.of(SpellAim.at(AerieSpellCaster.this.nest())) : Optional.empty();
        }
    };

    private final Function<List<AerieMechanic>, Optional<SpellCaster>> make = this::casterOf;
    // Asked for every tick: made again only once the mechanics change.
    private final KeptAnswer<List<AerieMechanic>, Optional<SpellCaster>> made = KeptAnswer.byIdentity();

    AerieSpellCaster(OwnedMechanics<AerieMechanic> mechanics, AerieSpells spells, AbilityBars bars,
                     TowerSite site, Supplier<List<Lane>> lanes) {
        this.mechanics = mechanics;
        this.spells = spells;
        this.bars = bars;
        this.site = site;
        this.lanes = lanes;
    }

    /**
     * The caster of the spell of the stone it owns now, if it owns one: bound to that stone and its charge, so a change of
     * its mechanics between two questions never makes them disagree.
     */
    Optional<SpellCaster> now() {
        return this.made.get(this.mechanics.all(), this.make);
    }

    private Optional<SpellCaster> casterOf(List<AerieMechanic> all) {
        return all.stream().flatMap(stone -> stone.ability().filter(held -> held.ability().byPlayer())
                .flatMap(charge -> stone.spell(SHAPE).<SpellCaster>map(shape -> new Held(stone, shape, charge)))
                .stream()).findFirst();
    }

    /** One stone, how its spell is aimed, and the charge that pays for it. */
    private final class Held implements SpellCaster {

        private final AerieMechanic stone;
        private final AimShape shape;
        private final AbilityCharge charge;

        private Held(AerieMechanic stone, AimShape shape, AbilityCharge charge) {
            this.stone = stone;
            this.shape = shape;
            this.charge = charge;
        }

        @Override
        public boolean ready() {
            return this.charge.isReady() && !AerieSpellCaster.this.spells.atWork();
        }

        @Override
        public SpellOffer offer() {
            return new SpellOffer(this.charge.ability().term(), this.shape, this.ready(), this.charge.readySince());
        }

        @Override
        public AimPreview preview(SpellAim aim) {
            return this.stone.spell(new Preview(aim, this.ready())).orElse(AimPreview.invalid(List.of()));
        }

        @Override
        public boolean cast(SpellAim aim) {
            boolean cast = this.ready() && this.stone.spell(new Casting(aim)).orElse(false);
            if (cast) {
                AerieSpellCaster.this.bars.payForPlayerCast(this.charge, this.charge.ability().term(),
                        AerieSpellCaster.this.nest());
            }
            return cast;
        }

        @Override
        public Optional<SpellAim> ownAim() {
            return this.stone.spell(AerieSpellCaster.this.ownAim).flatMap(aim -> aim);
        }
    }

    /** Where the tower stands. */
    private Vec2 nest() {
        return new Vec2(this.site.centerX(), this.site.centerY());
    }

    /** The end of each lane within {@code nearCells} of its exit, where eagles may take an enemy. */
    private List<AimMark> nearExits(float nearCells) {
        List<Lane> all = this.lanes.get();
        double near = nearCells * this.site.cellPixels();
        List<AimMark> stretches = new ArrayList<>(all.size());
        for (int lane = 0; lane < all.size(); lane++) {
            int index = lane;
            all.get(lane).course().ifPresent(path -> stretches.add(new AimMark.Stretch(index,
                    Math.max(0, path.totalLength() - near), path.totalLength(), AimMark.StretchRole.PREY)));
        }
        return stretches;
    }

    /** What a cast at {@code aim} would do, with a charge {@code ready} or not. */
    private final class Preview implements SpellActions<AimPreview> {

        private final SpellAim aim;
        private final boolean ready;

        private Preview(SpellAim aim, boolean ready) {
            this.aim = aim;
            this.ready = ready;
        }

        @Override
        public AimPreview eagles(float nearCells, float flyCells, float backCells, float carryCells) {
            Optional<EnemyMob> prey = this.aim.enemy();
            List<AimMark> marks = new ArrayList<>(AerieSpellCaster.this.nearExits(nearCells));
            prey.ifPresent(enemy -> marks.add(new AimMark.Unit(enemy)));
            return AimPreview.of(this.ready && prey.filter(enemy -> AerieSpellCaster.this.spells.eaglesMayTake(enemy,
                    nearCells)).isPresent(), marks);
        }

        @Override
        public AimPreview ring(float cellsPerSecond, float points) {
            return AimPreview.of(this.ready, List.of());
        }
    }

    /** The cast at {@code aim}: whether it took. */
    private final class Casting implements SpellActions<Boolean> {

        private final SpellAim aim;

        private Casting(SpellAim aim) {
            this.aim = aim;
        }

        @Override
        public Boolean eagles(float nearCells, float flyCells, float backCells, float carryCells) {
            AerieSpells spells = AerieSpellCaster.this.spells;
            Optional<EnemyMob> prey = this.aim.enemy().filter(enemy -> spells.eaglesMayTake(enemy, nearCells));
            prey.ifPresent(enemy -> spells.sendEagles(enemy, flyCells, backCells, carryCells));
            return prey.isPresent();
        }

        @Override
        public Boolean ring(float cellsPerSecond, float points) {
            AerieSpellCaster.this.spells.sendRing(cellsPerSecond, points);
            return true;
        }
    }
}
