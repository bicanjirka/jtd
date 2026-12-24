package td.tower.mortar;

import td.path.Vec2;
import td.tower.AbilityBars;
import td.tower.TowerStatPublisher;
import td.tower.TowerTerm;
import td.tower.ability.AbilityCharge;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.tower.upgrade.OwnedMechanics;
import td.util.RandomSource;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * The Mortar's Air Strike as the player casts it: a line drawn freely, the shells landing a gap apart along it with
 * their middle where it was pressed, one strike in the air at a time.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MortarSpellCaster implements SpellCaster {

    private final OwnedMechanics<MortarMechanic> mechanics;
    private final MortarRules rules;
    private final RandomSource random;
    private final TowerStatPublisher published;
    private final AbilityBars bars;
    private final MortarAim aim;
    private final MortarShells shells;
    private final AirStrike strike;

    MortarSpellCaster(OwnedMechanics<MortarMechanic> mechanics, MortarRules rules, RandomSource random,
                      TowerStatPublisher published, AbilityBars bars, MortarAim aim, MortarShells shells,
                      AirStrike strike) {
        this.mechanics = mechanics;
        this.rules = rules;
        this.random = random;
        this.published = published;
        this.bars = bars;
        this.aim = aim;
        this.shells = shells;
        this.strike = strike;
    }

    /** The charge of the Air Strike it owns, if it owns one. */
    private Optional<AbilityCharge> charge() {
        List<MortarMechanic> all = this.mechanics.all();
        for (int i = 0; i < all.size(); i++) {
            Optional<AbilityCharge> charge = all.get(i).ability().filter(held -> held.ability().byPlayer());
            if (charge.isPresent()) {
                return charge;
            }
        }
        return Optional.empty();
    }

    /** Whether it owns an Air Strike now. */
    boolean owned() {
        return this.charge().isPresent();
    }

    /** Whether a charge is in and no strike is in the air. */
    @Override
    public boolean ready() {
        return !this.strike.flying() && this.charge().filter(AbilityCharge::isReady).isPresent();
    }

    @Override
    public SpellOffer offer() {
        int since = this.charge().map(AbilityCharge::readySince).orElse(0);
        return new SpellOffer(TowerTerm.AIR_STRIKE, AimShape.LINE_FREE, this.ready(), since);
    }

    /**
     * Each shell where it lands, at its blast: the kinds a plain strike will draw are not known yet, so its landings
     * are a Normal's. A Flare that will call the magazine onto itself is marked as called, and a Nuke as a Nuke.
     */
    @Override
    public AimPreview preview(SpellAim aim) {
        MortarSpec spec = this.rules.now();
        List<HeldShell> load = AirStrike.fixedLoad(spec).orElseGet(() -> plainLoad(spec));
        AirStrike.Run run = this.runOf(aim, load.size());
        boolean calls = spec.landing().calledShells() > 0;
        List<AimMark.Landing> landings = new ArrayList<>();
        for (int i = 0; i < load.size(); i++) {
            FiredShell shell = FiredShell.struck(load.get(i), this.published.stats());
            AimMark.Shell kind = shell.kind() == ShellKind.NUKE ? AimMark.Shell.NUKE
                    : calls && shell.kind().callsFire() ? AimMark.Shell.CALLING : AimMark.Shell.PLAIN;
            landings.add(new AimMark.Landing(run.landings().get(i), this.shells.blastOf(shell).edge(), kind));
        }
        return AimPreview.of(this.ready(), List.of(new AimMark.Strike(run.entry(), run.exit(), landings)));
    }

    private AirStrike.Run runOf(SpellAim aim, int shells) {
        return this.strike.run(aim.from().orElse(aim.at()), aim.at(), shells);
    }

    private static List<HeldShell> plainLoad(MortarSpec spec) {
        HeldShell normal = MortarShells.asFired(HeldShell.behind(ShellKind.NORMAL, Optional.empty()), spec);
        return Collections.nCopies(AirStrikeMechanic.SHELLS, normal);
    }

    @Override
    public boolean cast(SpellAim aim) {
        Optional<AbilityCharge> charge = this.charge().filter(_ -> this.ready());
        charge.ifPresent(held -> {
            MortarSpec spec = this.rules.now();
            List<FiredShell> load = AirStrike.load(spec, this.random).stream()
                    .map(shell -> FiredShell.struck(shell, this.published.stats())).toList();
            AirStrike.Run run = this.runOf(aim, load.size());
            this.strike.fly(load, run);
            this.bars.payForPlayerCast(held, run.entry());
        });
        return charge.isPresent();
    }

    /** From the visible enemy in its reach furthest along, back along its lane, so the shells fall on those behind it. */
    @Override
    public Optional<SpellAim> ownAim() {
        MortarSpec spec = this.rules.now();
        return this.aim.furthestInReach(spec).map(enemy -> {
            Vec2 at = enemy.position();
            Vec2 ahead = enemy.positionAfter(Math.round(TickRate.TICKS_PER_SECOND));
            double length = Math.hypot(ahead.x() - at.x(), ahead.y() - at.y());
            if (length == 0) {
                return SpellAim.drawn(at, at);
            }
            // The first shell on the enemy, so the middle lies half the run behind it.
            int shells = AirStrike.fixedLoad(spec).map(List::size).orElse(AirStrikeMechanic.SHELLS);
            double half = this.strike.halfRun(shells) / length;
            Vec2 middle = new Vec2(at.x() - (ahead.x() - at.x()) * half, at.y() - (ahead.y() - at.y()) * half);
            double cell = this.strike.cellPixels() / length;
            return SpellAim.drawn(middle, new Vec2(middle.x() - (ahead.x() - at.x()) * cell,
                    middle.y() - (ahead.y() - at.y()) * cell));
        });
    }
}
