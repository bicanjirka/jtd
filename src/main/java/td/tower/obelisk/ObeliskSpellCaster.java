package td.tower.obelisk;

import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.path.Vec2;
import td.tower.TowerSite;
import td.tower.TowerTerm;
import td.tower.ability.AbilityCharge;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.tower.targeting.FurthestAlongPathSelector;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The Obelisk's Menhir as the player casts it: a stone dropped on a path cell. */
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
        int since = this.menhir.charge().map(AbilityCharge::readySince).orElse(0);
        return new SpellOffer(TowerTerm.MENHIR, AimShape.PATH_CELL, this.menhir.ready(), since);
    }

    /** The cell pressed, and where the stone that stood there would hold its crowd on every lane it blocks. */
    @Override
    public AimPreview preview(SpellAim aim) {
        float cell = this.site.cellPixels();
        AimMark pressed = new AimMark.Cell((int) Math.floor(aim.at().x() / cell), (int) Math.floor(aim.at().y() / cell));
        Optional<Vec2> place = this.menhir.placeFor(aim.at());
        List<AimMark> marks = new ArrayList<>();
        marks.add(pressed);
        place.ifPresent(at -> marks.addAll(this.menhir.crowdAt(at)));
        return AimPreview.of(this.menhir.ready() && place.isPresent(), marks);
    }

    @Override
    public boolean cast(SpellAim aim) {
        return this.menhir.drop(aim.at());
    }

    /** One cell ahead of where the visible enemy in its field furthest along will be as the stone lands, so the crowd behind it waits in the field. */
    @Override
    public Optional<SpellAim> ownAim() {
        List<EnemyMob> inside = this.menhir.field().reach().matching(this.enemies).stream()
                .filter(EnemyMob::canBeTargeted).toList();
        return new FurthestAlongPathSelector().selectFrom(inside).map(enemy -> {
            Vec2 at = enemy.positionAfter(MenhirMechanic.FALL_TICKS);
            Vec2 ahead = enemy.positionAfter(MenhirMechanic.FALL_TICKS + Math.round(TickRate.TICKS_PER_SECOND));
            double length = Math.hypot(ahead.x() - at.x(), ahead.y() - at.y());
            double scale = length > 0 ? this.site.cellPixels() / length : 0;
            return SpellAim.at(new Vec2(at.x() + (ahead.x() - at.x()) * scale, at.y() + (ahead.y() - at.y()) * scale));
        });
    }
}
