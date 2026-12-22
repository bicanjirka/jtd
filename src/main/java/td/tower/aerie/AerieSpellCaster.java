package td.tower.aerie;

import td.enemy.EnemyMob;
import td.path.Lane;
import td.path.Vec2;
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
import java.util.function.Supplier;

/**
 * The spell of an Aerie's stone as the player casts it: Eagles on one enemy near its exit, whose aim lights the end of
 * every lane where they may take one; the Ice Shockwave at once, with no aim. While what a spell sent is still out, no
 * other charge is ready.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class AerieSpellCaster implements SpellCaster {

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
            TowerSite site = AerieSpellCaster.this.site;
            return AerieSpellCaster.this.spells.seesAnEnemy()
                    ? Optional.of(SpellAim.at(new Vec2(site.centerX(), site.centerY()))) : Optional.empty();
        }
    };

    AerieSpellCaster(OwnedMechanics<AerieMechanic> mechanics, AerieSpells spells, TowerSite site,
                     Supplier<List<Lane>> lanes) {
        this.mechanics = mechanics;
        this.spells = spells;
        this.site = site;
        this.lanes = lanes;
    }

    /** Whether it owns a stone with a spell now. */
    boolean owned() {
        return this.charge().isPresent();
    }

    @Override
    public boolean ready() {
        return this.charge().filter(AbilityCharge::isReady).isPresent() && !this.spells.atWork();
    }

    @Override
    public SpellOffer offer() {
        Optional<Stone> stone = this.stone();
        return stone.map(held -> new SpellOffer(held.charge().ability().term(),
                held.mechanic().spell(SHAPE).orElseThrow(), this.ready(held), held.charge().readySince()))
                .orElseThrow(() -> new IllegalStateException("An Aerie without a stone offers no spell"));
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        return this.stone().flatMap(held -> held.mechanic().spell(new Preview(aim, this.ready(held))))
                .orElse(AimPreview.invalid(List.of()));
    }

    @Override
    public boolean cast(SpellAim aim) {
        Optional<Stone> stone = this.stone().filter(this::ready);
        boolean cast = stone.flatMap(held -> held.mechanic().spell(new Casting(aim))).orElse(false);
        stone.filter(_ -> cast).ifPresent(held -> held.charge().spend());
        return cast;
    }

    @Override
    public Optional<SpellAim> ownAim() {
        return this.stone().flatMap(held -> held.mechanic().spell(this.ownAim)).flatMap(aim -> aim);
    }

    private boolean ready(Stone stone) {
        return stone.charge().isReady() && !this.spells.atWork();
    }

    /** The charge of the stone it owns whose spell the player casts: read without building anything, as it is asked every tick. */
    private Optional<AbilityCharge> charge() {
        List<AerieMechanic> all = this.mechanics.all();
        for (int i = 0; i < all.size(); i++) {
            Optional<AbilityCharge> charge = all.get(i).ability().filter(held -> held.ability().byPlayer());
            if (charge.isPresent()) {
                return charge;
            }
        }
        return Optional.empty();
    }

    /** The stone it owns whose spell the player casts, and its charge. */
    private Optional<Stone> stone() {
        for (AerieMechanic mechanic : this.mechanics.all()) {
            Optional<AbilityCharge> charge = mechanic.ability().filter(held -> held.ability().byPlayer());
            if (charge.isPresent()) {
                return Optional.of(new Stone(mechanic, charge.get()));
            }
        }
        return Optional.empty();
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

    /** A stone whose spell the player casts, and the charge that pays for it. */
    private record Stone(AerieMechanic mechanic, AbilityCharge charge) {
    }
}
