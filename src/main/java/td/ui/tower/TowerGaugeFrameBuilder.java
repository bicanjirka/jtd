package td.ui.tower;

import td.term.Term;
import td.tower.ShotCount;
import td.tower.Tower;
import td.tower.TowerTerm;
import td.tower.TowerVisitor;
import td.tower.ability.AbilityState;
import td.tower.aerie.AerieTower;
import td.tower.aerie.MissileKind;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstTower;
import td.tower.mortar.MortarTower;
import td.tower.mortar.ShellKind;
import td.tower.obelisk.ObeliskTower;
import td.tower.scorcher.ScorcherFuel;
import td.tower.scorcher.ScorcherTower;
import td.tower.scorcher.TankLevel;
import td.tower.sniper.SniperTells;
import td.tower.sniper.SniperTower;
import td.tower.spell.SpellCaster;
import td.ui.render.LoadedMissile;
import td.ui.render.LoadedShell;
import td.ui.render.SpellLook;
import td.ui.render.TowerGaugeDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes the gauges at a tower's foot: what of its inner state the Info pane shows that its art gives only as mood.
 * A tower shows one only while it tells something; a visit returns no row when there is nothing to draw.
 */
final class TowerGaugeFrameBuilder implements TowerVisitor<List<TowerGaugeDraw.Row>> {

    /** The most places a nest shows in one row. */
    static final int NEST_ROW = 7;

    private final int gameTime;

    TowerGaugeFrameBuilder(int gameTime) {
        this.gameTime = gameTime;
    }

    /** Steady Aim's stacks; none while it holds none. */
    static TowerGaugeDraw.Gauge tally(int stacks, float fadeShare) {
        return stacks > 0 ? new TowerGaugeDraw.Tally(stacks, Math.clamp(fadeShare, 0f, 1f)) : null;
    }

    /**
     * A pip per ability in {@code abilities}; none for a tower that owns none, or while every one is ready and it is not
     * {@code engaged}, so it waits with nothing to say. A charge ready for the player always shows: it is the player's to
     * spend.
     */
    static TowerGaugeDraw.Gauge charges(List<AbilityState> abilities, boolean engaged) {
        return charges(abilities, engaged, Optional.empty());
    }

    /** The same, the spell the player casts wearing the pip of {@code cast} where that is there. */
    private static TowerGaugeDraw.Gauge charges(List<AbilityState> abilities, boolean engaged, Optional<SpellCaster> cast) {
        if (abilities.isEmpty() || allReady(abilities) && !engaged && !holdsPlayersCharge(abilities)) {
            return null;
        }
        TowerGaugeDraw.Pip[] pips = new TowerGaugeDraw.Pip[abilities.size()];
        for (int i = 0; i < pips.length; i++) {
            AbilityState state = abilities.get(i);
            Term spell = cast.isPresent() && state.ability().byPlayer() ? cast.get().offer().spell() : state.ability().term();
            pips[i] = new TowerGaugeDraw.Pip(SpellTermLooks.of(spell), state.bar().readyShare());
        }
        return new TowerGaugeDraw.Charges(List.of(pips));
    }

    /**
     * The whole magazine, front first, the next firing's {@code loading} shells ahead; none while it holds only Normals,
     * since plain shells tell nothing the tower's art does not.
     */
    static TowerGaugeDraw.Gauge queue(List<ShellKind> magazine, int loading) {
        LoadedShell[] shells = new LoadedShell[magazine.size()];
        boolean special = false;
        for (int i = 0; i < shells.length; i++) {
            ShellKind kind = magazine.get(i);
            special |= kind != ShellKind.NORMAL;
            shells[i] = ProjectileFrameBuilder.loadedShellOf(kind.look());
        }
        return special ? new TowerGaugeDraw.Queue(List.of(shells), Math.min(loading, shells.length)) : null;
    }

    /**
     * How full the tank is, in the colour of the {@code fuel} it holds; none while it is full and its tower is not
     * {@code engaged}, so it waits with nothing to say.
     */
    static TowerGaugeDraw.Gauge fill(TankLevel tank, ScorcherFuel fuel, boolean engaged) {
        return tank.isFull() && !engaged ? null
                : new TowerGaugeDraw.Fill(tank.share(), ScorcherEffectFrameBuilder.fireOf(fuel));
    }

    /** A row of what is there of {@code left} and {@code right}; no row of neither. */
    private static List<TowerGaugeDraw.Row> row(TowerGaugeDraw.Gauge left, TowerGaugeDraw.Gauge right) {
        if (left == null) {
            return row(right);
        }
        return right == null ? row(left) : List.of(TowerGaugeDraw.Row.of(left, right));
    }

    private static List<TowerGaugeDraw.Row> row(TowerGaugeDraw.Gauge gauge) {
        return gauge == null ? List.of() : List.of(TowerGaugeDraw.Row.of(gauge));
    }

    /**
     * Its rounds and its spells over its stacks. The upper row shows as long as the stacks do and the lower one is there
     * without any, so no gauge changes its place or its size as another comes and goes.
     */
    @Override
    public List<TowerGaugeDraw.Row> visitSniperTower(Tower tower, SniperTower sniper) {
        int stacks = sniper.steadyAimStacks();
        TowerGaugeDraw.Gauge rounds = rounds(sniper.tells());
        boolean tells = stacks > 0 || sniper.getCurrentTarget().isPresent() || !allReady(tower.abilities())
                || hasBegun(sniper.tells()) || holdsPlayersCharge(tower.abilities());
        List<TowerGaugeDraw.Row> over = tells ? row(rounds, charges(tower.abilities(), true)) : List.of();
        TowerGaugeDraw.Gauge tally = tally(stacks, sniper.steadyAimFadeShare());
        if (over.isEmpty()) {
            return row(tally);
        }
        return List.of(over.getFirst(), tally == null ? TowerGaugeDraw.Row.of() : TowerGaugeDraw.Row.of(tally));
    }

    /** Whether the rifle has fired a shot toward its Fourth. */
    private static boolean hasBegun(SniperTells tells) {
        Optional<ShotCount> count = tells.fourthShot();
        return count.isPresent() && count.get().begun() > 0;
    }

    /** How far the rifle has come toward its Fourth Shot, as the round that is; none while it owns none. */
    static TowerGaugeDraw.Gauge rounds(SniperTells tells) {
        Optional<ShotCount> count = tells.fourthShot();
        Optional<TowerTerm> round = tells.fourthRound();
        if (count.isEmpty() || round.isEmpty()) {
            return null;
        }
        return new TowerGaugeDraw.Rounds(SniperEffectFrameBuilder.roundOf(List.of(round.get())),
                count.get().begun(), count.get().every());
    }

    @Override
    public List<TowerGaugeDraw.Row> visitBurstTower(Tower tower, BurstTower burst) {
        return row(charges(tower.abilities(), burst.scene().seesAnEnemy()));
    }

    /** Its magazine and its spell beside it. */
    @Override
    public List<TowerGaugeDraw.Row> visitMortarTower(Tower tower, MortarTower mortar) {
        return row(queue(mortar.scene().magazine().shells(), mortar.scene().loadingCount()),
                charges(tower.abilities(), false));
    }

    /** Its day and its spell beside it. */
    @Override
    public List<TowerGaugeDraw.Row> visitObeliskTower(Tower tower, ObeliskTower obelisk) {
        TowerGaugeDraw.Gauge notches = obelisk.dayNotches() > 0 ? ObeliskPoses.notchesOf(obelisk, this.gameTime) : null;
        return row(notches, charges(tower.abilities(), false));
    }

    /** Its spell, the only thing it counts. */
    @Override
    public List<TowerGaugeDraw.Row> visitBeaconTower(Tower tower, BeaconTower beacon) {
        return row(charges(tower.abilities(), false));
    }

    /**
     * Its nest, its Release and its spell: all while any has something to tell. A nest too wide for one row runs on in a
     * second, the pips beside the shorter one.
     */
    @Override
    public List<TowerGaugeDraw.Row> visitAerieTower(Tower tower, AerieTower aerie) {
        List<MissileKind> nested = aerie.nestMissiles();
        List<LoadedMissile> held = new ArrayList<>(nested.size());
        for (MissileKind kind : nested) {
            held.add(ProjectileFrameBuilder.loadedMissileOf(kind.look()));
        }
        // A nest made smaller since the last tick, or while the game is paused, still holds what it held.
        int places = Math.max(aerie.nestPlaces(), held.size());
        boolean tells = aerie.seesAnEnemy() || held.size() < places || !allReady(tower.abilities())
                || aerie.freezesTowardRelease() > 0 || holdsPlayersCharge(tower.abilities());
        if (!tells) {
            return List.of();
        }
        List<TowerGaugeDraw.Nest> nest = nest(held, places,
                ProjectileFrameBuilder.loadedMissileOf(aerie.comingMissile().look()), aerie.loadShare());
        TowerGaugeDraw.Gauge spell = withRelease(release(aerie.freezesTowardRelease(), aerie.releaseNeeds(),
                aerie.releaseReady()), tower.abilities());
        if (nest.size() == 1) {
            return row(nest.getFirst(), spell);
        }
        return List.of(TowerGaugeDraw.Row.of(nest.getFirst()), row(nest.getLast(), spell).getFirst());
    }

    /**
     * The pip of a Release that {@code needs} freezes, {@code counted} of them in, filled as far; full while
     * {@code ready}, as the next freeze sets it off; null for an Aerie that owns no Release.
     */
    static TowerGaugeDraw.Pip release(int counted, int needs, boolean ready) {
        if (needs <= 0) {
            return null;
        }
        return new TowerGaugeDraw.Pip(SpellLook.RELEASE, ready ? 1f : Math.clamp(counted / (float) needs, 0f, 1f));
    }

    /** The pips of {@code abilities}, the Release's in front of them where there is one; null where there are none. */
    private static TowerGaugeDraw.Gauge withRelease(TowerGaugeDraw.Pip release, List<AbilityState> abilities) {
        TowerGaugeDraw.Gauge spells = charges(abilities, true);
        if (release == null) {
            return spells;
        }
        List<TowerGaugeDraw.Pip> pips = new ArrayList<>(abilities.size() + 1);
        pips.add(release);
        for (AbilityState state : abilities) {
            pips.add(new TowerGaugeDraw.Pip(SpellTermLooks.of(state.ability().term()),
                    state.bar().readyShare()));
        }
        return new TowerGaugeDraw.Charges(pips);
    }

    /**
     * A nest of {@code places} holding {@code held}, the next to leave first, the first empty place {@code share} of the
     * way to holding {@code coming}: one row, or two, the first the longer, where one would be wider than
     * {@link #NEST_ROW} places.
     */
    static List<TowerGaugeDraw.Nest> nest(List<LoadedMissile> held, int places, LoadedMissile coming, float share) {
        float loading = held.size() < places ? Math.clamp(share, 0f, 1f) : 0f;
        if (places <= NEST_ROW) {
            return List.of(new TowerGaugeDraw.Nest(held, places, coming, loading));
        }
        int first = (places + 1) / 2;
        int split = Math.min(first, held.size());
        return List.of(new TowerGaugeDraw.Nest(held.subList(0, split), first, coming, split < first ? loading : 0f),
                new TowerGaugeDraw.Nest(held.subList(split, held.size()), places - first, coming,
                        split < first ? 0f : loading));
    }

    /** Its tank and its spell beside it, named by its captive as on the spell bar: both while either has something to tell. */
    @Override
    public List<TowerGaugeDraw.Row> visitScorcherTower(Tower tower, ScorcherTower scorcher) {
        boolean tells = scorcher.seesAnEnemy() || !scorcher.tank().isFull() || !allReady(tower.abilities());
        return row(fill(scorcher.tank(), scorcher.streamLook().fuel(), tells), charges(tower.abilities(), tells, scorcher.spellCaster()));
    }

    /** Whether a charge the player casts is ready in {@code abilities}. */
    private static boolean holdsPlayersCharge(List<AbilityState> abilities) {
        for (int i = 0; i < abilities.size(); i++) {
            AbilityState state = abilities.get(i);
            if (state.ability().byPlayer() && state.bar().isReady()) {
                return true;
            }
        }
        return false;
    }

    private static boolean allReady(List<AbilityState> abilities) {
        for (int i = 0; i < abilities.size(); i++) {
            if (!abilities.get(i).bar().isReady()) {
                return false;
            }
        }
        return true;
    }
}
