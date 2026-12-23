package td.ui.hud;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Lays the visible children in a row, each at its preferred size, and shares the width left over in equal gaps: before
 * the first, between each two, and after the last. A child hidden takes its gap with it.
 */
final class EqualGapsLayout implements LayoutManager {

    private final int leastGap;

    EqualGapsLayout(int leastGap) {
        this.leastGap = leastGap;
    }

    @Override
    public void addLayoutComponent(String name, Component comp) {
    }

    @Override
    public void removeLayoutComponent(Component comp) {
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        return this.sizeOf(parent, Component::getPreferredSize);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return this.sizeOf(parent, Component::getMinimumSize);
    }

    @Override
    public void layoutContainer(Container parent) {
        Insets room = parent.getInsets();
        List<Component> shown = shown(parent);
        int gaps = shown.size() + 1;
        int free = parent.getWidth() - room.left - room.right
                - shown.stream().mapToInt(child -> child.getPreferredSize().width).sum();
        int taken = 0;
        for (int i = 0; i < shown.size(); i++) {
            Component child = shown.get(i);
            Dimension size = child.getPreferredSize();
            // Each gap from the whole, so the pixels a division drops never gather at the end.
            int x = room.left + taken + Math.max(this.leastGap * gaps, free) * (i + 1) / gaps;
            child.setBounds(x, room.top, size.width, size.height);
            taken += size.width;
        }
    }

    private Dimension sizeOf(Container parent, Function<Component, Dimension> size) {
        Insets room = parent.getInsets();
        List<Dimension> sizes = shown(parent).stream().map(size).toList();
        return new Dimension(room.left + room.right + this.leastGap * (sizes.size() + 1)
                + sizes.stream().mapToInt(child -> child.width).sum(),
                room.top + room.bottom + sizes.stream().mapToInt(child -> child.height).max().orElse(0));
    }

    private static List<Component> shown(Container parent) {
        return Arrays.stream(parent.getComponents()).filter(Component::isVisible).toList();
    }
}
