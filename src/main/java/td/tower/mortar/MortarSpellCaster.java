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
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The Mortar's Air Strike as the player casts it: a line drawn freely, the shells landing evenly along it with
 * their middle where it was pressed, one strike in the air at a time.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class MortarSpellCaster implements SpellCaster {

    /** About what passes between the cast and its shells' landing. */
    private static final int MEETS_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    /** The headings its own aim weighs, over half a turn. */
    private static final int WAYS = 8;
    /** Long enough on any board to give a heading. */
    private static final double LINE_PIXELS = 1_000;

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

    /** Over one of the visible enemies on the board, the way on which its shells catch the most of them. */
    @Override
    public Optional<SpellAim> ownAim() {
        List<Vec2> met = this.aim.visibleAfter(MEETS_TICKS);
        List<FiredShell> load = AirStrike.load(this.rules.now()).stream()
                .map(shell -> FiredShell.of(shell, this.published.stats())).toList();
        return met.stream().flatMap(MortarSpellCaster::waysOver)
                .max(Comparator.comparingLong(way -> this.caught(this.runOf(way, load.size()), load, met)));
    }

    private static Stream<SpellAim> waysOver(Vec2 at) {
        // Either end of a line gives the same shells but for their order.
        return IntStream.range(0, WAYS).mapToDouble(way -> Math.PI * way / WAYS)
                .mapToObj(heading -> SpellAim.drawn(at, new Vec2(at.x() + LINE_PIXELS * Math.cos(heading),
                        at.y() + LINE_PIXELS * Math.sin(heading))));
    }

    /** How often a shell of {@code load} dropped on {@code run} catches one of {@code met}. */
    private long caught(AirStrike.Run run, List<FiredShell> load, List<Vec2> met) {
        long caught = 0;
        for (int i = 0; i < load.size(); i++) {
            Vec2 lands = run.landings().get(i);
            float edge = this.shells.blastOf(load.get(i)).edge();
            caught += met.stream().filter(at -> Math.hypot(at.x() - lands.x(), at.y() - lands.y()) <= edge).count();
        }
        return caught;
    }
}
