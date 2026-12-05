package io.github.nicolasgoyon.safehaven.gametest;

import io.github.nicolasgoyon.safehaven.SafeHaven;
import io.github.nicolasgoyon.safehaven.api.BeaconFunction;
import io.github.nicolasgoyon.safehaven.api.SafeHavenApi;
import io.github.nicolasgoyon.safehaven.config.SafeHavenConfig;
import io.github.nicolasgoyon.safehaven.function.ChunkRules;
import io.github.nicolasgoyon.safehaven.function.LoadedChunks;
import io.github.nicolasgoyon.safehaven.function.ModFunctions;
import io.github.nicolasgoyon.safehaven.menu.BeaconMenuFunctions;
import io.github.nicolasgoyon.safehaven.menu.FunctionButtons;
import io.github.nicolasgoyon.safehaven.menu.FunctionList;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * In-game tests of the part of the mod in the vanilla beacon menu: the selection of one function, the state and the
 * cost.
 */
@GameTestHolder(SafeHaven.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FunctionScreenGameTests {
    private static final int TIMEOUT = 300;

    private FunctionScreenGameTests() {
    }

    private static int buttonOf(ResourceKey<BeaconFunction> function) {
        return FunctionButtons.buttonOf(FunctionList.sorted().indexOf(function));
    }

    private static Player playerAt(GameTestHelper helper, BlockPos relative) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(relative);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }

    /** The menu gives the loaded chunks of the beacon and of the server, and the limit of the server. */
    @GameTest(template = "beacon", timeoutTicks = TIMEOUT, batch = "safehaven_screen_chunks")
    public static void menuShowsTheLoadedChunks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 1);
        Player player = playerAt(helper, BeaconTestSupport.BEACON.east(2));
        BeaconMenu beaconMenu = BeaconTestSupport.openMenu(helper, player);
        BeaconMenuFunctions menu = BeaconMenuFunctions.of(beaconMenu);
        SafeHavenConfig.Server config = SafeHavenConfig.SERVER;
        int before = config.maxLoadedChunks();
        int area = ChunkRules.areaChunks(beacon.getX(), beacon.getZ(), config.radius(1)).size();
        helper.assertFalse(menu.hasLoadedChunks(), "No function: the screen shows no chunks");
        SafeHavenApi.setFunction(level, beacon, ModFunctions.LOADED_CHUNKS.getKey());
        helper.assertTrue(menu.hasLoadedChunks(), "The function is \"loaded chunks\"");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(menu.loadedChunks() == area, "The beacon must load its area"))
                .thenExecute(() -> {
                    helper.assertTrue(menu.areaChunks() == area, "The menu gives the chunks of the area");
                    helper.assertTrue(
                            menu.serverChunks() == LoadedChunks.totalLoadedChunks(level),
                            "The menu gives the chunks of the server");
                    helper.assertTrue(menu.serverLimit() == before, "The menu gives the limit");
                    config.setMaxLoadedChunks(100_000);
                    helper.assertTrue(menu.serverLimit() == 100_000, "The menu gives a limit above 32767");
                    config.setMaxLoadedChunks(before);
                    BeaconTestSupport.removeBeacon(helper);
                    helper.assertTrue(menu.loadedChunks() == 0, "A removed beacon loads no chunk");
                    helper.assertTrue(menu.areaChunks() == 0, "A removed beacon has no area");
                })
                .thenSucceed();
    }

    /** A click on a function selects it. A new selection replaces the function. The button "none" removes it. */
    @GameTest(template = "beacon", batch = "safehaven_screen_select")
    public static void clickSelectsOneFunction(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 1);
        Player player = playerAt(helper, BeaconTestSupport.BEACON.east(2));
        BeaconMenu beaconMenu = BeaconTestSupport.openMenu(helper, player);
        BeaconMenuFunctions menu = BeaconMenuFunctions.of(beaconMenu);
        helper.assertTrue(menu.functionIndex() == -1, "No function at the start");

        helper.assertTrue(beaconMenu.clickMenuButton(player, buttonOf(ModFunctions.NO_HOSTILE_SPAWNS.getKey())), "Click");
        helper.assertTrue(
                SafeHavenApi.getFunction(level, beacon).equals(Optional.of(ModFunctions.NO_HOSTILE_SPAWNS.getKey())),
                "The click selects the function");
        helper.assertTrue(
                menu.functionIndex() == FunctionList.sorted().indexOf(ModFunctions.NO_HOSTILE_SPAWNS.getKey()),
                "The menu shows the function");

        beaconMenu.clickMenuButton(player, buttonOf(ModFunctions.LOADED_CHUNKS.getKey()));
        helper.assertTrue(
                SafeHavenApi.getFunction(level, beacon).equals(Optional.of(ModFunctions.LOADED_CHUNKS.getKey())),
                "A new selection replaces the function");

        beaconMenu.clickMenuButton(player, FunctionButtons.NONE);
        helper.assertTrue(SafeHavenApi.getFunction(level, beacon).isEmpty(), "The button none removes the function");
        helper.assertTrue(menu.functionIndex() == -1, "The menu shows no function");
        helper.assertTrue(
                menu.ticksPerItem() == SafeHavenConfig.SERVER.ticksPerItem(), "The menu gives the cost");
        BeaconTestSupport.removeBeacon(helper);
        helper.succeed();
    }

    /** A button that is not in the list changes nothing. */
    @GameTest(template = "beacon", batch = "safehaven_screen_invalid")
    public static void invalidButtonChangesNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 1);
        Player player = playerAt(helper, BeaconTestSupport.BEACON.east(2));
        SafeHavenApi.setFunction(level, beacon, ModFunctions.NO_HOSTILE_SPAWNS.getKey());
        BeaconMenu beaconMenu = BeaconTestSupport.openMenu(helper, player);
        BeaconMenuFunctions menu = BeaconMenuFunctions.of(beaconMenu);
        int outside = FunctionButtons.buttonOf(FunctionList.sorted().size());
        helper.assertFalse(beaconMenu.clickMenuButton(player, outside), "The server refuses the button");
        helper.assertFalse(beaconMenu.clickMenuButton(player, -5), "The server refuses a negative button");
        helper.assertTrue(
                SafeHavenApi.getFunction(level, beacon).equals(Optional.of(ModFunctions.NO_HOSTILE_SPAWNS.getKey())),
                "The beacon keeps its function");
        helper.assertTrue(
                menu.functionIndex() == FunctionList.sorted().indexOf(ModFunctions.NO_HOSTILE_SPAWNS.getKey()),
                "The menu shows the function");
        BeaconTestSupport.removeBeacon(helper);
        helper.succeed();
    }

    /** The menu shows the state of the function: active with a pyramid and a free beam, not active with no pyramid. */
    @GameTest(template = "beacon", timeoutTicks = TIMEOUT, batch = "safehaven_screen_state")
    public static void menuShowsTheState(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 1);
        Player player = playerAt(helper, BeaconTestSupport.BEACON.east(2));
        BeaconMenu beaconMenu = BeaconTestSupport.openMenu(helper, player);
        BeaconMenuFunctions menu = BeaconMenuFunctions.of(beaconMenu);
        beaconMenu.clickMenuButton(player, buttonOf(TestFunctions.TEST));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(menu.isActive(), "The function must be active"))
                .thenExecute(() -> helper.setBlock(BeaconTestSupport.BEACON.above(), Blocks.STONE))
                .thenWaitUntil(() -> helper.assertFalse(menu.isActive(), "A blocked beam: not active"))
                .thenExecute(() -> BeaconTestSupport.removeBeacon(helper))
                .thenSucceed();
    }

    /** The menu closes when the beacon is removed or when the player is far. */
    @GameTest(template = "beacon", batch = "safehaven_screen_valid")
    public static void menuNeedsTheBeaconNear(GameTestHelper helper) {
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 1);
        Player near = playerAt(helper, BeaconTestSupport.BEACON.east(2));
        BeaconMenu menu = BeaconTestSupport.openMenu(helper, near);
        helper.assertTrue(menu.stillValid(near), "A player near the beacon");
        Player far = playerAt(helper, BeaconTestSupport.BEACON.east(2));
        far.setPos(beacon.getX() + 20.5, beacon.getY(), beacon.getZ() + 0.5);
        helper.assertFalse(menu.stillValid(far), "A player far from the beacon");
        BeaconTestSupport.removeBeacon(helper);
        helper.assertFalse(menu.stillValid(near), "No beacon: the menu closes");
        helper.succeed();
    }

    /**
     * The beacon menu has the vanilla slots at their vanilla indexes, then the stock slot. The menu of the client has
     * the same slots and data slots as the menu of the server, so the game can synchronize them.
     */
    @GameTest(template = "beacon", batch = "safehaven_screen_slots")
    public static void beaconMenuHasTheStockSlot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 1);
        Player player = playerAt(helper, BeaconTestSupport.BEACON.east(2));
        BeaconMenu server = BeaconTestSupport.openMenu(helper, player);
        BeaconMenu client = new BeaconMenu(1, player.getInventory());
        helper.assertTrue(server.slots.size() == BeaconMenuFunctions.STOCK_SLOT + 1, "38 slots on the server");
        helper.assertTrue(client.slots.size() == server.slots.size(), "The client has the same slots");
        helper.assertTrue(
                server.getSlot(BeaconMenuFunctions.STOCK_SLOT) == BeaconMenuFunctions.of(server).stockSlot(),
                "The last slot is the stock slot");
        helper.assertTrue(server.getSlot(0).mayPlace(new ItemStack(Items.IRON_INGOT)), "Slot 0 is the payment slot");
        helper.assertTrue(
                server.getSlot(BeaconMenuFunctions.INVENTORY_START).container == player.getInventory()
                        && server.getSlot(BeaconMenuFunctions.INVENTORY_END - 1).container == player.getInventory(),
                "The slots 1 to 36 are the inventory of the player");
        helper.assertTrue(
                BeaconMenuFunctions.of(client).data().getCount() == BeaconMenuFunctions.of(server).data().getCount(),
                "The client has the same data slots");
        SafeHavenApi.setFunction(level, beacon, ModFunctions.NO_HOSTILE_SPAWNS.getKey());
        int index = FunctionList.sorted().indexOf(ModFunctions.NO_HOSTILE_SPAWNS.getKey());
        helper.assertTrue(BeaconMenuFunctions.of(server).functionIndex() == index, "The server menu gives the function");
        BeaconTestSupport.removeBeacon(helper);
        helper.succeed();
    }
}
