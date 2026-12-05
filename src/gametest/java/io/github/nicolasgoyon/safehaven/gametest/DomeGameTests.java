package io.github.nicolasgoyon.safehaven.gametest;

import io.github.nicolasgoyon.safehaven.SafeHaven;
import io.github.nicolasgoyon.safehaven.api.SafeHavenApi;
import io.github.nicolasgoyon.safehaven.beacon.BeaconPower;
import io.github.nicolasgoyon.safehaven.beacon.BeaconTracker;
import io.github.nicolasgoyon.safehaven.config.SafeHavenConfig;
import io.github.nicolasgoyon.safehaven.config.ServerOptionChanges;
import io.github.nicolasgoyon.safehaven.cost.CostRules;
import io.github.nicolasgoyon.safehaven.function.ModFunctions;
import io.github.nicolasgoyon.safehaven.network.AreaSync;
import io.github.nicolasgoyon.safehaven.network.AreaSyncPayload;
import io.github.nicolasgoyon.safehaven.network.AreaVisibility;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** In-game tests of the areas that the server sends to the clients for the energy domes. */
@GameTestHolder(SafeHaven.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DomeGameTests {
    private static final int TIMEOUT = 300;

    /** The time limit of the test of the far list: the stock of one item lasts some periods of updates. */
    private static final int FAR_TIMEOUT = 600;

    private DomeGameTests() {
    }

    private static boolean hasArea(ServerLevel level, BlockPos beacon, int radius) {
        return AreaSync.areas(level).contains(new AreaSyncPayload.Area(beacon, radius));
    }

    private static boolean hasAnyArea(ServerLevel level, BlockPos beacon) {
        return AreaSync.areas(level).stream().anyMatch(area -> area.center().equals(beacon));
    }

    /** An active beacon has a dome with the radius of its area. A blocked beam removes the dome. */
    @GameTest(template = "beacon", timeoutTicks = TIMEOUT, batch = "safehaven_dome_active")
    public static void activeBeaconHasADome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 1);
        SafeHavenApi.setFunction(level, beacon, ModFunctions.NO_HOSTILE_SPAWNS.getKey());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hasArea(level, beacon, 20), "The dome must have a radius of 20"))
                .thenExecute(() -> helper.setBlock(BeaconTestSupport.BEACON.above(), Blocks.STONE))
                .thenWaitUntil(() -> helper.assertFalse(hasAnyArea(level, beacon), "A blocked beam has no dome"))
                .thenExecute(() -> BeaconTestSupport.removeBeacon(helper))
                .thenSucceed();
    }

    /** The function "loaded chunks" uses the area of the beacon, so it has a dome. */
    @GameTest(template = "beacon", timeoutTicks = TIMEOUT, batch = "safehaven_dome_chunks")
    public static void loadedChunksHasADome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 1);
        SafeHavenApi.setFunction(level, beacon, ModFunctions.LOADED_CHUNKS.getKey());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hasArea(level, beacon, 20), "The dome must have a radius of 20"))
                .thenExecute(() -> BeaconTestSupport.removeBeacon(helper))
                .thenSucceed();
    }

    /** A change of an active function marks the dimension, so that the server sends the areas. */
    @GameTest(template = "beacon", timeoutTicks = TIMEOUT, batch = "safehaven_dome_mark")
    public static void startMarksTheDimension(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 1);
        SafeHavenApi.setFunction(level, beacon, ModFunctions.NO_HOSTILE_SPAWNS.getKey());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hasArea(level, beacon, 20), "The beacon must be active"))
                .thenExecute(() -> {
                    SafeHavenApi.setFunction(level, beacon, TestFunctions.NO_AREA);
                    helper.assertTrue(AreaSync.isChanged(level), "A new function must mark the dimension");
                    helper.assertFalse(hasAnyArea(level, beacon), "A function with no area: no dome");
                    BeaconTestSupport.removeBeacon(helper);
                })
                .thenSucceed();
    }

    /** An active beacon with no function shows the dome of its area. */
    @GameTest(template = "beacon", timeoutTicks = TIMEOUT, batch = "safehaven_dome_beam")
    public static void beaconWithNoFunctionHasADome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 2);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hasArea(level, beacon, 38), "The dome must have a radius of 38"))
                .thenExecute(() -> helper.setBlock(BeaconTestSupport.BEACON.above(), Blocks.STONE))
                .thenWaitUntil(() -> helper.assertFalse(hasAnyArea(level, beacon), "A blocked beam has no dome"))
                .thenExecute(() -> BeaconTestSupport.removeBeacon(helper))
                .thenSucceed();
    }

    /**
     * With the vanilla powers in the vanilla range, a beacon with no function shows no dome. A change of the option
     * shows the dome at once.
     */
    @GameTest(template = "beacon", timeoutTicks = TIMEOUT, batch = "safehaven_dome_beam_vanilla")
    public static void beaconWithNoFunctionHasNoDomeWithTheVanillaRange(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SafeHavenConfig.SERVER.setVanillaPowersUseArea(false);
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 1);
        helper.startSequence()
                .thenExecuteAfter((int) BeaconTracker.UPDATE_INTERVAL * 3, () -> {
                    boolean dome = hasAnyArea(level, beacon);
                    SafeHavenConfig.SERVER.setVanillaPowersUseArea(true);
                    ServerOptionChanges.apply(level.getServer());
                    helper.assertFalse(dome, "No dome with the vanilla range");
                    helper.assertTrue(hasArea(level, beacon, 20), "The option on gives the dome at once");
                    helper.assertTrue(AreaSync.isChanged(level), "The server must send the areas again");
                    BeaconTestSupport.removeBeacon(helper);
                })
                .thenSucceed();
    }

    /** A beacon with no consumable is off and shows no dome. A stock shows the dome. */
    @GameTest(template = "beacon", timeoutTicks = TIMEOUT, batch = "safehaven_dome_off")
    public static void beaconWithNoConsumableHasNoDome(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos beacon = BeaconTestSupport.buildBeaconWithNoStock(helper, 1);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(
                        BeaconPower.isOffWithNoConsumable(BeaconTestSupport.beaconEntity(helper)),
                        "The beacon must be off with no consumable"))
                .thenExecute(() -> {
                    helper.assertFalse(hasAnyArea(level, beacon), "A beacon that is off has no dome");
                    BeaconTestSupport.setStock(helper, new ItemStack(Items.AMETHYST_SHARD, 64));
                })
                .thenWaitUntil(() -> helper.assertTrue(hasArea(level, beacon, 20), "A stock gives the dome"))
                .thenExecute(() -> BeaconTestSupport.removeBeacon(helper))
                .thenSucceed();
    }

    /** The server sends an area only to the players near its edge. */
    @GameTest(template = "beacon", timeoutTicks = TIMEOUT, batch = "safehaven_dome_near")
    public static void areaGoesOnlyToNearPlayers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos beacon = BeaconTestSupport.buildBeacon(helper, 1);
        SafeHavenApi.setFunction(level, beacon, ModFunctions.NO_HOSTILE_SPAWNS.getKey());
        AreaSyncPayload.Area area = new AreaSyncPayload.Area(beacon, 20);
        double x = beacon.getX() + 0.5;
        double z = beacon.getZ() + 0.5;
        double limit = 20 + AreaVisibility.sendDistance(SafeHavenConfig.SERVER.farDistance());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(hasArea(level, beacon, 20), "The beacon must be active"))
                .thenExecute(() -> {
                    helper.assertTrue(AreaSync.areasNear(level, x, z).contains(area), "A player at the beacon");
                    helper.assertTrue(
                            AreaSync.areasNear(level, x + limit - 1, z).contains(area), "A player near the limit");
                    helper.assertFalse(
                            AreaSync.areasNear(level, x + limit + 1, z).contains(area), "A player out of the limit");
                    helper.assertFalse(
                            AreaSync.areasNear(level, x, z - limit - 1).contains(area), "A player out of the limit");
                    BeaconTestSupport.removeBeacon(helper);
                })
                .thenSucceed();
    }

    /**
     * A player at 300 blocks, out of the render distance of most clients, gets the area of an active beacon. The area
     * leaves the list of the player when the stock of the beacon ends.
     */
    @GameTest(template = "beacon", timeoutTicks = FAR_TIMEOUT, batch = "safehaven_dome_far")
    public static void farPlayerGetsTheAreaUntilTheStockEnds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SafeHavenConfig.SERVER.setTicksPerItem(CostRules.MIN_TICKS_PER_ITEM);
        BlockPos beacon = BeaconTestSupport.buildBeaconWithNoStock(helper, 1);
        BeaconTestSupport.setStock(helper, new ItemStack(Items.AMETHYST_SHARD, 1));
        SafeHavenApi.setFunction(level, beacon, ModFunctions.NO_HOSTILE_SPAWNS.getKey());
        AreaSyncPayload.Area area = new AreaSyncPayload.Area(beacon, 20);
        double farX = beacon.getX() + 0.5 + 300;
        double z = beacon.getZ() + 0.5;
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(
                        AreaSync.areasNear(level, farX, z).contains(area), "A player at 300 blocks gets the area"))
                .thenWaitUntil(() -> helper.assertFalse(
                        AreaSync.areasNear(level, farX, z).contains(area), "The area leaves the list with no stock"))
                .thenExecute(() -> {
                    SafeHavenConfig.SERVER.setTicksPerItem(CostRules.DEFAULT_TICKS_PER_ITEM);
                    helper.assertFalse(hasAnyArea(level, beacon), "A beacon with no stock has no dome");
                    BeaconTestSupport.removeBeacon(helper);
                })
                .thenSucceed();
    }
}
