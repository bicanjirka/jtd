package td.tower.aerie;

import td.damage.AttackProfile;
import td.effect.IceKind;
import td.projectile.MissileLook;
import td.projectile.ProjectileStats;
import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.tower.TowerTerm;
import td.tower.proc.HitAdjustment;

/**
 * A kind of missile the Aerie's nest holds, fixed as the missile is drawn: what its hit deals and what its freeze is
 * made of. Everything a kind does differently is here, so the tower never compares kinds.
 */
public enum MissileKind {
    /** The plain missile: its freeze is ice. */
    FROST(TowerTerm.FROST_MISSILE, false, IceKind.FROST, MissileLook.STANDARD, false, false),
    /** More damage, and a freeze in ruby that holds the freeze-immune. */
    RUBY(TowerTerm.RUBY, true, IceKind.RUBY, MissileLook.RUBY, false, false),
    /** More damage, as Shadow, past every Shield; and no regeneration for as long as its freeze. */
    SHADE(TowerTerm.SHADE, true, IceKind.SHADE, MissileLook.SHADE, true, true),
    /** A second missile's damage, and no power of its own: its freeze is ice. */
    MOONSTONE(TowerTerm.MOONSTONE, true, IceKind.FROST, MissileLook.MOONSTONE, false, false);

    private final TowerTerm term;
    private final boolean second;
    private final IceKind ice;
    private final MissileLook look;
    private final boolean shadow;
    private final boolean withers;

    MissileKind(TowerTerm term, boolean second, IceKind ice, MissileLook look, boolean shadow, boolean withers) {
        this.term = term;
        this.second = second;
        this.ice = ice;
        this.look = look;
        this.shadow = shadow;
        this.withers = withers;
    }

    public TowerTerm term() {
        return this.term;
    }

    /** What its hit deals at the tower's {@code stats}, before the hit's adjustment: a second kind adds its own stat. */
    public float damageWith(TowerStats stats) {
        return stats.damage() + (this.second ? stats.value(TowerStat.SECOND_MISSILE_DAMAGE) : 0f);
    }

    public IceKind ice() {
        return this.ice;
    }

    public MissileLook look() {
        return this.look;
    }

    /** Whether it deals Shadow damage, which goes past Shield and insulation. */
    public boolean shadow() {
        return this.shadow;
    }

    /** Whether its hit stops its enemy's regeneration for as long as the freeze it brings. */
    public boolean withers() {
        return this.withers;
    }

    /** What its hit is sent as at {@code stats} under {@code adjustment}: Shadow for a kind that deals Shadow. */
    AttackProfile profileOf(TowerStats stats, HitAdjustment adjustment) {
        AttackProfile profile = adjustment.applyTo(stats.attack());
        return this.shadow ? profile.asShadow() : profile;
    }

    /** How it flies at {@code stats} from {@code site}. */
    ProjectileStats flight(TowerStats stats, TowerSite site) {
        return ProjectileStats.of(site.pixelsPerTick(stats.value(TowerStat.PROJECTILE_SPEED))).withLook(this.look);
    }
}
