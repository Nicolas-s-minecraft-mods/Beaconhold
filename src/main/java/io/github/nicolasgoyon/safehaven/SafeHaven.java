package io.github.nicolasgoyon.safehaven;

import com.mojang.logging.LogUtils;
import io.github.nicolasgoyon.safehaven.api.SafeHavenApi;
import io.github.nicolasgoyon.safehaven.beacon.BeaconOwner;
import io.github.nicolasgoyon.safehaven.beacon.BeaconTracker;
import io.github.nicolasgoyon.safehaven.command.SafeHavenCommand;
import io.github.nicolasgoyon.safehaven.config.SafeHavenConfig;
import io.github.nicolasgoyon.safehaven.config.ServerOptionChanges;
import io.github.nicolasgoyon.safehaven.cost.StockItemHandler;
import io.github.nicolasgoyon.safehaven.function.LoadedChunks;
import io.github.nicolasgoyon.safehaven.function.ModFunctions;
import io.github.nicolasgoyon.safehaven.function.NoHostileSpawns;
import io.github.nicolasgoyon.safehaven.menu.ModMenus;
import io.github.nicolasgoyon.safehaven.network.ModNetwork;
import io.github.nicolasgoyon.safehaven.registry.LegacyIds;
import io.github.nicolasgoyon.safehaven.registry.ModRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

/** The SafeHaven mod: more functions for the beacon, and an API so that other mods add functions to the beacon. */
@Mod(SafeHaven.MOD_ID)
public final class SafeHaven {
    /** The id of the mod. */
    public static final String MOD_ID = SafeHavenApi.MOD_ID;

    public static final Logger LOGGER = LogUtils.getLogger();

    public SafeHaven(IEventBus modEventBus, ModContainer container) {
        LOGGER.debug("{} {} starts", MOD_ID, container.getModInfo().getVersion());
        LegacyIds.copyConfigFile(FMLPaths.CONFIGDIR.get(), "server");
        LegacyIds.copyConfigFile(FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath()), "server");
        container.registerConfig(ModConfig.Type.SERVER, SafeHavenConfig.SERVER_SPEC);
        ServerOptionChanges.register(modEventBus);
        ModRegistries.register(modEventBus);
        ModFunctions.register(modEventBus);
        BeaconTracker.register();
        BeaconOwner.register();
        SafeHavenCommand.register();
        NoHostileSpawns.register();
        LoadedChunks.register(modEventBus);
        ModNetwork.register(modEventBus);
        ModMenus.register(modEventBus);
        StockItemHandler.register(modEventBus);
    }
}
