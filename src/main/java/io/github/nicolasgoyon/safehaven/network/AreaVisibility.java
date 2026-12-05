package io.github.nicolasgoyon.safehaven.network;

import io.github.nicolasgoyon.safehaven.client.dome.DomeGeometry;
import java.util.ArrayList;
import java.util.List;

/**
 * The rule that tells which areas the server sends to a player. The server sends the areas whose edge is near the
 * player: the server option {@code dome.farDistance} gives the distance. Thus the client shows the hemisphere domes of
 * far beacons, out of its render distance. This class uses no class of the game, except the data of the payload.
 */
public final class AreaVisibility {
    /** The interval in ticks between two checks of the areas near each player. */
    public static final int CHECK_INTERVAL = 20;

    /**
     * The additional distance in blocks for the movement of the player between two checks. A player that flies with
     * elytra goes about 35 blocks in one second.
     */
    public static final double SEND_MARGIN = 64.0;

    /** The default value of the option {@code dome.farDistance}, in blocks. */
    public static final int DEFAULT_FAR_DISTANCE = 512;

    /** The minimum value of the server option {@code dome.farDistance}: the distance of the veil. */
    public static final int MIN_FAR_DISTANCE = (int) DomeGeometry.MAX_DISTANCE;

    /** The maximum value of the option {@code dome.farDistance}, in blocks. */
    public static final int MAX_FAR_DISTANCE = 2048;

    private AreaVisibility() {
    }

    /**
     * Gives the maximum horizontal distance between the player and the edge of an area that the server sends.
     *
     * @param farDistance the value of the server option {@code dome.farDistance}
     * @return the distance in blocks: the far distance, from {@link #MIN_FAR_DISTANCE} to {@link #MAX_FAR_DISTANCE},
     *     and the margin {@link #SEND_MARGIN}
     */
    public static double sendDistance(int farDistance) {
        return Math.max(MIN_FAR_DISTANCE, Math.min(MAX_FAR_DISTANCE, farDistance)) + SEND_MARGIN;
    }

    /**
     * Tells if the edge of an area is near a player.
     *
     * @param centerX the X coordinate of the beacon block
     * @param centerZ the Z coordinate of the beacon block
     * @param radius the radius of the area in blocks
     * @param playerX the X coordinate of the player
     * @param playerZ the Z coordinate of the player
     * @param farDistance the value of the server option {@code dome.farDistance}
     * @return true if the horizontal distance between the player and the edge is {@link #sendDistance(int)} or less
     */
    public static boolean isNear(
            int centerX, int centerZ, int radius, double playerX, double playerZ, int farDistance) {
        double dx = playerX - (centerX + 0.5);
        double dz = playerZ - (centerZ + 0.5);
        double toEdge = Math.abs(Math.sqrt(dx * dx + dz * dz) - radius);
        return toEdge <= sendDistance(farDistance);
    }

    /**
     * Selects the areas that the server sends to a player.
     *
     * @param areas all the areas of the dimension
     * @param playerX the X coordinate of the player
     * @param playerZ the Z coordinate of the player
     * @param farDistance the value of the server option {@code dome.farDistance}
     * @return the areas whose edge is near the player, in the order of {@code areas}, at most
     *     {@link AreaSyncPayload#MAX_AREAS}. The list cannot change.
     */
    public static List<AreaSyncPayload.Area> select(
            List<AreaSyncPayload.Area> areas, double playerX, double playerZ, int farDistance) {
        List<AreaSyncPayload.Area> result = new ArrayList<>();
        for (AreaSyncPayload.Area area : areas) {
            if (result.size() >= AreaSyncPayload.MAX_AREAS) {
                break;
            }
            if (isNear(area.center().getX(), area.center().getZ(), area.radius(), playerX, playerZ, farDistance)) {
                result.add(area);
            }
        }
        return List.copyOf(result);
    }
}
