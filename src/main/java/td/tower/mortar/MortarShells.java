package td.tower.mortar;

import td.projectile.ProjectileStats;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.zone.Zone;
import td.zone.ZonePulse;

/**
 * How a Mortar's shell is made at the stats it was fired with: how fast and big it flies, how wide it bursts, and how
 * wide and long the ground it leaves lies, in pixels and ticks on its board.
 */
final class MortarShells {

    private final TowerSite site;

    MortarShells(TowerSite site) {
        this.site = site;
    }

    /** One shell's blast, in pixels: its full-damage core, its edge, and what the edge deals. */
    record BlastRadii(float core, float edge, float edgeShare) {
    }

    /** {@code shell} as a Mortar under {@code spec} fires it: a Normal carries the payload in front of it only with Coated Shells. */
    static HeldShell asFired(HeldShell shell, MortarSpec spec) {
        return spec.payload().normalsCarry() > 0f ? shell : shell.plain();
    }

    /** What share of a pulse of {@code ground} a Normal carrying its payload puts on what it reaches. */
    static ZonePulse carriedShare(ShellKind.Ground ground, MortarSpec spec) {
        return ground.pulse().shareOf(spec.payload().normalsCarry());
    }

    /** The shell as it flies: its speed, its kind's share of it, and its size are stats. */
    ProjectileStats flight(FiredShell shell) {
        TowerStats shot = shell.stats();
        float speed = shot.value(TowerStat.PROJECTILE_SPEED);
        return ProjectileStats.of(this.site.pixelsPerTick(speed) * shell.kind().speedFactor())
                .withSize(shot.value(TowerStat.PROJECTILE_SIZE))
                .withStreak(speed > MortarTower.SHELL_SPEED);
    }

    BlastRadii blastOf(FiredShell shell, MortarSpec spec) {
        TowerStats stats = shell.stats();
        ShellKind kind = shell.kind();
        float extra = kind.wideningCells(stats.value(TowerStat.HEAVY_BLAST), spec.payload().extraCells());
        float core = (stats.value(TowerStat.AREA_RADIUS) + kind.blast().extraCoreCells() + extra) * this.site.cellPixels();
        float edge = (stats.value(TowerStat.BLAST_EDGE) + kind.blast().extraEdgeCells() + extra) * this.site.cellPixels();
        return new BlastRadii(core, Math.max(core, edge), kind.blast().edgeShare());
    }

    /** How wide, in pixels, the ground a {@code kind} leaves is: a payload's widened by its Payload spec. */
    float groundRadius(ShellKind kind, ShellKind.Ground ground, BlastRadii blast, MortarSpec spec) {
        return ground.blastShare() > 0f ? ground.blastShare() * blast.edge()
                : (ground.radiusCells() + (kind.isPayload() ? spec.payload().extraCells() : 0f)) * this.site.cellPixels();
    }

    /** How long the ground a {@code kind} leaves lasts: a payload's lengthened by its Payload spec. */
    static int groundLifetime(ShellKind kind, ShellKind.Ground ground, MortarSpec spec) {
        return ground.lastsTheWave() ? Zone.UNTIL_WAVE_END
                : ground.lifetimeTicks() + (kind.isPayload() ? spec.payload().extraTicks() : 0);
    }
}
