package td.tower.mortar;

import td.path.Vec2;
import td.tower.SpellCooldowns;
import td.tower.TowerStatPublisher;
import td.tower.TowerTerm;
import td.tower.ability.SpellCooldown;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Mortar's Air Strike as the player casts it: a line drawn freely, the shells landing evenly along it with
 * their middle where it was pressed, one strike in the air at a time.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MortarSpellCaster implements SpellCaster {

    private final MortarRules rules;
    private final TowerStatPublisher published;
    private final SpellCooldowns cooldowns;
    private final MortarAim aim;
    private final MortarShells shells;
    private final AirStrike strike;

    MortarSpellCaster(MortarRules rules, TowerStatPublisher published, SpellCooldowns cooldowns, MortarAim aim,
                      MortarShells shells, AirStrike strike) {
        this.rules = rules;
        this.published = published;
        this.cooldowns = cooldowns;
        this.aim = aim;
        this.shells = shells;
        this.strike = strike;
    }

    /** Whether it owns an Air Strike now. */
    boolean owned() {
        return this.cooldowns.first().isPresent();
    }

    /** Whether the cooldown is over and no strike is in the air. */
    @Override
    public boolean ready() {
        return !this.strike.flying() && this.cooldowns.first().filter(SpellCooldown::isReady).isPresent();
    }

    @Override
    public SpellOffer offer() {
        return SpellCooldowns.offer(TowerTerm.AIR_STRIKE, AimShape.LINE_FREE, this.ready(), this.cooldowns.first());
    }

    /**
     * Each shell where it lands, at its blast. A Flare that will call shells onto itself is marked as calling, and a
     * Nuke as a Nuke.
     */
    @Override
    public AimPreview preview(SpellAim aim) {
        MortarSpec spec = this.rules.now();
        List<HeldShell> load = AirStrike.load(spec);
        AirStrike.Run run = this.runOf(aim, load.size());
        boolean calls = spec.landing().calledShells() > 0;
        List<AimMark.Landing> landings = new ArrayList<>();
        for (int i = 0; i < load.size(); i++) {
            FiredShell shell = FiredShell.of(load.get(i), this.published.stats());
            AimMark.Shell kind = shell.kind() == ShellKind.NUKE ? AimMark.Shell.NUKE
                    : calls && shell.kind().callsFire() ? AimMark.Shell.CALLING : AimMark.Shell.PLAIN;
            landings.add(new AimMark.Landing(run.landings().get(i), this.shells.blastOf(shell).edge(), kind));
        }
        return AimPreview.of(this.ready(), List.of(new AimMark.Strike(run.entry(), run.exit(), landings)));
    }

    private AirStrike.Run runOf(SpellAim aim, int shells) {
        return this.strike.run(aim.from().orElse(aim.at()), aim.at(), shells);
    }

    @Override
    public boolean cast(SpellAim aim) {
        Optional<SpellCooldown> cooldown = this.cooldowns.first().filter(_ -> this.ready());
        cooldown.ifPresent(held -> {
            MortarSpec spec = this.rules.now();
            List<FiredShell> load = AirStrike.load(spec).stream()
                    .map(shell -> FiredShell.of(shell, this.published.stats())).toList();
            AirStrike.Run run = this.runOf(aim, load.size());
            this.strike.fly(load, run);
            this.cooldowns.startOver(held, run.entry());
        });
        return cooldown.isPresent();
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
            double half = this.strike.halfRun(AirStrike.load(spec).size()) / length;
            Vec2 middle = new Vec2(at.x() - (ahead.x() - at.x()) * half, at.y() - (ahead.y() - at.y()) * half);
            double cell = this.strike.cellPixels() / length;
            return SpellAim.drawn(middle, new Vec2(middle.x() - (ahead.x() - at.x()) * cell,
                    middle.y() - (ahead.y() - at.y()) * cell));
        });
    }
}
