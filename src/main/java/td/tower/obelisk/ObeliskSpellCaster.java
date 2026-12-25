package td.tower.obelisk;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.LaneBlock;
import td.path.Vec2;
import td.tower.SpellCooldowns;
import td.tower.TowerSite;
import td.tower.TowerTerm;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.tower.targeting.FurthestAlongPathSelector;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.targeting.MostNeighboursSelector;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** The Obelisk's Menhir as the player casts it: a stone dropped on a path. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class ObeliskSpellCaster implements SpellCaster {

    private final Menhir menhir;
    private final TowerSite site;
    private final EnemyRegistry enemies;

    ObeliskSpellCaster(Menhir menhir, TowerSite site, EnemyRegistry enemies) {
        this.menhir = menhir;
        this.site = site;
        this.enemies = enemies;
    }

    @Override
    public boolean ready() {
        return this.menhir.ready();
    }

    @Override
    public SpellOffer offer() {
        return SpellCooldowns.offer(TowerTerm.MENHIR, AimShape.PATH, this.menhir.ready(), this.menhir.cooldown());
    }

    /** Where the stone would stand, and where it would hold its crowd on every lane it blocks. */
    @Override
    public AimPreview preview(SpellAim aim) {
        Optional<Vec2> place = this.menhir.placeFor(aim.at());
        List<AimMark> marks = new ArrayList<>();
        place.ifPresent(at -> {
            marks.add(new AimMark.Stone(at, LaneBlock.RADIUS_CELLS * this.site.cellPixels()));
            marks.addAll(this.menhir.crowdAt(at));
        });
        return AimPreview.of(this.menhir.ready() && place.isPresent(), marks);
    }

    @Override
    public boolean cast(SpellAim aim) {
        return this.menhir.drop(aim.at());
    }

    /**
     * One cell ahead of where the first of the thickest visible crowd on the board will be as the stone lands, so all of it
     * waits behind.
     */
    @Override
    public Optional<SpellAim> ownAim() {
        List<EnemyMob> visible = Arrays.stream(this.enemies.getEnemies()).filter(EnemyMob::canBeTargeted).toList();
        float crowd = MenhirMechanic.SPREAD_CELLS * this.site.cellPixels();
        Optional<EnemyMob> first = new MostNeighboursSelector(crowd).selectFrom(visible).flatMap(thickest ->
                new FurthestAlongPathSelector().selectFrom(InRangeTargetQuery.visible(thickest.position(), crowd).matching(this.enemies)));
        return first.map(enemy -> {
            Vec2 at = enemy.positionAfter(MenhirMechanic.FALL_TICKS);
            Vec2 ahead = enemy.positionAfter(MenhirMechanic.FALL_TICKS + Math.round(TickRate.TICKS_PER_SECOND));
            double length = Math.hypot(ahead.x() - at.x(), ahead.y() - at.y());
            double scale = length > 0 ? this.site.cellPixels() / length : 0;
            return SpellAim.at(new Vec2(at.x() + (ahead.x() - at.x()) * scale, at.y() + (ahead.y() - at.y()) * scale));
        });
    }
}
