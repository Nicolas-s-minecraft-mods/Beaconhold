package io.github.nicolasgoyon.safehaven.registry;

import io.github.nicolasgoyon.safehaven.api.SafeHavenApi;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The ids of the saved worlds of the mod id {@value #NAMESPACE}. The aliases and the methods of this class read these
 * ids as the ids of the mod. Thus such a world opens with the mod and keeps its beacons, its loaded chunks and its
 * options.
 *
 * <ul>
 *   <li>The registries read {@code beaconhold:<path>} as {@code safehaven:<path>}.
 *   <li>The saved lists {@code beaconhold_<name>} give the data of the lists {@code safehaven_<name>}.
 *   <li>The config files {@code beaconhold-<type>.toml} give the values of the files {@code safehaven-<type>.toml}.
 *   <li>The command {@code /beaconhold} and the item tag {@code #beaconhold:beacon_consumables} stay available.
 * </ul>
 */
public final class LegacyIds {
    /** The namespace of the ids of the saved worlds. */
    public static final String NAMESPACE = "beaconhold";

    private LegacyIds() {
    }

    /**
     * Gives the id of the mod for an id of a saved world.
     *
     * @param id an id
     * @return the id with the namespace of the mod if the id has the namespace {@value #NAMESPACE}, else the same id
     */
    public static ResourceLocation migrate(ResourceLocation id) {
        if (!NAMESPACE.equals(id.getNamespace())) {
            return id;
        }
        return ResourceLocation.fromNamespaceAndPath(SafeHavenApi.MOD_ID, id.getPath());
    }

    /**
     * Adds an alias {@code beaconhold:<path>} for each entry of a register. Call this method before the registration
     * of the register on the mod event bus.
     *
     * @param register the register
     */
    public static void addAliases(DeferredRegister<?> register) {
        for (DeferredHolder<?, ?> entry : register.getEntries()) {
            register.addAlias(ResourceLocation.fromNamespaceAndPath(NAMESPACE, entry.getId().getPath()), entry.getId());
        }
    }

    /**
     * Gives the name of a saved list of a saved world.
     *
     * @param name the name of a saved list of the mod, {@code safehaven_<name>}
     * @return the name {@code beaconhold_<name>}
     */
    public static String savedDataName(String name) {
        String prefix = SafeHavenApi.MOD_ID + "_";
        if (!name.startsWith(prefix)) {
            throw new IllegalArgumentException("The name must start with " + prefix + ": " + name);
        }
        return NAMESPACE + "_" + name.substring(prefix.length());
    }

    /**
     * Gives a saved list of a dimension. When the dimension has no list with this name, the list of the saved world
     * (see {@link #savedDataName(String)}) gives the data. The dimension then saves the data with the new name. When
     * the two lists do not exist, the dimension makes a new list.
     *
     * @param storage the saved data of the dimension
     * @param factory the factory of the list
     * @param name the name of the list
     * @param <T> the type of the list
     * @return the saved list
     */
    public static <T extends SavedData> T computeIfAbsent(
            DimensionDataStorage storage, SavedData.Factory<T> factory, String name) {
        T data = storage.get(factory, name);
        if (data != null) {
            return data;
        }
        T legacy = storage.get(factory, savedDataName(name));
        if (legacy != null) {
            storage.set(name, legacy);
            legacy.setDirty();
            return legacy;
        }
        return storage.computeIfAbsent(factory, name);
    }

    /**
     * Copies the config file {@code beaconhold-<type>.toml} of a folder to {@code safehaven-<type>.toml}. The method
     * does nothing when the file of the mod exists or when the folder has no file {@code beaconhold-<type>.toml}.
     *
     * @param folder the folder of the config files
     * @param type the type of the config: {@code server}, {@code client} or {@code common}
     * @return true if the method copied the file
     * @throws UncheckedIOException if the copy fails
     */
    public static boolean copyConfigFile(Path folder, String type) {
        Path source = folder.resolve(NAMESPACE + "-" + type + ".toml");
        Path target = folder.resolve(SafeHavenApi.MOD_ID + "-" + type + ".toml");
        if (!Files.isRegularFile(source) || Files.exists(target)) {
            return false;
        }
        try {
            Files.copy(source, target);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot copy the config file " + source, e);
        }
        return true;
    }
}
