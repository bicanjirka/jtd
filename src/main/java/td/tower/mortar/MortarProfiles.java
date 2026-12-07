package td.tower.mortar;

import td.damage.Damage;
import td.effect.EffectKind;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.TowerStats;
import td.tower.upgrade.OwnedMechanics;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What the pane shows of a Mortar's shells: what each kind it can load does as it would fire it now, and its magazine
 * lined up as the next firing is sent.
 */
final class MortarProfiles {

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final OwnedMechanics<MortarMechanic> mechanics;
    private final MortarRules rules;
    private final MortarMagazine magazine;
    private final MortarShells shells;
    /** What each kind does, and the stats and mechanics it was worked out for. */
    private volatile Optional<Profiled> profiles = Optional.empty();

    MortarProfiles(TowerSite site, TowerStatPublisher published, OwnedMechanics<MortarMechanic> mechanics,
                   MortarRules rules, MortarMagazine magazine, MortarShells shells) {
        this.site = site;
        this.published = published;
        this.mechanics = mechanics;
        this.rules = rules;
        this.magazine = magazine;
        this.shells = shells;
    }

    /** Its magazine as the pane shows it. */
    MagazineView view() {
        MortarSpec spec = this.rules.now();
        MortarMagazine.Sent sent = this.magazine.sent();
        List<HeldShell> held = sent.magazine().held();
        int loads = Math.min(spec.volley().shells(), held.size());
        List<LinedUpShell> next = spec.volley().sequence(held.subList(0, loads));
        List<LinedUpShell> lined = new ArrayList<>(next);
        held.subList(loads, held.size()).forEach(shell -> lined.add(LinedUpShell.held(shell)));
        ShellKind back = held.getLast().kind();
        List<MagazineView.NextShell> behind = spec.magazine().nextBehind(back).entrySet().stream()
                .filter(entry -> entry.getValue() > 0f)
                .map(entry -> new MagazineView.NextShell(
                        MortarShells.asFired(HeldShell.behind(entry.getKey(), Optional.of(back)), spec), entry.getValue()))
                .toList();
        return MagazineView.of(lined.stream().map(shell -> shell.withShell(MortarShells.asFired(shell.shell(), spec))).toList(),
                next.size(), this.magazine.chances(), this.profiles()).withSent(sent.count()).withNext(behind);
    }

    /** What each kind it can load does as it would fire it now; worked out again only as its stats or nodes change. */
    List<ShellProfile> profiles() {
        List<MortarMechanic> owned = this.mechanics.all();
        TowerStats stats = this.published.stats();
        return this.profiles.filter(last -> last.stats() == stats && last.owned().equals(owned)).orElseGet(() -> {
            MortarSpec spec = this.rules.of(owned);
            Profiled fresh = new Profiled(stats, owned,
                    this.profiledShells(spec).stream().map(shell -> this.profileOf(shell, stats, spec)).toList());
            this.profiles = Optional.of(fresh);
            return fresh;
        }).profiles();
    }

    /** Every kind it can load, and with Coated Shells a Normal carrying each payload it can load. */
    private List<HeldShell> profiledShells(MortarSpec spec) {
        List<ShellKind> kinds = this.magazine.loadableKinds(this.mechanics.all());
        List<HeldShell> shells = new ArrayList<>(kinds.stream().map(kind -> new HeldShell(kind, Optional.empty())).toList());
        kinds.stream().filter(ShellKind::isPayload).map(payload -> HeldShell.behind(ShellKind.NORMAL, Optional.of(payload)))
                .map(shell -> MortarShells.asFired(shell, spec)).filter(shell -> shell.carried().isPresent())
                .forEach(shells::add);
        return List.copyOf(shells);
    }

    private ShellProfile profileOf(HeldShell held, TowerStats stats, MortarSpec spec) {
        ShellKind kind = held.kind();
        FiredShell shell = new FiredShell(kind, held.carried(), stats);
        MortarShells.BlastRadii radii = this.shells.blastOf(shell, spec);
        float cell = this.site.cellPixels();
        int damage = kind.damage(stats.damage(), stats.value(TowerStat.NORMAL_DAMAGE),
                stats.value(TowerStat.HEAVY_DAMAGE));
        Set<EffectKind> applies = EnumSet.noneOf(EffectKind.class);
        if (spec.crackStacks() > 0) {
            applies.add(EffectKind.CRACKED);
        }
        applies.addAll(kind.applies());
        held.carried().flatMap(ShellKind::ground).ifPresent(ground -> {
            ground.kind().fuels().ifPresent(applies::add);
            ground.kind().slows().ifPresent(applies::add);
        });
        if (kind == ShellKind.HEAVY) {
            spec.heavy().applies().ifPresent(applies::add);
        }
        ShellProfile profile = ShellProfile.of(kind, Damage.of(kind.damageType(), damage),
                this.shells.flight(shell).speed() * TickRate.TICKS_PER_SECOND / cell,
                new ShellProfile.Blast(radii.core() / cell, radii.edge() / cell, radii.edgeShare(), List.copyOf(applies)));
        ShellProfile carrying = held.carried().flatMap(payload -> payload.ground().map(ground -> profile.withCarry(
                new ShellProfile.Carry(payload, ground.kind(), MortarShells.carriedShare(ground, spec)))))
                .orElse(profile);
        return kind.ground().map(ground -> carrying.withGround(new ShellProfile.Ground(ground.kind(),
                        this.shells.groundRadius(kind, ground, radii, spec) / cell,
                        MortarShells.groundLifetime(kind, ground, spec), ground.pulse())))
                .orElse(carrying);
    }

    private record Profiled(TowerStats stats, List<MortarMechanic> owned, List<ShellProfile> profiles) {
    }
}
