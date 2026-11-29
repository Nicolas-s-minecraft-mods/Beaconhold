package io.github.nicolasgoyon.safehaven.client;

import io.github.nicolasgoyon.safehaven.SafeHaven;
import io.github.nicolasgoyon.safehaven.client.dome.DomeAreas;
import io.github.nicolasgoyon.safehaven.client.dome.DomeRenderer;
import io.github.nicolasgoyon.safehaven.client.screen.BeaconFunctionScreen;
import io.github.nicolasgoyon.safehaven.client.screen.BeaconScreenButton;
import io.github.nicolasgoyon.safehaven.config.SafeHavenConfig;
import io.github.nicolasgoyon.safehaven.menu.ModMenus;
import io.github.nicolasgoyon.safehaven.registry.LegacyIds;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The client part of the mod: the client options, the screen of the options in the mod list, the energy domes and the
 * function screen of the beacon.
 */
@Mod(value = SafeHaven.MOD_ID, dist = Dist.CLIENT)
public final class SafeHavenClient {
    public SafeHavenClient(IEventBus modEventBus, ModContainer container) {
        LegacyIds.copyConfigFile(FMLPaths.CONFIGDIR.get(), "client");
        container.registerConfig(ModConfig.Type.CLIENT, SafeHavenConfig.CLIENT_SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, DomeRenderer::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, DomeRenderer::onClientTick);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> DomeAreas.clear());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> LowStockWarning.clear());
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class, BeaconScreenButton::onScreenInit);
        modEventBus.addListener(RegisterMenuScreensEvent.class, event -> event.register(
                ModMenus.BEACON_FUNCTIONS.get(), BeaconFunctionScreen::new));
    }
}
