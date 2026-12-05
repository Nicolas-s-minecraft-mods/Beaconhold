package io.github.nicolasgoyon.safehaven.client.screen;

import io.github.nicolasgoyon.safehaven.menu.BeaconMenuFunctions;

/**
 * The layout of the beacon screen of the mod. This class uses no class of the game.
 *
 * <p>The panel is the vanilla beacon panel with one more dark section, "Function", at the right of "Secondary Power".
 * The screen draws the panel from three parts of the vanilla texture {@code textures/gui/container/beacon.png}:
 *
 * <ul>
 *   <li>the columns 0 to 221 of the texture: the vanilla panel up to the right edge of "Secondary Power";
 *   <li>the divider between "Primary Power" and "Secondary Power" (columns {@link #DIVIDER_U} and the next column),
 *       on the right edge of "Secondary Power": it is the divider between "Secondary Power" and "Function";
 *   <li>the column {@link #FILL_U} of the texture, stretched to {@link #SECTION_WIDTH} columns: the dark section
 *       "Function" and the grey area under it;
 *   <li>the columns 220 to 229 of the texture: the right edge of the dark area and of the panel.
 * </ul>
 *
 * <p>All the positions are in pixels, from the top left corner of the panel. The vanilla elements (power buttons,
 * payment slot, confirm and cancel buttons, inventory) keep their vanilla positions.
 */
public final class BeaconPanelLayout {
    /** The width of the vanilla beacon panel. */
    public static final int VANILLA_WIDTH = 230;

    /** The height of the panel. It is the height of the vanilla beacon panel. */
    public static final int HEIGHT = 219;

    /** The number of columns of the texture that the screen copies at the left of the panel. */
    public static final int LEFT_PART_WIDTH = 222;

    /** The width of the section "Function": the number of dark columns between the two edges. */
    public static final int SECTION_WIDTH = 84;

    /** The first column of the right edge in the texture. */
    public static final int RIGHT_PART_U = 220;

    /** The number of columns of the right edge. */
    public static final int RIGHT_PART_WIDTH = VANILLA_WIDTH - RIGHT_PART_U;

    /** The first column of the vanilla divider between "Primary Power" and "Secondary Power" in the texture. */
    public static final int DIVIDER_U = 115;

    /** The width of the divider. */
    public static final int DIVIDER_WIDTH = 2;

    /** The height of the divider: the top edge of the panel and the full height of the dark area. */
    public static final int DIVIDER_HEIGHT = 101;

    /** The column of the texture that the screen stretches for the section "Function". */
    public static final int FILL_U = 210;

    /** The width of the panel. */
    public static final int WIDTH = LEFT_PART_WIDTH + SECTION_WIDTH + RIGHT_PART_WIDTH;

    /** The smallest width of the GUI area that the game gives, in scaled pixels. */
    public static final int MIN_GUI_WIDTH = 320;

    /** The smallest height of the GUI area that the game gives, in scaled pixels. */
    public static final int MIN_GUI_HEIGHT = 240;

    /** The horizontal center of the section "Function". */
    public static final int SECTION_CENTER_X = LEFT_PART_WIDTH + SECTION_WIDTH / 2;

    /** The vertical position of the labels of the dark sections. */
    public static final int LABEL_Y = 10;

    /** The size of a function button. It is the size of a vanilla power button. */
    public static final int BUTTON_SIZE = 22;

    /** The horizontal distance between two function buttons. It is the distance between two power buttons. */
    public static final int BUTTON_STEP_X = 24;

    /** The vertical distance between two rows of function buttons. It is the distance between two power rows. */
    public static final int BUTTON_STEP_Y = 25;

    /** The number of columns of function buttons. */
    public static final int BUTTON_COLUMNS = 3;

    /** The number of rows of function buttons. */
    public static final int BUTTON_ROWS = 3;

    /** The number of function buttons on one page. */
    public static final int BUTTONS_PER_PAGE = BUTTON_COLUMNS * BUTTON_ROWS;

    /** The position of the first function button. The vanilla primary power buttons use the same rows. */
    public static final int BUTTON_X = SECTION_CENTER_X
            - (BUTTON_COLUMNS * BUTTON_SIZE + (BUTTON_COLUMNS - 1) * (BUTTON_STEP_X - BUTTON_SIZE)) / 2;

    public static final int BUTTON_Y = 22;

    /** The position of the two page buttons. They show only when the functions need more than one page. */
    public static final int PREVIOUS_X = WIDTH - 8 - 2 * BUTTON_SIZE - 2;

    public static final int NEXT_X = WIDTH - 8 - BUTTON_SIZE;

    /** The vertical position of the page buttons. The vanilla confirm and cancel buttons use the same row. */
    public static final int PAGE_Y = 107;

    /** The position of the stock slot. The menu uses the same position. */
    public static final int STOCK_X = BeaconMenuFunctions.STOCK_X;

    public static final int STOCK_Y = BeaconMenuFunctions.STOCK_Y;

    /** The size of a slot with its frame. */
    public static final int SLOT_FRAME = 18;

    /** The position of the slot frame in the texture: the frame of the vanilla payment slot. */
    public static final int SLOT_FRAME_U = 135;

    public static final int SLOT_FRAME_V = 109;

    /** The position of the two lines at the right of the stock slot: the stock and the cost. */
    public static final int STOCK_TEXT_X = STOCK_X + SLOT_FRAME + 2;

    public static final int STOCK_TEXT_Y = STOCK_Y + 1;

    /** The position of the lines under the stock slot: the state of the function and the loaded chunks. */
    public static final int INFO_X = STOCK_X;

    public static final int INFO_Y = STOCK_Y + SLOT_FRAME + 5;

    /** The height of one line of text, with the space under it. */
    public static final int LINE_HEIGHT = 11;

    /** The height of the characters of the font. */
    public static final int FONT_HEIGHT = 9;

    /** The number of lines under the stock slot. */
    public static final int INFO_LINES = 4;

    /** The right limit of all the texts: the inner edge of the panel. */
    public static final int TEXT_RIGHT = WIDTH - 4;

    /** The bottom limit of all the elements: the inner edge of the panel. */
    public static final int INNER_BOTTOM = HEIGHT - 4;

    private BeaconPanelLayout() {
    }

    /**
     * Gives the column of a function button.
     *
     * @param slot the index of the button on the page, from 0
     * @return the horizontal position of the button
     */
    public static int buttonX(int slot) {
        return BUTTON_X + (slot % BUTTON_COLUMNS) * BUTTON_STEP_X;
    }

    /**
     * Gives the row of a function button.
     *
     * @param slot the index of the button on the page, from 0
     * @return the vertical position of the button
     */
    public static int buttonY(int slot) {
        return BUTTON_Y + (slot / BUTTON_COLUMNS) * BUTTON_STEP_Y;
    }

    /**
     * Gives the vertical position of a line under the stock slot.
     *
     * @param line the index of the line, from 0
     * @return the vertical position of the line
     */
    public static int infoY(int line) {
        return INFO_Y + line * LINE_HEIGHT;
    }

    /**
     * Gives the GUI scale that the game uses. This is the rule of the game for a window and a scale option.
     *
     * @param windowWidth the width of the window, in pixels
     * @param windowHeight the height of the window, in pixels
     * @param option the GUI scale option: 0 for auto, else the scale
     * @return the scale
     */
    public static int guiScale(int windowWidth, int windowHeight, int option) {
        int scale = 1;
        while (scale != option
                && scale < windowWidth
                && scale < windowHeight
                && windowWidth / (scale + 1) >= MIN_GUI_WIDTH
                && windowHeight / (scale + 1) >= MIN_GUI_HEIGHT) {
            scale++;
        }
        return scale;
    }

    /**
     * Gives a size of the GUI area in scaled pixels. This is the rule of the game: the division rounds up.
     *
     * @param windowSize the width or the height of the window, in pixels
     * @param scale the GUI scale
     * @return the size in scaled pixels
     */
    public static int scaledSize(int windowSize, int scale) {
        return (windowSize + scale - 1) / scale;
    }

    /**
     * Tells if the panel fits in a window at a GUI scale option.
     *
     * @param windowWidth the width of the window, in pixels
     * @param windowHeight the height of the window, in pixels
     * @param option the GUI scale option: 0 for auto, else the scale
     * @return true if the full panel is in the GUI area
     */
    public static boolean fits(int windowWidth, int windowHeight, int option) {
        int scale = guiScale(windowWidth, windowHeight, option);
        return WIDTH <= scaledSize(windowWidth, scale) && HEIGHT <= scaledSize(windowHeight, scale);
    }
}
