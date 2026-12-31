package com.example.neurocanvas.port.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Rectangle;
import java.util.List;
import org.junit.jupiter.api.Test;

class PanelLayoutTest {
    private static final int WORLD_HEIGHT = 21 + 5 * 13;

    @Test
    void worldUsesFreeSlotRatherThanReplacingSavedFirstPanel() {
        List<Rectangle> saved = List.of(
                PanelLayout.bounds(8, 10, 86, 1280, 480),
                PanelLayout.bounds(166, 10, 60, 1280, 480),
                PanelLayout.bounds(324, 10, 216, 1280, 480),
                PanelLayout.bounds(482, 10, 177, 1280, 480),
                PanelLayout.bounds(640, 10, 86, 1280, 480),
                PanelLayout.bounds(798, 10, 60, 1280, 480));
        List<Rectangle> before = saved.stream().map(Rectangle::new).toList();

        Rectangle world = PanelLayout.place(WORLD_HEIGHT, 1280, 480, saved);

        assertEquals(new Rectangle(956, 22, PanelLayout.WIDTH, WORLD_HEIGHT), world);
        assertEquals(before, saved);
        assertTrue(saved.stream().noneMatch(world::intersects));
    }

    @Test
    void worldFitsUnderExistingPanelsOnWrappedLayout() {
        int width = 640;
        int height = 340;
        List<Rectangle> saved = List.of(
                PanelLayout.bounds(8, 10, 86, width, height),
                PanelLayout.bounds(166, 10, 60, width, height),
                PanelLayout.bounds(324, 10, 216, width, height),
                PanelLayout.bounds(482, 10, 177, width, height),
                PanelLayout.bounds(8, 172, 86, width, height),
                PanelLayout.bounds(166, 172, 60, width, height));

        Rectangle world = PanelLayout.place(WORLD_HEIGHT, width, height, saved);

        assertTrue(new Rectangle(0, 22, width, height - 22).contains(world));
        assertTrue(saved.stream().noneMatch(world::intersects));
    }

    @Test
    void freshLayoutAllocatesEveryPanelWithoutOverlapWhenSpaceExists() {
        int width = 1280;
        int height = 480;
        assertFreshLayoutFits(width, height);
    }

    @Test
    void freshLayoutFitsThreeTightColumns() {
        assertFreshLayoutFits(456, 340);
    }

    @Test
    void freshLayoutFitsFourShortColumns() {
        assertFreshLayoutFits(640, 240);
    }

    private static void assertFreshLayoutFits(int width, int height) {
        List<Integer> heights = List.of(99, 60, WORLD_HEIGHT, 216, 177, 86, 60);
        List<Rectangle> allocated = PanelLayout.placeMissing(heights, width, height, List.of());
        assertEquals(heights.size(), allocated.size());
        for (int i = 0; i < allocated.size(); i++) {
            Rectangle panel = allocated.get(i);
            assertEquals(heights.get(i).intValue(), panel.height);
            assertTrue(new Rectangle(0, 22, width, height - 22).contains(panel));
            assertFalse(allocated.subList(0, i).stream().anyMatch(panel::intersects));
        }
    }

    @Test
    void fallbackAvoidsCoveringHeadersWhenFullPanelsCannotFit() {
        Rectangle saved = PanelLayout.bounds(8, 10, 130, 170, 160);
        Rectangle world = PanelLayout.place(WORLD_HEIGHT, 170, 160, List.of(saved));

        assertFalse(world.intersects(new Rectangle(saved.x, saved.y, saved.width, PanelLayout.HEADER)));
        assertTrue(world.y >= 22);
    }
}
