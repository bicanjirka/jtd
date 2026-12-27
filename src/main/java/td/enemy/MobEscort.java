package td.enemy;

import td.path.Vec2;
import td.term.TermNumbers;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/** The guards one mob of an {@link EscortRule} called, and how much they and its shield keep off it now. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobEscort implements MobMechanic {

    private final EscortRule rule;
    private final RetinuePlaces places;

    /** Replaced whole, so the frame build reads it as it is. */
    private List<DefinedEnemyMob> guards = List.of();
    private Optional<Broken> broken = Optional.empty();

    /** The tick its shield broke, where it stood then, in board pixels, and the way it went, in radians. */
    public record Broken(int tick, Vec2 at, double heading) {
    }

    MobEscort(EscortRule rule, RetinuePlaces places) {
        this.rule = rule;
        this.places = places;
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        if (this.broken.isPresent()) {
            return;
        }
        if (mob.stats().phase() == 0) {
            if (this.guards.isEmpty() && this.hasRoom(mob, world)) {
                this.guards = List.copyOf(MobBirths.layOut(mob, this.rule.guards(), i -> this.places.cellsAhead(i, i), world, gameTime));
            }
            mob.stats().guarded(FightGuard.butTrue(this.rule.letsThrough(this.living())));
        } else {
            this.broken = Optional.of(new Broken(gameTime, new Vec2(mob.getX(), mob.getY()), mob.motion().facingRadians()));
            mob.stats().guarded(FightGuard.none());
        }
    }

    /** Whether the rearmost place is whole on the board, as far behind {@code mob} as the formation has it. */
    private boolean hasRoom(DefinedEnemyMob mob, GameWorld world) {
        double behind = -IntStream.range(0, this.rule.guards().shape().members()).mapToDouble(i -> this.places.cellsAhead(i, i))
                .min().orElse(0) * mob.cellSize();
        Vec2 rear = mob.motion().positionAfter(-behind - this.guardRadius(mob, world));
        return mob.motion().walkedInPiece() >= behind && world.getBoard().containsPoint(rear.x(), rear.y());
    }

    private double guardRadius(DefinedEnemyMob mob, GameWorld world) {
        RankedEnemy ladder = world.getEnemyCatalog().ranked(this.rule.guards().definitionId());
        Rank rank = ladder.effectiveRank(this.rule.guards().rank().orElse(mob.getRank()));
        return ladder.definitionFor(rank).archetype().radiusOn(world.getBoard().scale(), rank);
    }

    private int living() {
        return (int) this.guards.stream().filter(guard -> !guard.isDead()).count();
    }

    /** Those it called, in the order they came, dead ones too; empty before it did. */
    public List<DefinedEnemyMob> guards() {
        return this.guards;
    }

    /** How its shield broke, as the first phase of its fight ended; empty while it holds. */
    public Optional<Broken> broken() {
        return this.broken;
    }

    @Override
    public Optional<TraitEntry> traitEntry(DefinedEnemyMob mob) {
        if (this.broken.isPresent()) {
            return Optional.of(TraitEntry.of(TraitTerm.PAVISE, this.rule.said().plus("; it is broken")).asDormant());
        }
        return Optional.of(TraitEntry.of(TraitTerm.PAVISE, this.rule.said().plus("; now "
                + TermNumbers.percent(1f - this.rule.letsThrough(this.living())) + " less")));
    }
}
