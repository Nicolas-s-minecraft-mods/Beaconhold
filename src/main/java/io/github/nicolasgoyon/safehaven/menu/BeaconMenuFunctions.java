package io.github.nicolasgoyon.safehaven.menu;

import io.github.nicolasgoyon.safehaven.api.BeaconFunction;
import io.github.nicolasgoyon.safehaven.beacon.BeaconPower;
import io.github.nicolasgoyon.safehaven.beacon.BeaconRecord;
import io.github.nicolasgoyon.safehaven.beacon.BeaconTracker;
import io.github.nicolasgoyon.safehaven.config.SafeHavenConfig;
import io.github.nicolasgoyon.safehaven.cost.BeaconStock;
import io.github.nicolasgoyon.safehaven.cost.CostRules;
import io.github.nicolasgoyon.safehaven.cost.FuelRules;
import io.github.nicolasgoyon.safehaven.cost.ModTags;
import io.github.nicolasgoyon.safehaven.cost.StockContainer;
import io.github.nicolasgoyon.safehaven.function.LoadedChunks;
import io.github.nicolasgoyon.safehaven.function.ModFunctions;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;

/**
 * The part of the mod in the vanilla beacon menu: the stock slot of the consumable, the data slots and the function
 * buttons. A mixin adds this part to each beacon menu, on the server and on the client.
 *
 * <p>The player selects one function, or no function. The menu shows the function of the beacon, its state and the
 * cost. The player puts the stock of the consumable in the stock slot.
 *
 * <p>The function buttons of the screen send their id to the server (see {@link FunctionButtons}). The server sets the
 * function of the beacon. The data slots give the function, the state, the fuel, the cost, the loaded chunks and the
 * use of the owner to the client.
 */
public final class BeaconMenuFunctions {
    /** The data slot of the index of the function in the sorted list, or -1 for no function. */
    public static final int DATA_FUNCTION = 0;

    /** The data slot of the state of the function: 1 for active, 0 for not active. */
    public static final int DATA_ACTIVE = 1;

    /** The data slot of the fuel: the number of ticks that the last consumable item still gives. */
    public static final int DATA_FUEL = 2;

    /** The data slot of the number of chunks that the beacon loads. */
    public static final int DATA_CHUNKS = 3;

    /** The data slot of the number of chunks that the area of the active "loaded chunks" beacon touches. */
    public static final int DATA_AREA_CHUNKS = 4;

    /** The data slots of the number of chunks that all the beacons of the server load (see {@link DataValues}). */
    public static final int DATA_SERVER_CHUNKS_LOW = 5;

    public static final int DATA_SERVER_CHUNKS_HIGH = 6;

    /** The data slots of the limit of the server (see {@link DataValues}). */
    public static final int DATA_LIMIT_LOW = 7;

    public static final int DATA_LIMIT_HIGH = 8;

    /** The data slot of the power state: 1 when the beacon is off because it has no consumable, else 0. */
    public static final int DATA_OFF = 9;

    /** The data slots of the number of chunks that the beacons of the owner load (see {@link DataValues}). */
    public static final int DATA_OWNER_CHUNKS_LOW = 10;

    public static final int DATA_OWNER_CHUNKS_HIGH = 11;

    /** The data slots of the limit for each player (see {@link DataValues}). */
    public static final int DATA_PLAYER_LIMIT_LOW = 12;

    public static final int DATA_PLAYER_LIMIT_HIGH = 13;

    /** The data slot of the owner: 1 when the beacon has a known owner, else 0. */
    public static final int DATA_HAS_OWNER = 14;

    /** The data slots of the number of ticks for each consumable item (see {@link DataValues}). */
    public static final int DATA_TICKS_LOW = 15;

    public static final int DATA_TICKS_HIGH = 16;

    /** The number of data slots. The menu adds them after the 3 data slots of the vanilla beacon menu. */
    public static final int DATA_COUNT = 17;

    /**
     * The index of the stock slot in the beacon menu. The vanilla menu has the payment slot (index 0) and the 36 slots
     * of the inventory of the player (index 1 to 36). The stock slot comes after them.
     */
    public static final int STOCK_SLOT = 37;

    /** The index of the first slot of the inventory of the player in the beacon menu. */
    public static final int INVENTORY_START = 1;

    /** The index after the last slot of the inventory of the player in the beacon menu. */
    public static final int INVENTORY_END = 37;

    /** The position of the stock slot in the screen: in the grey area at the right of the inventory. */
    public static final int STOCK_X = 204;

    public static final int STOCK_Y = 137;

    private final ContainerData data;
    private final Slot stockSlot;
    private final ContainerLevelAccess access;

    private BeaconMenuFunctions(ContainerData data, Container stock, ContainerLevelAccess access) {
        this.data = data;
        this.stockSlot = new StockSlot(stock, STOCK_X, STOCK_Y);
        this.access = access;
    }

    /**
     * Makes the part of the mod for a beacon menu.
     *
     * @param access the access to the beacon of the menu. On the client, the access has no position.
     * @return the part on the server, with the values of the beacon, or the part on the client, with empty values
     */
    public static BeaconMenuFunctions create(ContainerLevelAccess access) {
        return access.evaluate(BeaconMenuFunctions::server)
                .flatMap(part -> part)
                .orElseGet(() -> new BeaconMenuFunctions(
                        new SimpleContainerData(DATA_COUNT), new SimpleContainer(1), access));
    }

    private static Optional<BeaconMenuFunctions> server(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return Optional.empty();
        }
        Container stock = serverLevel.getBlockEntity(pos) instanceof BeaconBlockEntity beacon
                ? new StockContainer(beacon)
                : new SimpleContainer(1);
        return Optional.of(new BeaconMenuFunctions(
                serverData(serverLevel, pos), stock, ContainerLevelAccess.create(serverLevel, pos)));
    }

    private static ContainerData serverData(ServerLevel level, BlockPos pos) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case DATA_FUNCTION -> FunctionList.indexOf(BeaconTracker.getFunction(level, pos));
                    case DATA_ACTIVE -> BeaconTracker.getRecord(level, pos)
                                    .map(BeaconRecord::active)
                                    .orElse(false)
                            ? 1
                            : 0;
                    case DATA_FUEL -> level.getBlockEntity(pos) instanceof BeaconBlockEntity beacon
                            ? BeaconStock.fuel(beacon)
                            : 0;
                    case DATA_CHUNKS -> LoadedChunks.chunksOf(level, pos).size();
                    case DATA_AREA_CHUNKS -> LoadedChunks.areaChunkCount(level, pos);
                    case DATA_SERVER_CHUNKS_LOW -> DataValues.low(LoadedChunks.totalLoadedChunks(level));
                    case DATA_SERVER_CHUNKS_HIGH -> DataValues.high(LoadedChunks.totalLoadedChunks(level));
                    case DATA_LIMIT_LOW -> DataValues.low(SafeHavenConfig.SERVER.maxLoadedChunks());
                    case DATA_LIMIT_HIGH -> DataValues.high(SafeHavenConfig.SERVER.maxLoadedChunks());
                    case DATA_OFF -> level.getBlockEntity(pos) instanceof BeaconBlockEntity beacon
                                    && BeaconPower.isOffWithNoConsumable(beacon)
                            ? 1
                            : 0;
                    case DATA_OWNER_CHUNKS_LOW -> DataValues.low(ownerChunks(level, pos));
                    case DATA_OWNER_CHUNKS_HIGH -> DataValues.high(ownerChunks(level, pos));
                    case DATA_PLAYER_LIMIT_LOW -> DataValues.low(SafeHavenConfig.SERVER.maxChunksPerPlayer());
                    case DATA_PLAYER_LIMIT_HIGH -> DataValues.high(SafeHavenConfig.SERVER.maxChunksPerPlayer());
                    case DATA_HAS_OWNER -> LoadedChunks.ownerOf(level, pos) != null ? 1 : 0;
                    case DATA_TICKS_LOW -> DataValues.low(SafeHavenConfig.SERVER.ticksPerItem());
                    case DATA_TICKS_HIGH -> DataValues.high(SafeHavenConfig.SERVER.ticksPerItem());
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                // The server reads the values from the beacon. The client cannot change them.
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    /**
     * Gives the part of the mod of a beacon menu.
     *
     * @param menu the beacon menu
     * @return the part of the mod
     */
    public static BeaconMenuFunctions of(BeaconMenu menu) {
        return ((BeaconFunctionsHolder) menu).safehaven$functions();
    }

    /**
     * Gives the stock slot. The mixin adds it to the beacon menu.
     *
     * @return the stock slot
     */
    public Slot stockSlot() {
        return stockSlot;
    }

    /**
     * Gives the data slots. The mixin adds them to the beacon menu.
     *
     * @return the data slots
     */
    public ContainerData data() {
        return data;
    }

    /**
     * Gives the index of the function of the beacon.
     *
     * @return the index in the sorted list, or -1 for no function
     */
    public int functionIndex() {
        return data.get(DATA_FUNCTION);
    }

    /**
     * Tells if the function of the beacon is active.
     *
     * @return true if the function is active
     */
    public boolean isActive() {
        return data.get(DATA_ACTIVE) != 0;
    }

    /**
     * Tells if the beacon is off because it has no consumable.
     *
     * @return true if the beacon has a pyramid and a free beam, but no fuel and no stock
     */
    public boolean isOff() {
        return data.get(DATA_OFF) != 0;
    }

    /**
     * Gives the fuel of the beacon.
     *
     * @return the number of ticks that the last consumable item still gives
     */
    public int fuel() {
        return data.get(DATA_FUEL);
    }

    /**
     * Tells if the function of the beacon is "loaded chunks".
     *
     * @return true if the beacon has the function "loaded chunks"
     */
    public boolean hasLoadedChunks() {
        int index = functionIndex();
        List<ResourceKey<BeaconFunction>> functions = FunctionList.sorted();
        return index >= 0
                && index < functions.size()
                && functions.get(index).equals(ModFunctions.LOADED_CHUNKS.getKey());
    }

    /**
     * Gives the number of chunks that the beacon loads.
     *
     * @return the number of chunks
     */
    public int loadedChunks() {
        return data.get(DATA_CHUNKS);
    }

    /**
     * Gives the number of chunks that the area of the beacon touches, when the function "loaded chunks" is active.
     *
     * @return the number of chunks, or 0 when the function "loaded chunks" is not active
     */
    public int areaChunks() {
        return data.get(DATA_AREA_CHUNKS);
    }

    /**
     * Gives the number of chunks that all the beacons of the server load.
     *
     * @return the number of chunks
     */
    public int serverChunks() {
        return DataValues.join(data.get(DATA_SERVER_CHUNKS_LOW), data.get(DATA_SERVER_CHUNKS_HIGH));
    }

    /**
     * Gives the limit of the server.
     *
     * @return the value of the server option {@code loadedChunks.maxLoadedChunks}
     */
    public int serverLimit() {
        return DataValues.join(data.get(DATA_LIMIT_LOW), data.get(DATA_LIMIT_HIGH));
    }

    /**
     * Tells if the beacon has a known owner: the player that placed it.
     *
     * @return true if the beacon has a known owner
     */
    public boolean hasOwner() {
        return data.get(DATA_HAS_OWNER) == 1;
    }

    /**
     * Gives the number of chunks that all the beacons of the owner of the beacon load.
     *
     * @return the number of chunks, or 0 when the beacon has no known owner
     */
    public int ownerChunks() {
        return DataValues.join(data.get(DATA_OWNER_CHUNKS_LOW), data.get(DATA_OWNER_CHUNKS_HIGH));
    }

    /**
     * Gives the limit for each player.
     *
     * @return the value of the server option {@code loadedChunks.maxChunksPerPlayer}
     */
    public int playerLimit() {
        return DataValues.join(data.get(DATA_PLAYER_LIMIT_LOW), data.get(DATA_PLAYER_LIMIT_HIGH));
    }

    /**
     * Gives the number of ticks for each consumable item.
     *
     * @return the value of the server option {@code cost.ticksPerItem}
     */
    public int ticksPerItem() {
        return DataValues.join(data.get(DATA_TICKS_LOW), data.get(DATA_TICKS_HIGH));
    }

    /**
     * Gives the time of operation in the stock and in the fuel of the beacon.
     *
     * @return the time in ticks
     */
    public long remainingTicks() {
        return FuelRules.remainingTicks(BeaconStock.usableCount(stockSlot.getItem()), fuel(), ticksPerItem());
    }

    private static int ownerChunks(ServerLevel level, BlockPos pos) {
        UUID owner = LoadedChunks.ownerOf(level, pos);
        return owner == null ? 0 : LoadedChunks.ownerChunks(level, owner);
    }

    /**
     * Applies a click on a function button. The vanilla beacon menu has no other button that uses this method.
     *
     * @param buttonId the id of the button (see {@link FunctionButtons})
     * @return true if the id is a valid button
     */
    public boolean clickButton(int buttonId) {
        List<ResourceKey<BeaconFunction>> functions = FunctionList.sorted();
        if (!FunctionButtons.isSelection(buttonId, functions.size())) {
            return false;
        }
        @Nullable ResourceKey<BeaconFunction> function =
                buttonId == FunctionButtons.NONE ? null : functions.get(FunctionButtons.functionOf(buttonId));
        access.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel) {
                BeaconTracker.setFunction(serverLevel, pos, function);
            }
        });
        return true;
    }

    /**
     * Tells if a shift click from the inventory of the player moves a stack into the stock slot.
     *
     * @param stack the stack
     * @return true for a consumable that is not a vanilla payment item. The vanilla rule moves the payment items.
     */
    public static boolean goesToStock(ItemStack stack) {
        return stack.is(ModTags.CONSUMABLES) && !stack.is(ItemTags.BEACON_PAYMENT_ITEMS);
    }

    /** The stock slot: it accepts one stack of the items of the tag {@link ModTags#CONSUMABLES}. */
    private static final class StockSlot extends Slot {
        StockSlot(Container container, int x, int y) {
            super(container, 0, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.is(ModTags.CONSUMABLES);
        }

        @Override
        public int getMaxStackSize() {
            return CostRules.STACK_SIZE;
        }
    }
}
