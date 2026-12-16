package td.balance;

import td.path.Point;
import td.tower.TowerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Towers a boss is fought with, each on its cell owning its nodes, built and bought in this order before the round.
 *
 * @param posts the towers, in the order built
 */
record BossDefence(List<BossDefence.Post> posts) {

    BossDefence {
        posts = List.copyOf(posts);
    }

    static BossDefence none() {
        return new BossDefence(List.of());
    }

    /**
     * One tower of it.
     *
     * @param loadout the nodes it owns, bought in order, and what it and they cost at list price
     */
    record Post(TowerFactory.Type type, Point cell, Loadout loadout) {

        String line() {
            return this.type + " " + this.cell.x() + " " + this.cell.y() + " " + String.join(" ", this.loadout.owned());
        }

        /**
         * The tower {@link #line} wrote, with that one of its type's {@code loadouts} that owns the nodes it names; refused
         * when none does, since a tree changed after the line was stored.
         */
        static Post parse(String line, Map<TowerFactory.Type, List<Loadout>> loadouts) {
            List<String> words = List.of(line.split(" "));
            TowerFactory.Type type = TowerFactory.Type.valueOf(words.get(0));
            List<String> owned = words.subList(3, words.size());
            Loadout loadout = loadouts.getOrDefault(type, List.of()).stream().filter(one -> one.owned().equals(owned)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No loadout is '" + line + "' any more: store it again"));
            return new Post(type, new Point(Integer.parseInt(words.get(1)), Integer.parseInt(words.get(2))), loadout);
        }
    }

    /**
     * A way to buy one tower whole, a tier at a time.
     *
     * @param owned the nodes, in the order bought
     * @param cost  the tower's first copy and its nodes, at list price
     */
    record Loadout(List<String> owned, int cost) {

        Loadout {
            owned = List.copyOf(owned);
        }
    }

    /** What a player does to build it: every tower, then every node. */
    int actionCount() {
        return this.posts.size() + this.posts.stream().mapToInt(post -> post.loadout().owned().size()).sum();
    }

    BossDefence plus(Post post) {
        List<Post> more = new ArrayList<>(this.posts);
        more.add(post);
        return new BossDefence(more);
    }

    BossDefence replacing(int index, Post post) {
        List<Post> changed = new ArrayList<>(this.posts);
        changed.set(index, post);
        return new BossDefence(changed);
    }

    BossDefence without(int index) {
        List<Post> fewer = new ArrayList<>(this.posts);
        fewer.remove(index);
        return new BossDefence(fewer);
    }

    boolean occupies(Point cell) {
        return this.posts.stream().anyMatch(post -> post.cell().equals(cell));
    }

    /** Its towers by kind, with how many of each: {@code 2 SNIPER, 1 MORTAR}. */
    String kinds() {
        return this.posts.stream().collect(Collectors.groupingBy(Post::type, LinkedHashMap::new,
                Collectors.counting())).entrySet().stream().map(entry -> entry.getValue() + " " + entry.getKey())
                .collect(Collectors.joining(", "));
    }
}
