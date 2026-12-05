package io.github.nicolasgoyon.safehaven.client.screen;

import static io.github.nicolasgoyon.safehaven.client.screen.BeaconPanelLayout.BUTTON_SIZE;
import static io.github.nicolasgoyon.safehaven.client.screen.BeaconPanelLayout.HEIGHT;
import static io.github.nicolasgoyon.safehaven.client.screen.BeaconPanelLayout.WIDTH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BeaconPanelLayoutTest {
    /** A rectangle in pixels, from the top left corner of the panel. */
    private record Box(String name, int x, int y, int width, int height) {
        boolean overlaps(Box other) {
            return x < other.x + other.width
                    && other.x < x + width
                    && y < other.y + other.height
                    && other.y < y + height;
        }

        boolean isInside(int left, int top, int right, int bottom) {
            return x >= left && y >= top && x + width <= right && y + height <= bottom;
        }
    }

    /** The left edge of the dark section "Function": the columns after the vanilla dark area. */
    private static final int SECTION_LEFT = BeaconPanelLayout.LEFT_PART_WIDTH;

    /** The first and the last rows of the dark area in the vanilla texture, without the edges. */
    private static final int DARK_TOP = 7;

    private static final int DARK_BOTTOM = 98;

    /** The right edge of the inventory in the vanilla texture. */
    private static final int INVENTORY_RIGHT = 198;

    /** The elements of the vanilla beacon screen, from the vanilla screen and the vanilla menu. */
    private static List<Box> vanillaElements() {
        List<Box> boxes = new ArrayList<>();
        int[][] primary = {{53, 22}, {77, 22}, {53, 47}, {77, 47}, {65, 72}};
        for (int[] button : primary) {
            boxes.add(new Box("primary power", button[0], button[1], BUTTON_SIZE, BUTTON_SIZE));
        }
        boxes.add(new Box("secondary power", 144, 47, BUTTON_SIZE, BUTTON_SIZE));
        boxes.add(new Box("secondary power II", 168, 47, BUTTON_SIZE, BUTTON_SIZE));
        boxes.add(new Box("confirm", 164, 107, BUTTON_SIZE, BUTTON_SIZE));
        boxes.add(new Box("cancel", 190, 107, BUTTON_SIZE, BUTTON_SIZE));
        boxes.add(new Box("payment slot", 135, 109, 18, 18));
        boxes.add(new Box("payment items", 20, 109, 104, 16));
        boxes.add(new Box("inventory", 35, 136, INVENTORY_RIGHT - 35, 213 - 136));
        return boxes;
    }

    /** The elements of the mod, with all the function buttons and the page buttons. */
    private static List<Box> modElements() {
        List<Box> boxes = new ArrayList<>();
        for (int slot = 0; slot < BeaconPanelLayout.BUTTONS_PER_PAGE; slot++) {
            boxes.add(new Box(
                    "function button " + slot,
                    BeaconPanelLayout.buttonX(slot),
                    BeaconPanelLayout.buttonY(slot),
                    BUTTON_SIZE,
                    BUTTON_SIZE));
        }
        boxes.add(new Box("previous page", BeaconPanelLayout.PREVIOUS_X, BeaconPanelLayout.PAGE_Y, BUTTON_SIZE,
                BUTTON_SIZE));
        boxes.add(new Box("next page", BeaconPanelLayout.NEXT_X, BeaconPanelLayout.PAGE_Y, BUTTON_SIZE, BUTTON_SIZE));
        boxes.add(new Box(
                "stock slot",
                BeaconPanelLayout.STOCK_X - 1,
                BeaconPanelLayout.STOCK_Y - 1,
                BeaconPanelLayout.SLOT_FRAME,
                BeaconPanelLayout.SLOT_FRAME));
        boxes.add(new Box(
                "stock and cost texts",
                BeaconPanelLayout.STOCK_TEXT_X,
                BeaconPanelLayout.STOCK_TEXT_Y,
                BeaconPanelLayout.TEXT_RIGHT - BeaconPanelLayout.STOCK_TEXT_X,
                BeaconPanelLayout.LINE_HEIGHT + BeaconPanelLayout.FONT_HEIGHT));
        boxes.add(new Box(
                "state and chunk texts",
                BeaconPanelLayout.INFO_X,
                BeaconPanelLayout.infoY(0),
                BeaconPanelLayout.TEXT_RIGHT - BeaconPanelLayout.INFO_X,
                (BeaconPanelLayout.INFO_LINES - 1) * BeaconPanelLayout.LINE_HEIGHT + BeaconPanelLayout.FONT_HEIGHT));
        return boxes;
    }

    @Test
    void panelFitsInTheSmallestGuiArea() {
        assertEquals(316, WIDTH);
        assertEquals(219, HEIGHT);
        assertTrue(WIDTH <= BeaconPanelLayout.MIN_GUI_WIDTH, "The panel fits in 320 scaled pixels");
        assertTrue(HEIGHT <= BeaconPanelLayout.MIN_GUI_HEIGHT, "The panel fits in 240 scaled pixels");
    }

    @Test
    void gameGivesTheGuiScaleOfTheWindow() {
        assertEquals(1, BeaconPanelLayout.guiScale(854, 480, 1));
        assertEquals(2, BeaconPanelLayout.guiScale(854, 480, 2));
        assertEquals(2, BeaconPanelLayout.guiScale(854, 480, 3), "The game limits the scale to the window");
        assertEquals(2, BeaconPanelLayout.guiScale(854, 480, 4), "The game limits the scale to the window");
        assertEquals(2, BeaconPanelLayout.guiScale(854, 480, 0), "Auto scale");
        assertEquals(4, BeaconPanelLayout.guiScale(1920, 1080, 4));
        assertEquals(427, BeaconPanelLayout.scaledSize(854, 2));
        assertEquals(240, BeaconPanelLayout.scaledSize(480, 2));
        assertEquals(480, BeaconPanelLayout.scaledSize(1920, 4));
    }

    @Test
    void panelFitsAtAllGuiScales() {
        int[][] windows = {{854, 480}, {640, 480}, {1280, 720}, {1366, 768}, {1920, 1080}, {2560, 1440}, {3840, 2160}};
        for (int[] window : windows) {
            for (int option = 0; option <= 4; option++) {
                assertTrue(
                        BeaconPanelLayout.fits(window[0], window[1], option),
                        "The panel fits in " + window[0] + "x" + window[1] + " at the GUI scale option " + option);
            }
        }
    }

    @Test
    void fitsRefusesAPanelLargerThanTheGuiArea() {
        // A window of 300x200 pixels gives the GUI scale 1 and 300x200 scaled pixels: the panel does not fit.
        assertFalse(BeaconPanelLayout.fits(300, 200, 0));
    }

    @Test
    void allElementsAreInsideThePanel() {
        for (Box box : modElements()) {
            assertTrue(
                    box.isInside(4, 4, BeaconPanelLayout.TEXT_RIGHT, BeaconPanelLayout.INNER_BOTTOM),
                    box.name() + " is inside the panel");
        }
    }

    @Test
    void functionButtonsAreInTheDarkSection() {
        for (int slot = 0; slot < BeaconPanelLayout.BUTTONS_PER_PAGE; slot++) {
            Box button = modElements().get(slot);
            assertTrue(
                    button.isInside(
                            SECTION_LEFT, DARK_TOP, SECTION_LEFT + BeaconPanelLayout.SECTION_WIDTH, DARK_BOTTOM),
                    button.name() + " is in the section \"Function\"");
        }
    }

    @Test
    void functionButtonsUseTheRowsOfThePrimaryPowers() {
        assertEquals(22, BeaconPanelLayout.buttonY(0));
        assertEquals(47, BeaconPanelLayout.buttonY(BeaconPanelLayout.BUTTON_COLUMNS));
        assertEquals(72, BeaconPanelLayout.buttonY(2 * BeaconPanelLayout.BUTTON_COLUMNS));
        int left = BeaconPanelLayout.buttonX(0) - SECTION_LEFT;
        int right = SECTION_LEFT + BeaconPanelLayout.SECTION_WIDTH
                - (BeaconPanelLayout.buttonX(BeaconPanelLayout.BUTTON_COLUMNS - 1) + BUTTON_SIZE);
        assertTrue(Math.abs(left - right) <= 1, "The buttons are at the center of the section");
    }

    @Test
    void noElementOverlapsAnotherElement() {
        List<Box> mod = modElements();
        for (Box box : mod) {
            for (Box vanilla : vanillaElements()) {
                assertFalse(box.overlaps(vanilla), box.name() + " overlaps the vanilla " + vanilla.name());
            }
        }
        for (int i = 0; i < mod.size(); i++) {
            for (int j = i + 1; j < mod.size(); j++) {
                assertFalse(mod.get(i).overlaps(mod.get(j)), mod.get(i).name() + " overlaps " + mod.get(j).name());
            }
        }
    }

    @Test
    void texturePartsMakeThePanel() {
        assertEquals(
                WIDTH,
                BeaconPanelLayout.LEFT_PART_WIDTH + BeaconPanelLayout.SECTION_WIDTH + BeaconPanelLayout.RIGHT_PART_WIDTH);
        assertEquals(BeaconPanelLayout.VANILLA_WIDTH, BeaconPanelLayout.RIGHT_PART_U + BeaconPanelLayout.RIGHT_PART_WIDTH);
        assertTrue(
                BeaconPanelLayout.FILL_U >= INVENTORY_RIGHT && BeaconPanelLayout.FILL_U < BeaconPanelLayout.RIGHT_PART_U,
                "The stretched column is in the dark area and has no slot of the inventory");
        assertTrue(
                BeaconPanelLayout.STOCK_X - 1 >= INVENTORY_RIGHT,
                "The stock slot is at the right of the inventory");
    }
}
