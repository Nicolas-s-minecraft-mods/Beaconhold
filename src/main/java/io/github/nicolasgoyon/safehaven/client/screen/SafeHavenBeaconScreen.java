package io.github.nicolasgoyon.safehaven.client.screen;

import static io.github.nicolasgoyon.safehaven.client.screen.BeaconPanelLayout.HEIGHT;
import static io.github.nicolasgoyon.safehaven.client.screen.BeaconPanelLayout.INFO_X;
import static io.github.nicolasgoyon.safehaven.client.screen.BeaconPanelLayout.STOCK_TEXT_X;
import static io.github.nicolasgoyon.safehaven.client.screen.BeaconPanelLayout.STOCK_TEXT_Y;
import static io.github.nicolasgoyon.safehaven.client.screen.BeaconPanelLayout.TEXT_RIGHT;

import io.github.nicolasgoyon.safehaven.api.BeaconFunction;
import io.github.nicolasgoyon.safehaven.cost.CostRules;
import io.github.nicolasgoyon.safehaven.cost.FuelRules;
import io.github.nicolasgoyon.safehaven.cost.ModTags;
import io.github.nicolasgoyon.safehaven.menu.BeaconMenuFunctions;
import io.github.nicolasgoyon.safehaven.menu.FunctionButtons;
import io.github.nicolasgoyon.safehaven.menu.FunctionList;
import io.github.nicolasgoyon.safehaven.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * The beacon screen of the mod: the vanilla beacon screen with the section "Function", the stock slot and the state of
 * the beacon. All the parts are inside the bounds of the screen (see {@link BeaconPanelLayout}), so item list mods such
 * as JEI put their lists next to the screen and not on it.
 *
 * <p>The vanilla parts (power buttons, payment slot, confirm and cancel buttons, inventory) keep their vanilla
 * positions and their vanilla rules. A click on a function button sends the id of the button to the server at once.
 * The function needs no payment and no confirmation.
 */
public final class SafeHavenBeaconScreen extends BeaconScreen {
    private static final String PREFIX = "screen.safehaven.beacon.";
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/gui/container/beacon.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int LABEL_COLOR = 0xE0E0E0;
    private static final int TEXT_COLOR = 0x404040;
    private static final int ACTIVE_COLOR = 0x2E7D32;
    private static final int INACTIVE_COLOR = 0xA02020;
    private static final Component ELLIPSIS = Component.literal("...");

    private final BeaconMenuFunctions functions;
    private final List<BeaconStyleButton> functionButtons = new ArrayList<>();
    private final List<Integer> buttonEntries = new ArrayList<>();
    private final List<BeaconStyleButton> pageButtons = new ArrayList<>();
    private List<ResourceKey<BeaconFunction>> functionList = List.of();
    private int page;
    private boolean pageFromSelection = true;

    public SafeHavenBeaconScreen(BeaconMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.functions = BeaconMenuFunctions.of(menu);
        this.imageWidth = BeaconPanelLayout.WIDTH;
        this.imageHeight = HEIGHT;
    }

    /**
     * Puts the beacon screen of the mod in place of the vanilla beacon screen. A subclass of the vanilla screen from
     * another mod stays.
     *
     * @param event the event of the screen
     */
    public static void onScreenOpening(ScreenEvent.Opening event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getNewScreen() instanceof BeaconScreen screen
                && screen.getClass() == BeaconScreen.class
                && minecraft.player != null) {
            event.setNewScreen(
                    new SafeHavenBeaconScreen(screen.getMenu(), minecraft.player.getInventory(), screen.getTitle()));
        }
    }

    @Override
    protected void init() {
        super.init();
        functionList = FunctionList.sorted();
        rebuildFunctionButtons();
    }

    private void rebuildFunctionButtons() {
        functionButtons.forEach(this::removeWidget);
        pageButtons.forEach(this::removeWidget);
        functionButtons.clear();
        buttonEntries.clear();
        pageButtons.clear();
        int entries = FunctionButtons.entryCount(functionList.size());
        int pages = FunctionButtons.pageCount(entries, BeaconPanelLayout.BUTTONS_PER_PAGE);
        if (pageFromSelection) {
            page = FunctionButtons.pageOf(selectedEntry(), BeaconPanelLayout.BUTTONS_PER_PAGE);
        }
        page = FunctionButtons.clampPage(page, pages);
        for (int slot = 0; slot < BeaconPanelLayout.BUTTONS_PER_PAGE; slot++) {
            int entry = page * BeaconPanelLayout.BUTTONS_PER_PAGE + slot;
            if (entry >= entries) {
                break;
            }
            BeaconStyleButton button = BeaconStyleButton.withIcon(
                    leftPos + BeaconPanelLayout.buttonX(slot),
                    topPos + BeaconPanelLayout.buttonY(slot),
                    entryName(entry),
                    entryIcon(entry),
                    () -> click(entry));
            if (entry == FunctionButtons.NONE) {
                button.tooltip(Component.translatable(PREFIX + "none")
                        .append("\n")
                        .append(Component.translatable(PREFIX + "none.tooltip")));
            }
            functionButtons.add(addRenderableWidget(button));
            buttonEntries.add(entry);
        }
        if (pages > 1) {
            BeaconStyleButton previous = BeaconStyleButton.withText(
                    leftPos + BeaconPanelLayout.PREVIOUS_X,
                    topPos + BeaconPanelLayout.PAGE_Y,
                    Component.translatable(PREFIX + "previous"),
                    Component.literal("<"),
                    () -> changePage(-1));
            previous.active = page > 0;
            BeaconStyleButton next = BeaconStyleButton.withText(
                    leftPos + BeaconPanelLayout.NEXT_X,
                    topPos + BeaconPanelLayout.PAGE_Y,
                    Component.translatable(PREFIX + "next"),
                    Component.literal(">"),
                    () -> changePage(1));
            next.active = page < pages - 1;
            pageButtons.add(addRenderableWidget(previous));
            pageButtons.add(addRenderableWidget(next));
        }
        updateSelection();
    }

    private void changePage(int delta) {
        pageFromSelection = false;
        page += delta;
        rebuildFunctionButtons();
    }

    private void click(int buttonId) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, buttonId);
        }
    }

    /** Gives the entry of the function of the beacon: 0 for no function. */
    private int selectedEntry() {
        int index = functions.functionIndex();
        return index < 0 ? FunctionButtons.NONE : FunctionButtons.buttonOf(index);
    }

    private void updateSelection() {
        int selected = selectedEntry();
        for (int i = 0; i < functionButtons.size(); i++) {
            functionButtons.get(i).setSelected(buttonEntries.get(i) == selected);
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();
        updateSelection();
    }

    private Component entryName(int entry) {
        if (entry == FunctionButtons.NONE) {
            return Component.translatable(PREFIX + "none");
        }
        return BeaconFunction.name(functionList.get(FunctionButtons.functionOf(entry)));
    }

    private ItemStack entryIcon(int entry) {
        if (entry == FunctionButtons.NONE) {
            return new ItemStack(Items.BARRIER);
        }
        BeaconFunction function = ModRegistries.FUNCTIONS.get(functionList.get(FunctionButtons.functionOf(entry)));
        return function == null ? ItemStack.EMPTY : function.icon();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int left = leftPos;
        int top = topPos;
        int sectionX = left + BeaconPanelLayout.LEFT_PART_WIDTH;
        int rightX = sectionX + BeaconPanelLayout.SECTION_WIDTH;
        graphics.blit(TEXTURE, left, top, 0, 0, BeaconPanelLayout.LEFT_PART_WIDTH, HEIGHT);
        graphics.blit(
                TEXTURE,
                sectionX - BeaconPanelLayout.DIVIDER_WIDTH,
                top,
                BeaconPanelLayout.DIVIDER_U,
                0,
                BeaconPanelLayout.DIVIDER_WIDTH,
                BeaconPanelLayout.DIVIDER_HEIGHT);
        graphics.blit(
                TEXTURE,
                sectionX,
                top,
                BeaconPanelLayout.SECTION_WIDTH,
                HEIGHT,
                BeaconPanelLayout.FILL_U,
                0,
                1,
                HEIGHT,
                TEXTURE_SIZE,
                TEXTURE_SIZE);
        graphics.blit(
                TEXTURE, rightX, top, BeaconPanelLayout.RIGHT_PART_U, 0, BeaconPanelLayout.RIGHT_PART_WIDTH, HEIGHT);
        graphics.blit(
                TEXTURE,
                left + BeaconPanelLayout.STOCK_X - 1,
                top + BeaconPanelLayout.STOCK_Y - 1,
                BeaconPanelLayout.SLOT_FRAME_U,
                BeaconPanelLayout.SLOT_FRAME_V,
                BeaconPanelLayout.SLOT_FRAME,
                BeaconPanelLayout.SLOT_FRAME);
        // The vanilla screen shows the payment items in front of the panel.
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 100.0F);
        graphics.renderItem(new ItemStack(Items.NETHERITE_INGOT), left + 20, top + 109);
        graphics.renderItem(new ItemStack(Items.EMERALD), left + 41, top + 109);
        graphics.renderItem(new ItemStack(Items.DIAMOND), left + 41 + 22, top + 109);
        graphics.renderItem(new ItemStack(Items.GOLD_INGOT), left + 42 + 44, top + 109);
        graphics.renderItem(new ItemStack(Items.IRON_INGOT), left + 42 + 66, top + 109);
        graphics.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawCenteredString(
                font,
                Component.translatable(PREFIX + "function"),
                BeaconPanelLayout.SECTION_CENTER_X,
                BeaconPanelLayout.LABEL_Y,
                LABEL_COLOR);
        long remaining = functions.remainingTicks();
        if (remaining <= 0) {
            drawFitted(graphics, Component.translatable(PREFIX + "stock.empty"), STOCK_TEXT_X, STOCK_TEXT_Y,
                    INACTIVE_COLOR);
        } else if (FuelRules.isLow(remaining)) {
            drawFitted(graphics, Component.translatable(PREFIX + "stock.low", CostRules.days(remaining)),
                    STOCK_TEXT_X, STOCK_TEXT_Y, INACTIVE_COLOR);
        } else {
            drawFitted(graphics, Component.translatable(PREFIX + "stock", CostRules.days(remaining)),
                    STOCK_TEXT_X, STOCK_TEXT_Y, TEXT_COLOR);
        }
        int ticks = functions.ticksPerItem();
        drawFitted(graphics,
                Component.translatable(PREFIX + "cost.short", CostRules.minutes(ticks), CostRules.seconds(ticks)),
                STOCK_TEXT_X, STOCK_TEXT_Y + BeaconPanelLayout.LINE_HEIGHT - 1, TEXT_COLOR);
        drawFitted(graphics, Component.translatable(PREFIX + "state." + stateKey()), INFO_X,
                BeaconPanelLayout.infoY(0), stateColor());
        if (functions.hasLoadedChunks()) {
            // Red when a limit gives the beacon fewer chunks than its area.
            int chunksColor = functions.loadedChunks() < functions.areaChunks() ? INACTIVE_COLOR : TEXT_COLOR;
            drawFitted(graphics,
                    Component.translatable(PREFIX + "chunks", functions.loadedChunks(), functions.areaChunks()),
                    INFO_X, BeaconPanelLayout.infoY(1), chunksColor);
            drawFitted(graphics,
                    Component.translatable(PREFIX + "chunks.server", functions.serverChunks(), functions.serverLimit()),
                    INFO_X, BeaconPanelLayout.infoY(2), TEXT_COLOR);
            if (functions.hasOwner()) {
                // Red when the beacons of the owner load the limit for each player.
                int ownerColor = functions.ownerChunks() >= functions.playerLimit() ? INACTIVE_COLOR : TEXT_COLOR;
                drawFitted(graphics,
                        Component.translatable(PREFIX + "chunks.owner", functions.ownerChunks(), functions.playerLimit()),
                        INFO_X, BeaconPanelLayout.infoY(3), ownerColor);
            } else {
                drawFitted(graphics, Component.translatable(PREFIX + "chunks.owner.none"), INFO_X,
                        BeaconPanelLayout.infoY(3), TEXT_COLOR);
            }
        }
    }

    private String stateKey() {
        if (functions.isOff()) {
            return "off";
        } else if (functions.functionIndex() < 0) {
            return "none";
        }
        return functions.isActive() ? "active" : "inactive";
    }

    private int stateColor() {
        return switch (stateKey()) {
            case "off", "inactive" -> INACTIVE_COLOR;
            case "active" -> ACTIVE_COLOR;
            default -> TEXT_COLOR;
        };
    }

    /** Draws a text on one line. If the text is wider than the space up to the right edge, it ends with "...". */
    private void drawFitted(GuiGraphics graphics, Component text, int x, int y, int color) {
        int space = TEXT_RIGHT - x;
        if (font.width(text) <= space) {
            graphics.drawString(font, text, x, y, color, false);
            return;
        }
        FormattedText cut = font.substrByWidth(text, space - font.width(ELLIPSIS));
        graphics.drawString(
                font, Language.getInstance().getVisualOrder(FormattedText.composite(cut, ELLIPSIS)), x, y, color, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        List<Component> tooltip = hoverTooltip(mouseX - leftPos, mouseY - topPos);
        if (tooltip != null) {
            List<FormattedCharSequence> lines = new ArrayList<>();
            tooltip.forEach(line -> lines.addAll(font.split(line, 200)));
            graphics.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    /**
     * Gives the tooltip of the part of the screen under the mouse.
     *
     * @param x the horizontal position of the mouse, from the left of the panel
     * @param y the vertical position of the mouse, from the top of the panel
     * @return the lines of the tooltip, or null when the mouse is not on a text of the mod or on the empty stock slot
     */
    @Nullable
    private List<Component> hoverTooltip(int x, int y) {
        if (!menu.getCarried().isEmpty()) {
            return null;
        }
        if (hoveredSlot != null && hoveredSlot.index == BeaconMenuFunctions.STOCK_SLOT) {
            return hoveredSlot.hasItem() ? null : stockTooltip();
        }
        boolean stockText = x >= STOCK_TEXT_X
                && x < TEXT_RIGHT
                && y >= STOCK_TEXT_Y
                && y < STOCK_TEXT_Y + 2 * BeaconPanelLayout.LINE_HEIGHT;
        if (stockText) {
            int ticks = functions.ticksPerItem();
            return List.of(
                    Component.translatable(PREFIX + "stock.tooltip", CostRules.days(functions.remainingTicks())),
                    Component.translatable(PREFIX + "cost", CostRules.minutes(ticks), CostRules.seconds(ticks)),
                    Component.translatable(PREFIX + "cost.stack", CostRules.STACK_SIZE, CostRules.stackDays(ticks)));
        }
        if (x < INFO_X || x >= TEXT_RIGHT || y < BeaconPanelLayout.infoY(0)) {
            return null;
        }
        int line = (y - BeaconPanelLayout.infoY(0)) / BeaconPanelLayout.LINE_HEIGHT;
        if (line == 0) {
            return List.of(Component.translatable(PREFIX + "state." + stateKey() + ".tooltip"));
        }
        if (!functions.hasLoadedChunks() || line >= BeaconPanelLayout.INFO_LINES) {
            return null;
        }
        if (line < 3) {
            return List.of(Component.translatable(
                    PREFIX + "chunks.tooltip",
                    functions.loadedChunks(),
                    functions.areaChunks(),
                    functions.serverChunks(),
                    functions.serverLimit()));
        }
        return List.of(functions.hasOwner()
                ? Component.translatable(PREFIX + "chunks.owner.tooltip", functions.ownerChunks(),
                        functions.playerLimit())
                : Component.translatable(PREFIX + "chunks.owner.none.tooltip"));
    }

    private List<Component> stockTooltip() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(PREFIX + "stock.accepts"));
        BuiltInRegistries.ITEM.getTag(ModTags.CONSUMABLES).ifPresent(items -> items.forEach(
                item -> lines.add(Component.literal("- ").append(item.value().getDescription()))));
        return lines;
    }
}
