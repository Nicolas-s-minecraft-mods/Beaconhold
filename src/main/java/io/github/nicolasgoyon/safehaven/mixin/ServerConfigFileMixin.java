package io.github.nicolasgoyon.safehaven.mixin;

import io.github.nicolasgoyon.safehaven.registry.LegacyIds;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Copies the server config file of a world folder ({@code serverconfig}) with the id of {@link LegacyIds} before the
 * server loads the server configs.
 */
// Mixin calls this method.
@SuppressWarnings({"UnusedMethod", "UnusedVariable"})
@Mixin(MinecraftServer.class)
public abstract class ServerConfigFileMixin {
    private static final LevelResource SERVER_CONFIG = new LevelResource("serverconfig");

    @Inject(method = "runServer", at = @At("HEAD"))
    private void safehaven$copyServerConfig(CallbackInfo info) {
        MinecraftServer server = (MinecraftServer) (Object) this;
        LegacyIds.copyConfigFile(server.getWorldPath(SERVER_CONFIG), "server");
    }
}
