package io.github.nicolasgoyon.safehaven.gametest;

import io.github.nicolasgoyon.safehaven.SafeHaven;
import io.github.nicolasgoyon.safehaven.beacon.BeaconRecord;
import io.github.nicolasgoyon.safehaven.beacon.BeaconSavedData;
import io.github.nicolasgoyon.safehaven.cost.ModTags;
import io.github.nicolasgoyon.safehaven.function.ModFunctions;
import io.github.nicolasgoyon.safehaven.menu.ModMenus;
import io.github.nicolasgoyon.safehaven.registry.LegacyIds;
import io.github.nicolasgoyon.safehaven.registry.ModRegistries;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** In-game tests for the ids of the saved worlds (see {@link LegacyIds}). */
@GameTestHolder(SafeHaven.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LegacyIdsGameTests {
    private LegacyIdsGameTests() {
    }

    private static ResourceLocation legacy(String path) {
        return ResourceLocation.fromNamespaceAndPath(LegacyIds.NAMESPACE, path);
    }

    /** Each attachment, menu and function of the mod has an alias with the namespace of the saved worlds. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void legacyIdsGiveTheRegisteredObjects(GameTestHelper helper) {
        Map<String, Supplier<? extends AttachmentType<?>>> attachments = Map.of(
                "function", ModRegistries.BEACON_FUNCTION,
                "stock", ModRegistries.BEACON_STOCK,
                "fuel", ModRegistries.BEACON_FUEL,
                "fuel_tick", ModRegistries.BEACON_FUEL_TICK,
                "off", ModRegistries.BEACON_OFF,
                "owner", ModRegistries.BEACON_OWNER);
        attachments.forEach((path, attachment) -> helper.assertTrue(
                NeoForgeRegistries.ATTACHMENT_TYPES.get(legacy(path)) == attachment.get(),
                "The id beaconhold:" + path + " must give the attachment " + path));
        helper.assertTrue(
                BuiltInRegistries.MENU.get(legacy("beacon_functions")) == ModMenus.BEACON_FUNCTIONS.get(),
                "The id beaconhold:beacon_functions must give the menu of the functions");
        helper.assertTrue(
                ModRegistries.FUNCTIONS.get(legacy("no_hostile_spawns")) == ModFunctions.NO_HOSTILE_SPAWNS.get(),
                "The id beaconhold:no_hostile_spawns must give the function");
        helper.assertTrue(
                ModRegistries.FUNCTIONS.get(legacy("loaded_chunks")) == ModFunctions.LOADED_CHUNKS.get(),
                "The id beaconhold:loaded_chunks must give the function");
        helper.assertTrue(
                ModRegistries.FUNCTIONS.resolve(legacy("loaded_chunks")).equals(ModFunctions.LOADED_CHUNKS.getId()),
                "The registry must resolve beaconhold:loaded_chunks to safehaven:loaded_chunks");
        helper.succeed();
    }

    /** A beacon with the attachments of a saved world keeps its function, its fuel and its stock. */
    @GameTest(template = "beacon", timeoutTicks = 40)
    public static void beaconLoadsTheAttachmentsOfASavedWorld(GameTestHelper helper) {
        BeaconTestSupport.buildBeaconWithNoStock(helper, 1);
        BeaconBlockEntity beacon = BeaconTestSupport.beaconEntity(helper);
        ServerLevel level = helper.getLevel();
        CompoundTag tag = beacon.saveWithoutMetadata(level.registryAccess());
        CompoundTag attachments = new CompoundTag();
        // The function "no hostile spawns" takes no chunk tickets, so this test does not change the other tests.
        attachments.put(legacy("function").toString(), StringTag.valueOf(legacy("no_hostile_spawns").toString()));
        attachments.put(legacy("fuel").toString(), IntTag.valueOf(77));
        attachments.put(
                legacy("stock").toString(),
                ItemStack.OPTIONAL_CODEC
                        .encodeStart(
                                level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
                                new ItemStack(Items.QUARTZ, 5))
                        .getOrThrow());
        tag.put(AttachmentHolder.ATTACHMENTS_NBT_KEY, attachments);
        beacon.loadWithComponents(tag, level.registryAccess());

        helper.assertValueEqual(
                beacon.getExistingData(ModRegistries.BEACON_FUNCTION).orElse(null),
                ModFunctions.NO_HOSTILE_SPAWNS.getId(),
                "function of the beacon");
        helper.assertValueEqual(beacon.getData(ModRegistries.BEACON_FUEL), 77, "fuel of the beacon");
        ItemStack stock = beacon.getData(ModRegistries.BEACON_STOCK);
        helper.assertTrue(stock.is(Items.QUARTZ) && stock.getCount() == 5, "The beacon must keep its stock");
        helper.succeed();
    }

    /** The saved list of the beacons of a saved world gives the list of the mod, with the function ids of the mod. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void savedListOfASavedWorldGivesTheData(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String name = "safehaven_gametest_saved_world";
        BlockPos pos = new BlockPos(11, 70, -4);
        ListTag beacons = new ListTag();
        beacons.add(new BeaconRecord(pos, 3, true, legacy("loaded_chunks")).save());
        CompoundTag data = new CompoundTag();
        data.put("beacons", beacons);
        CompoundTag file = new CompoundTag();
        file.put("data", data);
        file.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
        Path folder = DimensionType.getStorageFolder(
                        level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT))
                .resolve("data");
        try {
            Files.createDirectories(folder);
            NbtIo.writeCompressed(file, folder.resolve(LegacyIds.savedDataName(name) + ".dat"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        BeaconSavedData saved = LegacyIds.computeIfAbsent(level.getDataStorage(), BeaconSavedData.FACTORY, name);
        BeaconRecord beacon = saved.get(pos);
        helper.assertTrue(beacon != null, "The saved list must contain the beacon of the saved world");
        helper.assertValueEqual(beacon.function(), ModFunctions.LOADED_CHUNKS.getId(), "function of the beacon");
        helper.assertValueEqual(beacon.pyramidLevel(), 3, "pyramid level of the beacon");
        helper.assertTrue(
                level.getDataStorage().get(BeaconSavedData.FACTORY, name) == saved,
                "The dimension must keep the list with the name of the mod");
        helper.assertTrue(saved.isDirty(), "The dimension must save the list with the name of the mod");
        helper.succeed();
    }

    /** The item tag of the consumables contains the tag of the datapacks of the saved worlds, when it exists. */
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void consumablesTagLoadsWithTheOptionalTag(GameTestHelper helper) {
        helper.assertTrue(
                new ItemStack(Items.AMETHYST_SHARD).is(ModTags.CONSUMABLES),
                "The tag must load with the optional tag of the saved worlds");
        helper.succeed();
    }
}
