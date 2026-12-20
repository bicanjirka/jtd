package td.ui.tower;

import td.tower.ShotCount;
import td.tower.Tower;
import td.tower.TowerTerm;
import td.tower.sniper.BarrelKind;
import td.tower.sniper.Bullet;
import td.tower.sniper.ShotTrace;
import td.tower.sniper.SniperTower;
import td.ui.paint.Easing;
import td.ui.render.BulletRound;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.stream.Stream;

/** What a Sniper's rifle shows of it: its pose and the anchors its bullets leave from. */
final class SniperPoses {

    private static final int SNIPER_CUES = 9;
    /** A shot that is the Fourth throws the rifle back this many times as far. */
    private static final double FOURTH_KICK = 2;
    /** The tier that brakes the muzzle. */
    private static final int HARD_MUZZLE = 2;
    /** For a Snap Shot the rifle has turned to the caster by the first of these ticks, and goes back between the others. */
    private static final float SNAP_TURN_TICKS = 1;
    private static final float SNAP_HELD_TICKS = 5;
    private static final float SNAP_BACK_TICKS = 10;

    private SniperPoses() {
    }

    /**
     * The pose a Sniper's rifle is in: where it draws its barrel is where its bullets leave from. Its beat is the
     * rounds its magazine has fired toward the Fourth Shot; its tally the enemies it has executed, up to the notches its
     * stock holds, or the bands its Grudge fills on the barrel; its stacks how far its ribbon has turned red.
     */
    static TowerPose poseOf(SniperTower tower, int gameTime) {
        OptionalInt executions = tower.tells().executions();
        OptionalInt frenzy = tower.tells().frenziedSince();
        OptionalDouble grudge = tower.tells().grudgeShare();
        Optional<ShotCount> fourth = tower.tells().fourthShot();
        List<TowerCue> held = new ArrayList<>(SNIPER_CUES);
        TowerPoses.hold(held, TowerCue.LONG_BARREL, tower.reachesPastItsBase());
        TowerPoses.hold(held, TowerCue.HEAVY_BARREL, tower.tells().barrel() == BarrelKind.HEAVY);
        TowerPoses.hold(held, TowerCue.RIBBON, tower.tells().barrel() == BarrelKind.RIBBONED);
        TowerPoses.hold(held, TowerCue.FRENZY, frenzy.isPresent());
        TowerPoses.hold(held, TowerCue.SINGLES_OUT, singlesOut(tower));
        TowerPoses.hold(held, TowerCue.GRUDGE_BANDS, grudge.isPresent());
        TowerPoses.hold(held, TowerCue.MAGAZINE, fourth.isPresent());
        TowerPoses.hold(held, TowerCue.EXECUTIONER, executions.isPresent());
        TowerPose pose = TowerPose.holding(held)
                .withBeat(fourth.map(ShotCount::begun).orElse(0))
                .withTally(executions.isPresent() ? Math.min(executions.getAsInt(), SniperWorks.MOST_NOTCHES)
                        : (int) Math.round(grudge.orElse(0) * SniperWorks.MOST_BANDS))
                .withStacks(frenzy.isPresent() ? Math.clamp(gameTime - frenzy.getAsInt(), 1, SniperWorks.RED_STEPS) : 0);
        return TowerPoses.afterShot(pose, tower.getCoolDownFraction());
    }

    /** Whether its sight lies on an enemy it singles out: a Long Shot's aim and a pursuit take the sight first. */
    static boolean singlesOut(SniperTower sniper) {
        return sniper.longShotAim().isEmpty() && sniper.pursued().isEmpty()
                && (sniper.tells().huntsItsTarget() || sniper.tells().targetIsExecutable());
    }

    /** How many ticks a rifle takes to turn to its enemy before {@code round} leaves it: only a Snap Shot is fired off its aim. */
    static float ticksTurning(BulletRound round) {
        return round == BulletRound.SNAP_SHOT ? SNAP_TURN_TICKS : 0f;
    }

    /**
     * Where {@code sniper}'s rifle points, {@code between} the last two ticks: as it fires it has finished its turn, so a shot
     * leaves along it; for a Snap Shot it whips round to the caster, stays a moment and goes back.
     */
    static double headingOf(Tower tower, SniperTower sniper, int gameTime, double between) {
        Optional<Bullet> last = lastFired(sniper);
        boolean fires = last.isPresent() && last.get().firedAt() == gameTime;
        double aim = sniper.getTurretAim().radiansAt(fires ? 1 : between);
        if (last.isEmpty() || !last.get().shot().rounds().contains(TowerTerm.SNAP_SHOT)) {
            return aim;
        }
        double since = gameTime + between - last.get().firedAt();
        double turned = Math.min(Easing.inOut(0, SNAP_TURN_TICKS, since), 1 - Easing.inOut(SNAP_HELD_TICKS, SNAP_BACK_TICKS, since));
        double away = Math.atan2(last.get().target().getY() - tower.getY(), last.get().target().getX() - tower.getX()) - aim;
        return aim + turned * Math.atan2(Math.sin(away), Math.cos(away));
    }

    /** Whether a rifle of {@code tier} throws some of its fire out to the sides. */
    static boolean braked(int tier) {
        return tier >= HARD_MUZZLE;
    }

    /** How many times as far as usual the rifle is thrown back by the shot it has just fired. */
    static double kickOf(TowerPose live) {
        return afterTheFourth(live) ? FOURTH_KICK : 1;
    }

    static boolean afterTheFourth(TowerPose live) {
        return live.has(TowerCue.MAGAZINE) && live.beat() == 0 && live.reload() < 1f;
    }

    /** The shot that left the rifle last, while it is on its way or has just landed. */
    private static Optional<Bullet> lastFired(SniperTower sniper) {
        return Stream.concat(sniper.bulletsInFlight().stream(),
                        sniper.recentShots().stream().filter(trace -> trace.hop().isEmpty()).map(ShotTrace::bullet))
                .max(Comparator.comparingInt(Bullet::firedAt));
    }

    /** The anchors of a Sniper's rifle, which move only with its tier and the length of its barrel. */
    static TowerAnchors anchorsOf(SniperTower tower, int tier) {
        return TowerAnchors.of(TowerLook.SNIPER, tier, TowerPoses.barrel(tower.reachesPastItsBase()));
    }
}
