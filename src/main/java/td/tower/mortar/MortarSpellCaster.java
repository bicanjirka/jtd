package td.tower.mortar;

import td.path.Vec2;
import td.tower.AbilityBars;
import td.tower.KeptAnswer;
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
import java.util.function.Function;

/**
 * The Mortar's Air Strike as the player casts it: a line drawn freely, a shell landing every gap along it from where it
 * starts, one strike in the air at a time.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MortarSpellCaster implements SpellCaster {

    private static final Function<List<MortarMechanic>, Optional<AbilityCharge>> CHARGE_OF = MortarSpellCaster::chargeOf;

    private final OwnedMechanics<MortarMechanic> mechanics;
    private final MortarRules rules;
    private final RandomSource random;
    private final TowerStatPublisher published;
    private final AbilityBars bars;
    private final MortarAim aim;
    private final MortarShells shells;
    private final AirStrike strike;
    // Asked for every tick: looked for again only once the mechanics change.
    private final KeptAnswer<List<MortarMechanic>, Optional<AbilityCharge>> keptCharge = KeptAnswer.byIdentity();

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
        return this.keptCharge.get(this.mechanics.all(), CHARGE_OF);
    }

    private static Optional<AbilityCharge> chargeOf(List<MortarMechanic> all) {
        return all.stream().flatMap(mechanic -> mechanic.ability().stream())
                .filter(held -> held.ability().byPlayer()).findFirst();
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
     * A ring per shell where it lands, at its blast: the kinds a plain strike will draw are not known yet, so its rings
     * are a Normal's. A Flare that will call the magazine onto itself is marked as called, and a Nuke as a Nuke.
     */
    @Override
    public AimPreview preview(SpellAim aim) {
        MortarSpec spec = this.rules.now();
        List<HeldShell> load = AirStrike.fixedLoad(spec).orElseGet(() -> plainLoad(spec));
        Vec2 from = aim.from().orElse(aim.at());
        List<Vec2> landings = this.strike.landings(from, this.strike.headingOf(from, aim.at()), load.size());
        boolean calls = spec.landing().calledShells() > 0;
        List<AimMark> marks = new ArrayList<>();
        for (int i = 0; i < load.size(); i++) {
            FiredShell shell = FiredShell.struck(load.get(i), this.published.stats());
            AimMark.Role role = shell.kind() == ShellKind.NUKE ? AimMark.Role.NUKE
                    : calls && shell.kind().callsFire() ? AimMark.Role.CALLED : AimMark.Role.LANDING;
            marks.add(new AimMark.Ring(landings.get(i), this.shells.blastOf(shell).edge(), role));
        }
        return AimPreview.of(this.ready(), marks);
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
            Vec2 from = aim.from().orElse(aim.at());
            double heading = this.strike.headingOf(from, aim.at());
            Vec2 entry = this.strike.fly(load, this.strike.landings(from, heading, load.size()), heading);
            this.bars.payForPlayerCast(held, entry);
        });
        return charge.isPresent();
    }

    /** From the visible enemy in its reach furthest along, back along its lane, so the shells fall on those behind it. */
    @Override
    public Optional<SpellAim> ownAim() {
        return this.aim.furthestInReach(this.rules.now()).map(enemy -> {
            Vec2 at = enemy.position();
            Vec2 ahead = enemy.positionAfter(Math.round(TickRate.TICKS_PER_SECOND));
            return SpellAim.drawn(at, new Vec2(2 * at.x() - ahead.x(), 2 * at.y() - ahead.y()));
        });
    }
}
