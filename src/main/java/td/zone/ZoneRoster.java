package td.zone;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.stat.DisruptionPenalty;
import td.tower.targeting.InRangeTargetQuery;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The zones on the board. Every zone pulses on the same ticks, and a zone also pulses the tick it
 * is made. Two zones of one kind never stack: an enemy standing in both takes the pulse of the one
 * that was there first.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class ZoneRoster {

    /** Zones pulse together this often: twice a second. */
    static final int PULSE_TICKS = Math.round(TickRate.TICKS_PER_SECOND / 2f);

    private final EnemyRegistry enemies;
    private final List<Zone> zones = new CopyOnWriteArrayList<>();
    // Game loop: from a wave's clear until the next starts, every zone fades, a shell landing late included.
    private boolean clearing = false;
    // The tick the wave out started on, which every pulse counts from.
    private int waveStart = 0;

    public ZoneRoster(EnemyRegistry enemies) {
        this.enemies = enemies;
    }

    public void add(Zone zone) {
        if (this.clearing) {
            zone.clear();
        }
        this.zones.add(zone);
    }

    /** Zones in the order they were made. */
    public List<Zone> zones() {
        return Collections.unmodifiableList(this.zones);
    }

    public void clear() {
        this.zones.clear();
        this.clearing = false;
        this.waveStart = 0;
    }

    /** The wave is over: every zone fades out over a moment, and one made after fades too. */
    public void endWave() {
        this.clearing = true;
        this.zones.forEach(Zone::clear);
    }

    /** A wave starts on tick {@code gameTime} on bare ground: what the last left is gone, and pulses count from now. */
    public void startWave(int gameTime) {
        this.zones.clear();
        this.clearing = false;
        this.waveStart = gameTime;
    }

    /**
     * Every field over a tower that stands at one of {@code points} does only {@code share} of what it did, from now
     * on: a field over two of them is cut once.
     */
    public void easeOver(List<Vec2> points, float share) {
        for (Zone zone : this.zones) {
            if (zone.kind().facesTowers() && points.stream().anyMatch(at -> zone.covers(at.x(), at.y()))) {
                zone.ease(share);
            }
        }
    }

    /**
     * What the fields over {@code (x, y)} do to a tower there: nothing once the wave is over, while they fade. Two
     * fields of one kind never stack: the one that hinders most counts; a blinding and a jamming field add up.
     */
    public DisruptionPenalty disruptionAt(double x, double y) {
        if (this.clearing) {
            return DisruptionPenalty.none();
        }
        DisruptionPenalty blinding = DisruptionPenalty.none();
        DisruptionPenalty jamming = DisruptionPenalty.none();
        for (Zone zone : this.zones) {
            if (zone.kind().facesTowers() && zone.covers(x, y)) {
                if (zone.kind() == ZoneKind.BLINDING_FIELD) {
                    blinding = worse(blinding, zone.penalty());
                } else {
                    jamming = worse(jamming, zone.penalty());
                }
            }
        }
        if (jamming.isNone()) {
            return blinding;
        }
        return blinding.isNone() ? jamming : blinding.plus(jamming);
    }

    /** Of two fields of one kind, which share one shape, the one that hinders more. */
    private static DisruptionPenalty worse(DisruptionPenalty a, DisruptionPenalty b) {
        return weight(b) > weight(a) ? b : a;
    }

    private static float weight(DisruptionPenalty penalty) {
        return penalty.missChance() + penalty.attackSpeed() + penalty.rangeCells();
    }

    /**
     * Pulses every zone due to, ages them all, and drops the ones whose life is over. A zone whose owner has left the
     * board fades out from this tick.
     */
    public void doTick(int gameTime) {
        if (this.zones.isEmpty()) {
            return;
        }
        Map<EnemyMob, Set<ZoneKind>> touched = new IdentityHashMap<>();
        List<Zone> ended = new ArrayList<>();
        for (Zone zone : this.zones) {
            if (zone.isOrphaned()) {
                zone.clear();
            }
            if (zone.kind().isMine()) {
                if (zone.isArmed()) {
                    this.stepOn(zone);
                }
            } else if (!zone.kind().facesTowers() && (zone.ageTicks() == 0
                    || (gameTime - this.waveStart) % PULSE_TICKS == 0)) {
                this.pulse(zone, touched);
            }
            zone.age();
            if (zone.isExpired()) {
                ended.add(zone);
            }
        }
        this.zones.removeAll(ended);
    }

    /** A mine is looked at every tick, so nothing walks across it between two pulses. */
    private void stepOn(Zone zone) {
        List<EnemyMob> inside = InRangeTargetQuery.everyone(zone.x(), zone.y(), zone.radius()).matching(this.enemies);
        for (EnemyMob enemy : inside) {
            if (enemy.standsOn(zone.kind())) {
                zone.detonate(enemy);
                return;
            }
        }
    }

    private void pulse(Zone zone, Map<EnemyMob, Set<ZoneKind>> touched) {
        List<EnemyMob> inside = InRangeTargetQuery.everyone(zone.x(), zone.y(), zone.radius()).matching(this.enemies);
        for (EnemyMob enemy : inside) {
            if (enemy.standsOn(zone.kind()) && zone.covers(enemy.getX(), enemy.getY())
                    && touched.computeIfAbsent(enemy, _ -> EnumSet.noneOf(ZoneKind.class)).add(zone.kind())) {
                zone.touch(enemy);
            }
        }
    }
}
