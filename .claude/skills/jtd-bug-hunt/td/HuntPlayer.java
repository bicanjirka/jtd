package td;

import td.board.Landmark;
import td.dev.DevEffects;
import td.effect.EffectKind;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyMob;
import td.path.Point;
import td.path.Vec2;
import td.spell.SpellBar;
import td.spell.SpellGround;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerTerm;
import td.tower.spell.AimShape;
import td.tower.upgrade.UpgradeNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/** Thinks up what a rough player does next: everything the game lets one do, at any moment, sensible or not. */
final class HuntPlayer {

    private final Random random;
    private final HuntPlay play;
    private final EnemyCatalog catalog;
    private final List<Point> cells;
    private int readyFor;
    private int restarts;

    HuntPlayer(HuntPlay play, List<Point> cells) {
        this.play = play;
        this.random = new Random(play.setup.seed() * 31 + 7);
        this.catalog = HuntSetup.catalogOf(play.setup.definition());
        this.cells = cells;
    }

    List<String> next() {
        List<String> commands = new ArrayList<>();
        GameEngine engine = this.play.engine;
        if (engine.outcome().isOver()) {
            if (this.random.nextInt(6) == 0) {
                this.any(commands);
            }
            return commands;
        }
        if (engine.isWaveReady()) {
            this.readyFor++;
            if (this.readyFor == 1) {
                int buys = this.random.nextInt(engine.getCurrentWaveIndex() == 0 ? 25 : 12);
                for (int i = 0; i < buys; i++) {
                    this.shop(commands);
                }
            } else if (this.random.nextInt(4) == 0) {
                this.any(commands);
            }
            if (this.readyFor > 3 && this.random.nextInt(12) == 0) {
                commands.add("next");
            }
            return commands;
        }
        this.readyFor = 0;
        if (this.random.nextDouble() < this.play.setup.rate()) {
            this.any(commands);
        }
        this.castReady(commands);
        if (this.random.nextInt(3) == 0) {
            // As the EDT does, whose clicks fall anywhere in a tick.
            commands.replaceAll(command -> SHOP.contains(command.split(" ")[0]) ? "in " + this.random.nextInt(6) + " " + command : command);
        }
        return commands;
    }

    private static final Set<String> SHOP = Set.of("buy", "path", "down", "switch", "sell", "build", "select");

    private void castReady(List<String> commands) {
        for (SpellBar.Slot slot : this.play.engine.getGameWorld().spells().bar().slots()) {
            if (slot.state() == SpellBar.State.READY && this.random.nextInt(10) == 0) {
                commands.add(this.cast("cast", slot));
            }
        }
    }

    private String cast(String verb, SpellBar.Slot slot) {
        AimShape shape = slot.offering().map(SpellBar.Offering::shape).orElse(AimShape.CIRCLE);
        String head = verb + " " + slot.source().word() + " " + (this.random.nextInt(4) == 0 ? this.random.nextInt(4) : 0) + " ";
        if (this.random.nextInt(25) == 0) {
            return head + "none";
        }
        if (shape == AimShape.GLOBAL) {
            return head + "none";
        }
        if (this.random.nextInt(12) == 0) {
            return head + "sel";
        }
        if (shape == AimShape.LINE_FREE || this.random.nextInt(25) == 0) {
            return head + "from " + this.spot() + " " + this.spot();
        }
        if (shape == AimShape.BUILDING && this.random.nextInt(8) > 0) {
            return head + "at " + this.building();
        }
        return head + "at " + this.spot();
    }

    /** On one of the level's buildings, since a cast anywhere else is refused; anywhere where it has none. */
    private String building() {
        SpellGround ground = this.play.engine.getGameWorld().level();
        List<Landmark> buildings = ground.landmarks().stream().filter(landmark -> landmark.kind().isBuilding()).toList();
        if (buildings.isEmpty()) {
            return this.spot();
        }
        Vec2 middle = ground.middleOf(buildings.get(this.random.nextInt(buildings.size())));
        return String.format(Locale.ROOT, "%.1f %.1f", middle.x(), middle.y());
    }

    /** A place on the board worth aiming at: near an enemy mostly, on a tower at times, anywhere else. */
    private String spot() {
        EnemyMob[] enemies = Arrays.stream(this.play.engine.getGameWorld().enemies().getEnemies())
                .filter(EnemyMob::validTarget).toArray(EnemyMob[]::new);
        double wobble = this.random.nextInt(3) == 0 ? 60 : 3;
        List<Tower> towers = this.play.engine.getTowers();
        int roll = this.random.nextInt(10);
        double x;
        double y;
        if (roll < 7 && enemies.length > 0) {
            EnemyMob enemy = enemies[this.random.nextInt(enemies.length)];
            x = enemy.getX() + (this.random.nextDouble() - 0.5) * wobble;
            y = enemy.getY() + (this.random.nextDouble() - 0.5) * wobble;
        } else if (roll < 8 && !towers.isEmpty()) {
            Tower tower = towers.get(this.random.nextInt(towers.size()));
            x = tower.getX();
            y = tower.getY();
        } else {
            x = (this.random.nextDouble() * 1.1 - 0.05) * this.play.engine.getGameWorld().getBoard().pixelWidth();
            y = (this.random.nextDouble() * 1.1 - 0.05) * this.play.engine.getGameWorld().getBoard().pixelHeight();
        }
        return String.format(Locale.ROOT, "%.1f %.1f", x, y);
    }

    private Point cellOf(Tower tower) {
        int scale = this.play.engine.getGameWorld().getBoard().scale();
        return new Point(tower.getX() / scale, tower.getY() / scale);
    }

    private Optional<Tower> tower() {
        List<Tower> towers = this.play.engine.getTowers();
        return towers.isEmpty() ? Optional.empty() : Optional.of(towers.get(this.random.nextInt(towers.size())));
    }

    private String on(Tower tower) {
        Point cell = this.cellOf(tower);
        return cell.x() + " " + cell.y();
    }

    private void shop(List<String> commands) {
        int roll = this.random.nextInt(100);
        if (roll < 30 || this.play.engine.getTowers().isEmpty()) {
            this.build(commands);
        } else if (roll < 60) {
            this.tower().ifPresent(tower -> {
                List<UpgradeNode> all = tower.upgradeTree().nodes();
                if (!all.isEmpty()) {
                    commands.add("path " + this.on(tower) + " " + all.get(this.random.nextInt(all.size())).id());
                }
            });
        } else if (roll < 85) {
            this.tower().ifPresent(tower -> {
                List<UpgradeNode> open = tower.offeredUpgrades();
                if (!open.isEmpty()) {
                    commands.add("buy " + this.on(tower) + " " + open.get(this.random.nextInt(open.size())).id());
                }
            });
        } else if (roll < 91) {
            this.tower().ifPresent(tower -> {
                List<UpgradeNode> owned = tower.upgrades().owned();
                if (!owned.isEmpty()) {
                    commands.add("down " + this.on(tower) + " " + owned.get(this.random.nextInt(owned.size())).id());
                }
            });
        } else if (roll < 96) {
            this.tower().ifPresent(tower -> tower.upgradeTree().clusters().stream()
                    .skip(tower.upgradeTree().clusters().isEmpty() ? 0 : this.random.nextInt(tower.upgradeTree().clusters().size()))
                    .findFirst().ifPresent(cluster -> commands.add("switch " + this.on(tower) + " "
                            + cluster.memberIds().get(this.random.nextInt(cluster.memberIds().size())))));
        } else {
            this.tower().ifPresent(tower -> commands.add("sell " + this.on(tower)));
        }
    }

    private void build(List<String> commands) {
        TowerFactory.Type[] types = TowerFactory.Type.values();
        Point cell = this.cells.get(this.random.nextInt(this.cells.size()));
        commands.add("build " + types[this.random.nextInt(types.length)] + " " + cell.x() + " " + cell.y());
    }

    private void any(List<String> commands) {
        int roll = this.random.nextInt(100);
        int width = this.play.engine.getGameWorld().getBoard().pixelWidth();
        int height = this.play.engine.getGameWorld().getBoard().pixelHeight();
        if (roll < 40) {
            this.shop(commands);
        } else if (roll < 50) {
            this.tower().ifPresent(tower -> commands.add("select " + this.on(tower)));
        } else if (roll < 53) {
            commands.add("unselect");
        } else if (roll < 60) {
            commands.add("pick " + (int) (this.random.nextDouble() * width) + " " + (int) (this.random.nextDouble() * height));
        } else if (roll < 66) {
            Arrays.stream(this.play.engine.getGameWorld().enemies().getEnemies()).filter(EnemyMob::validTarget)
                    .skip(this.random.nextInt(3)).findFirst()
                    .ifPresent(enemy -> commands.add("pick " + (int) enemy.getX() + " " + (int) enemy.getY()));
        } else if (roll < 68) {
            commands.add("place " + TowerFactory.Type.values()[this.random.nextInt(TowerFactory.Type.values().length)]);
            commands.add("hover " + this.random.nextInt(width + 40) + " " + this.random.nextInt(height + 40));
            commands.add("hold 1");
            commands.add("cancel");
        } else if (roll < 69) {
            commands.add("cancel");
        } else if (roll < 71) {
            commands.add("click " + this.random.nextInt(width + 40) + " " + this.random.nextInt(height + 40));
        } else if (roll < 78) {
            List<SpellBar.Slot> slots = this.play.engine.getGameWorld().spells().bar().slots().stream()
                    .filter(slot -> slot.state() != SpellBar.State.EMPTY).toList();
            if (slots.isEmpty() || this.random.nextInt(5) == 0) {
                commands.add("aim");
            } else {
                commands.add(this.cast("aim", slots.get(this.random.nextInt(slots.size()))));
            }
        } else if (roll < 82) {
            commands.add("hold " + (1 + this.random.nextInt(8)));
        } else if (roll < 84) {
            commands.add("skipturn");
        } else if (roll < 87) {
            commands.add("select 0 0");
        } else if (roll < 89) {
            commands.add("save");
        } else if (roll < 91 && this.restarts < 5) {
            this.restarts++;
            commands.add(this.random.nextInt(3) == 0 ? "load" : "restart");
        } else if (roll == 91 && this.random.nextInt(6) == 0 && this.restarts < 5) {
            this.restarts++;
            commands.add("reload");
        } else if (this.play.setup.dev()) {
            this.cheat(commands);
        } else {
            this.shop(commands);
        }
    }

    private void cheat(List<String> commands) {
        int lanes = this.play.engine.getGameWorld().level().pathCount();
        int roll = this.random.nextInt(24);
        // A money cheat ends the sums and a spawn the comparison with a loaded wave: a third of the games does without
        // the first, a third without either.
        int manner = Math.floorMod(this.play.setup.seed(), 3);
        if (manner > 0 && (roll >= 10 && roll <= 18 && roll != 17 || roll == 19 || roll == 20) || manner == 2 && (roll < 6 || roll > 20 && roll < 23)) {
            roll = 6 + roll % 4;
        }
        switch (roll) {
            case 0, 1, 2, 3, 4, 5 -> commands.add("spawn " + this.random.nextInt(lanes) + " "
                    + HuntSetup.script(this.random, this.catalog, 1 + this.random.nextInt(4)));
            case 6 -> commands.add("killall");
            case 7 -> commands.add(this.random.nextInt(3) == 0 ? "clearall" : "remove");
            case 8 -> commands.add(this.random.nextInt(3) == 0 ? "skip" : "cure");
            case 9 -> commands.add(this.random.nextInt(3) == 0
                    ? "jump " + (1 + this.random.nextInt(this.play.engine.getWaveCount())) : "heal");
            case 10, 11, 12 -> this.tower().ifPresent(tower -> commands.add("ready " + this.on(tower)));
            case 13 -> this.tower().ifPresent(tower -> commands.add("xp " + this.on(tower) + " " + this.random.nextInt(400)));
            case 14 -> commands.add("free " + this.random.nextInt(2));
            case 15 -> commands.add("gates " + this.random.nextInt(2));
            case 16 -> commands.add("inf " + this.random.nextInt(2));
            case 17 -> commands.add("auto " + this.random.nextInt(2));
            case 18 -> commands.add("health " + (10 + this.random.nextInt(300)));
            case 19, 20 -> {
                List<TowerTerm> terms = DevEffects.towerTerms();
                TowerTerm term = terms.get(this.random.nextInt(terms.size()));
                if (DevEffects.whyUngrantable(term).isEmpty()) {
                    this.tower().ifPresent(tower -> commands.add("select " + this.on(tower)));
                    commands.add("grant " + term.name());
                }
            }
            case 21, 22 -> {
                List<EffectKind> kinds = DevEffects.enemyKinds();
                EffectKind kind = kinds.get(this.random.nextInt(kinds.size()));
                if (DevEffects.whyUnusable(kind).isEmpty()) {
                    commands.add("effect " + kind.name());
                }
            }
            default -> commands.add(this.random.nextBoolean() ? "observe" : "kill");
        }
    }
}
