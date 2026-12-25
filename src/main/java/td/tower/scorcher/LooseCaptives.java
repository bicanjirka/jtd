package td.tower.scorcher;

import td.board.BoardGeometry;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.tower.MomentMemory;
import td.tower.TowerSite;
import td.tower.TowerStats;
import td.tower.TurnClock;
import td.tower.spell.SpellAim;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.LowestHealthSelector;
import td.tower.targeting.PreferringSelector;
import td.tower.targeting.TargetSelector;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The captives Unchained broke loose, each in its own way. Each pours the tower's own fire, with what the nodes the
 * tower owned as it broke loose put on an enemy but none of its stream's bands, at no cost to the tank. They go on while
 * the tower is frozen, and what they pour shortens no cooldown; one whose captive the tower no longer holds is back in its
 * chains. What it keeps is fight state, which {@link #endFight()} replaces whole, but for the captives whose time was over
 * lately, which outlast a wave's end.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class LooseCaptives {

    /** How far round an enemy a crowd counts. */
    static final float CROWD_CELLS = 1.5f;

    private static final TargetSelector WEAKEST = PreferringSelector.priority(new LowestHealthSelector());

    private final TowerSite site;
    private final TurnClock clock;
    private final FlameTouch touch;
    private final EnemyRegistry enemies;
    private final LaidGround ground;
    private final Supplier<BoardGeometry> board;
    private List<Loose> loose = new ArrayList<>();
    private List<SpentCaptive> spent = new ArrayList<>();

    LooseCaptives(TowerSite site, TurnClock clock, FlameTouch touch, EnemyRegistry enemies, LaidGround ground,
                  Supplier<BoardGeometry> board) {
        this.site = site;
        this.clock = clock;
        this.touch = touch;
        this.enemies = enemies;
        this.ground = ground;
        this.board = board;
    }

    /** Whether a captive of its is loose now: while one is, no other breaks loose. */
    boolean anyLoose() {
        return !this.loose.isEmpty();
    }

    /**
     * The captive of {@code spec}'s fuel breaks loose toward {@code over}, pouring with {@code stats} once it is there: the Daemon
     * on {@code prey}, which it needs, the Dragon through the tower toward {@code over}, the Yeti's storm over it.
     * Whether it broke loose.
     */
    boolean breakLooseAt(ScorcherSpec spec, TowerStats stats, Vec2 over, Optional<EnemyMob> prey) {
        Optional<LooseCaptive> broken = spec.fuel().breakout()
                .filter(breakout -> breakout != Breakout.DAEMON || prey.filter(EnemyMob::canBeTargeted).isPresent())
                .map(breakout -> new LeavingCaptive(this.leaving(breakout, over, prey),
                        () -> this.captive(breakout, spec, stats, over, prey)));
        broken.ifPresent(captive -> this.loose.add(new Loose(spec.fuel(), captive)));
        return broken.isPresent();
    }

    /**
     * Where the tower's own aim breaks {@code breakout} loose: the Yeti on the biggest crowd on the board, the Daemon on
     * its weakest enemy, the Dragon the way that passes the most; empty while there is none.
     */
    Optional<SpellAim> ownAim(Breakout breakout) {
        return switch (breakout) {
            case DAEMON -> this.biggestCrowd()
                    .map(crowd -> SpellAim.on(WEAKEST.selectFrom(this.visibleRound(crowd.position())).orElseThrow()));
            case DRAGON -> this.fullestWay().map(SpellAim::at);
            case YETI -> this.biggestCrowd().map(crowd -> SpellAim.at(crowd.position()));
        };
    }

    /** Where, of the places visible enemies will stand as a Dragon comes past, one flown over has the most near its line. */
    private Optional<Vec2> fullestWay() {
        Vec2 nest = new Vec2(this.site.centerX(), this.site.centerY());
        float perTick = this.site.pixelsPerTick(DragonFlight.CELLS_PER_SECOND);
        List<Vec2> met = Arrays.stream(this.enemies.getEnemies()).filter(EnemyMob::canBeTargeted)
                .map(enemy -> enemy.positionAfter(Math.round((float) distance(nest, enemy.position()) / perTick))).toList();
        return met.stream().max(Comparator.comparingLong(over -> this.passedOver(nest, over, met)));
    }

    /** How many of {@code met} a flight through {@code nest} and {@code over} burns. */
    private long passedOver(Vec2 nest, Vec2 over, List<Vec2> met) {
        double along = distance(nest, over);
        double width = DragonFlight.WIDTH_CELLS * this.site.cellPixels();
        return met.stream().filter(at -> Math.abs((over.x() - nest.x()) * (at.y() - nest.y())
                - (over.y() - nest.y()) * (at.x() - nest.x())) <= width * along).count();
    }

    private static double distance(Vec2 from, Vec2 to) {
        return Math.hypot(to.x() - from.x(), to.y() - from.y());
    }

    /** How {@code breakout} shows on its way to where it is cast. */
    private LooseMark.Leaving leaving(Breakout breakout, Vec2 over, Optional<EnemyMob> prey) {
        return switch (breakout) {
            case DAEMON -> LooseMark.Leaving.to(breakout, prey.orElseThrow().position());
            case DRAGON -> DragonFlight.comingIn(this.site, this.board.get(), over);
            case YETI -> LooseMark.Leaving.to(breakout, over);
        };
    }

    /** What {@code breakout} does as it arrives; empty for a Daemon with nobody left to land on. */
    private Optional<LooseCaptive> captive(Breakout breakout, ScorcherSpec spec, TowerStats stats, Vec2 over,
                                           Optional<EnemyMob> prey) {
        return switch (breakout) {
            // It lands on another where its prey is gone by now, whose soul it did not eat.
            case DAEMON -> prey.filter(enemy -> !enemy.isDead())
                    .or(() -> SoulHunt.nearestTo(prey.orElseThrow().position(), this.enemies, this.site.cellPixels()))
                    .map(first -> new SoulHunt(this.touch, this.enemies, spec, stats, this.site.cellPixels(), first));
            case DRAGON -> Optional.of(new DragonFlight(this.site, this.touch, this.enemies, this.ground,
                    this.board.get(), spec, stats, over));
            case YETI -> Optional.of(new Whiteout(this.touch, this.enemies, spec, stats, this.site.cellPixels(), over));
        };
    }

    /** The board the Dragon crosses. */
    BoardGeometry board() {
        return this.board.get();
    }

    /**
     * The enemy the tower may aim at with the most others it may aim at round it, anywhere on the board: a hidden crowd
     * is never given away.
     */
    private Optional<EnemyMob> biggestCrowd() {
        BoardGeometry on = this.board.get();
        float everywhere = on.pixelWidth() + on.pixelHeight();
        Optional<EnemyMob> biggest = Optional.empty();
        int most = -1;
        for (EnemyMob enemy : InRangeTargetQuery.visible(0, 0, everywhere).matching(this.enemies)) {
            // Each count holds the enemy it is taken round, which changes no comparison.
            int others = this.visibleRound(enemy.position()).size();
            if (others > most) {
                most = others;
                biggest = Optional.of(enemy);
            }
        }
        return biggest;
    }

    /** The crowd round {@code at} the tower may aim at. */
    private List<EnemyMob> visibleRound(Vec2 at) {
        return InRangeTargetQuery.visible(at, CROWD_CELLS * this.site.cellPixels()).matching(this.enemies);
    }

    /**
     * Each loose captive's turn, frozen or not: it goes once its time is over, or at once when the tank holds
     * {@code serving} and so its captive is another.
     */
    void settle(ScorcherFuel serving, int gameTime) {
        if (!this.spent.isEmpty()) {
            this.spent.removeIf(captive -> MomentMemory.forgets(captive.endedAtTick(), gameTime));
        }
        if (this.loose.isEmpty()) {
            return;
        }
        this.loose.removeIf(cast -> {
            if (cast.fuel != serving) {
                return true;
            }
            boolean over = cast.captive.act();
            if (over) {
                this.spent.add(new SpentCaptive(cast.captive.mark(), gameTime, false));
            }
            return over;
        });
    }

    /** Every captive loose now, as the board draws it. */
    List<LooseMark> marks() {
        return this.loose.isEmpty() ? List.of() : this.loose.stream().map(cast -> cast.captive.mark()).toList();
    }

    /** The captives whose time was over lately. */
    List<SpentCaptive> spent() {
        return this.spent.isEmpty() ? List.of() : List.copyOf(this.spent);
    }

    /** A wave's end: the time of every captive is over. */
    void endFight() {
        int now = this.clock.now();
        this.loose.forEach(cast -> this.spent.add(new SpentCaptive(cast.captive.mark(), now, true)));
        this.loose = new ArrayList<>();
    }

    /** One captive loose, and the fuel it is drained for. */
    private record Loose(ScorcherFuel fuel, LooseCaptive captive) {
    }
}
