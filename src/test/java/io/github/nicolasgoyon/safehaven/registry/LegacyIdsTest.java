package io.github.nicolasgoyon.safehaven.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LegacyIdsTest {
    @Test
    void migrateGivesTheIdOfTheMod() {
        assertEquals(
                ResourceLocation.fromNamespaceAndPath("safehaven", "loaded_chunks"),
                LegacyIds.migrate(ResourceLocation.fromNamespaceAndPath("beaconhold", "loaded_chunks")));
    }

    @Test
    void migrateKeepsTheIdsOfOtherMods() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("othermod", "shield");
        assertEquals(id, LegacyIds.migrate(id));
        ResourceLocation own = ResourceLocation.fromNamespaceAndPath("safehaven", "no_hostile_spawns");
        assertEquals(own, LegacyIds.migrate(own));
    }

    @Test
    void savedDataNameGivesTheNameOfTheSavedWorld() {
        assertEquals("beaconhold_beacons", LegacyIds.savedDataName("safehaven_beacons"));
        assertEquals("beaconhold_loaded_chunks", LegacyIds.savedDataName("safehaven_loaded_chunks"));
    }

    @Test
    void savedDataNameRefusesANameOfAnotherMod() {
        assertThrows(IllegalArgumentException.class, () -> LegacyIds.savedDataName("othermod_beacons"));
    }

    @Test
    void copyConfigFileCopiesTheFileOfTheSavedWorld(@TempDir Path folder) throws IOException {
        Files.writeString(folder.resolve("beaconhold-server.toml"), "[chunks]\nmaxLoadedChunks = 12\n");
        assertTrue(LegacyIds.copyConfigFile(folder, "server"));
        assertEquals("[chunks]\nmaxLoadedChunks = 12\n", Files.readString(folder.resolve("safehaven-server.toml")));
        assertTrue(Files.exists(folder.resolve("beaconhold-server.toml")));
    }

    @Test
    void copyConfigFileKeepsAnExistingFile(@TempDir Path folder) throws IOException {
        Files.writeString(folder.resolve("beaconhold-client.toml"), "old");
        Files.writeString(folder.resolve("safehaven-client.toml"), "new");
        assertFalse(LegacyIds.copyConfigFile(folder, "client"));
        assertEquals("new", Files.readString(folder.resolve("safehaven-client.toml")));
    }

    @Test
    void copyConfigFileDoesNothingWithNoFile(@TempDir Path folder) {
        assertFalse(LegacyIds.copyConfigFile(folder, "server"));
        assertFalse(Files.exists(folder.resolve("safehaven-server.toml")));
    }
}
