package com.example.neurocanvas.port.gui;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

/** Places missing category panels around the existing, visible panel bounds. */
final class PanelLayout {
    static final int WIDTH = 152;
    static final int HEADER = 16;
    private static final int TOP = 22;
    private static final int GAP = 6;

    private PanelLayout() {}

    static Rectangle bounds(int x, int y, int panelHeight, int width, int height) {
        return new Rectangle(
                Math.max(0, Math.min(Math.max(0, width - WIDTH), x)),
                Math.max(TOP, Math.min(Math.max(TOP, height - panelHeight), y)),
                WIDTH, panelHeight);
    }

    static List<Rectangle> placeMissing(List<Integer> heights, int width, int height, List<Rectangle> occupied) {
        List<Rectangle> placed = new ArrayList<>();
        List<Rectangle> taken = new ArrayList<>(occupied);
        boolean overlaps = false;
        for (int panelHeight : heights) {
            Rectangle panel = place(panelHeight, width, height, taken);
            overlaps |= taken.stream().anyMatch(panel::intersects);
            placed.add(panel);
            taken.add(panel);
        }
        if (overlaps && occupied.isEmpty()) {
            List<Rectangle> compact = compactColumns(heights, width, height);
            if (compact != null) {
                return compact;
            }
        }
        return placed;
    }

    /** Pack a fresh layout into tight columns when the preferred grid leaves unusable gaps. */
    private static List<Rectangle> compactColumns(List<Integer> heights, int width, int height) {
        int columns = Math.min(heights.size(), width / WIDTH);
        int[] used = new int[columns];
        int[] columnFor = new int[heights.size()];
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < heights.size(); i++) {
            order.add(i);
        }
        order.sort(Comparator.comparingInt(heights::get).reversed());
        for (int i : order) {
            int column = 0;
            while (column < columns && used[column] + heights.get(i) > height - TOP) {
                column++;
            }
            if (column == columns) {
                return null;
            }
            columnFor[i] = column;
            used[column] += heights.get(i);
        }
        List<Rectangle> placed = new ArrayList<>();
        int[] y = new int[columns];
        for (int i = 0; i < heights.size(); i++) {
            int column = columnFor[i];
            placed.add(new Rectangle(column * WIDTH, TOP + y[column], WIDTH, heights.get(i)));
            y[column] += heights.get(i);
        }
        return placed;
    }

    static Rectangle place(int panelHeight, int width, int height, List<Rectangle> occupied) {
        List<Rectangle> candidates = new ArrayList<>();
        int rowHeight = Math.max(120, height / 2 - 8);
        int maxY = Math.max(TOP, height - panelHeight);
        // Prefer the existing default grid when a slot is free.
        for (int y = 10; ; y += rowHeight) {
            for (int x = 8; ; x += WIDTH + GAP) {
                candidates.add(bounds(x, y, panelHeight, width, height));
                if (x + 2 * WIDTH + GAP > width - 4) {
                    break;
                }
            }
            if (y >= maxY) {
                break;
            }
        }

        // Saved panels may have been dragged off the grid. Try their edges as well,
        // including exact fits when there is not enough room for a gap.
        TreeSet<Integer> xs = new TreeSet<>(List.of(0, width - WIDTH));
        TreeSet<Integer> ys = new TreeSet<>(List.of(TOP, maxY));
        for (Rectangle panel : occupied) {
            xs.add(panel.x - WIDTH - GAP);
            xs.add(panel.x - WIDTH);
            xs.add(panel.x + panel.width);
            xs.add(panel.x + panel.width + GAP);
            ys.add(panel.y - panelHeight - GAP);
            ys.add(panel.y - panelHeight);
            ys.add(panel.y + panel.height);
            ys.add(panel.y + panel.height + GAP);
        }
        for (int y : ys) {
            for (int x : xs) {
                candidates.add(bounds(x, y, panelHeight, width, height));
            }
        }

        Rectangle best = candidates.getFirst();
        long bestHeaderOverlap = Long.MAX_VALUE;
        long bestOverlap = Long.MAX_VALUE;
        for (Rectangle candidate : candidates) {
            long overlap = 0;
            long headerOverlap = 0;
            for (Rectangle panel : occupied) {
                overlap += overlapArea(candidate, panel);
                headerOverlap += overlapArea(header(candidate), panel) + overlapArea(candidate, header(panel));
            }
            if (overlap == 0) {
                return candidate;
            }
            // On cramped screens no disjoint placement may exist. Keep headers
            // accessible where possible, rather than repositioning saved panels.
            if (headerOverlap < bestHeaderOverlap || (headerOverlap == bestHeaderOverlap && overlap < bestOverlap)) {
                best = candidate;
                bestHeaderOverlap = headerOverlap;
                bestOverlap = overlap;
            }
        }
        return best;
    }

    private static Rectangle header(Rectangle panel) {
        return new Rectangle(panel.x, panel.y, panel.width, HEADER);
    }

    private static long overlapArea(Rectangle a, Rectangle b) {
        Rectangle intersection = a.intersection(b);
        return intersection.isEmpty() ? 0 : (long) intersection.width * intersection.height;
    }
}
