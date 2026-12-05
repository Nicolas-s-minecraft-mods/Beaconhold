package io.github.nicolasgoyon.safehaven.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A button with the look of the vanilla beacon power buttons: the same size and the same sprites. The button shows an
 * item icon or a short text.
 */
public final class BeaconStyleButton extends AbstractButton {
    private static final ResourceLocation BUTTON = ResourceLocation.withDefaultNamespace("container/beacon/button");
    private static final ResourceLocation SELECTED =
            ResourceLocation.withDefaultNamespace("container/beacon/button_selected");
    private static final ResourceLocation HIGHLIGHTED =
            ResourceLocation.withDefaultNamespace("container/beacon/button_highlighted");
    private static final ResourceLocation DISABLED =
            ResourceLocation.withDefaultNamespace("container/beacon/button_disabled");

    /** The color of a text on the button. It is the color of the labels of the vanilla beacon screen. */
    private static final int TEXT_COLOR = 0xE0E0E0;

    private final ItemStack icon;
    private final Component text;
    private final Runnable action;
    private boolean selected;

    private BeaconStyleButton(int x, int y, Component message, ItemStack icon, Component text, Runnable action) {
        super(x, y, BeaconPanelLayout.BUTTON_SIZE, BeaconPanelLayout.BUTTON_SIZE, message);
        this.icon = icon;
        this.text = text;
        this.action = action;
        setTooltip(Tooltip.create(message));
    }

    /**
     * Makes a button with an item icon.
     *
     * @param x the horizontal position on the screen
     * @param y the vertical position on the screen
     * @param message the name of the button: the tooltip and the narration
     * @param icon the item icon
     * @param action the action of a click
     * @return the button
     */
    public static BeaconStyleButton withIcon(int x, int y, Component message, ItemStack icon, Runnable action) {
        return new BeaconStyleButton(x, y, message, icon, Component.empty(), action);
    }

    /**
     * Makes a button with a short text.
     *
     * @param x the horizontal position on the screen
     * @param y the vertical position on the screen
     * @param message the name of the button: the tooltip and the narration
     * @param text the text on the button, one or two characters
     * @param action the action of a click
     * @return the button
     */
    public static BeaconStyleButton withText(int x, int y, Component message, Component text, Runnable action) {
        return new BeaconStyleButton(x, y, message, ItemStack.EMPTY, text, action);
    }

    /**
     * Sets the tooltip of the button.
     *
     * @param tooltip the lines of the tooltip
     * @return this button
     */
    public BeaconStyleButton tooltip(Component tooltip) {
        setTooltip(Tooltip.create(tooltip));
        return this;
    }

    /**
     * Marks the button as selected. A selected button uses the sprite of a selected power.
     *
     * @param selected true for a selected button
     */
    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    /**
     * Tells if the button is selected.
     *
     * @return true for a selected button
     */
    public boolean isSelected() {
        return selected;
    }

    @Override
    public void onPress() {
        if (!selected) {
            action.run();
        }
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        ResourceLocation sprite;
        if (!active) {
            sprite = DISABLED;
        } else if (selected) {
            sprite = SELECTED;
        } else if (isHoveredOrFocused()) {
            sprite = HIGHLIGHTED;
        } else {
            sprite = BUTTON;
        }
        graphics.blitSprite(sprite, getX(), getY(), width, height);
        if (!icon.isEmpty()) {
            graphics.renderItem(icon, getX() + 3, getY() + 3);
        } else {
            var font = Minecraft.getInstance().font;
            graphics.drawCenteredString(font, text, getX() + width / 2, getY() + (height - 8) / 2, TEXT_COLOR);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
