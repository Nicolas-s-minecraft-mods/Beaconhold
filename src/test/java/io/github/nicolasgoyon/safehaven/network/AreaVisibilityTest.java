package io.github.nicolasgoyon.safehaven.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.nicolasgoyon.safehaven.client.dome.DomeGeometry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class AreaVisibilityTest {
    private static final int X = 100;
    private static final int Z = -40;
    private static final int RADIUS = 47;
    private static final int FAR = AreaVisibility.DEFAULT_FAR_DISTANCE;

    /** The X coordinate of a player at a distance from the center of the beacon block, on the same Z line. */
    private static double at(double distance) {
        return X + 0.5 + distance;
    }

    @Test
    void sendDistanceCoversTheFarDistanceAndAMargin() {
        assertEquals(512, AreaVisibility.DEFAULT_FAR_DISTANCE);
        assertEquals(FAR + AreaVisibility.SEND_MARGIN, AreaVisibility.sendDistance(FAR));
        assertTrue(AreaVisibility.SEND_MARGIN >= 35.0 * AreaVisibility.CHECK_INTERVAL / 20.0);
    }

    @Test
    void sendDistanceAlwaysCoversTheVeilAndHasAMaximum() {
        assertEquals(DomeGeometry.MAX_DISTANCE + AreaVisibility.SEND_MARGIN, AreaVisibility.sendDistance(0));
        assertEquals(
                AreaVisibility.MAX_FAR_DISTANCE + AreaVisibility.SEND_MARGIN, AreaVisibility.sendDistance(100_000));
    }

    @Test
    void anAreaIsNearWhenItsEdgeIsNear() {
        double limit = AreaVisibility.sendDistance(FAR);
        assertTrue(AreaVisibility.isNear(X, Z, RADIUS, at(0), Z + 0.5, FAR), "At the beacon");
        assertTrue(AreaVisibility.isNear(X, Z, RADIUS, at(RADIUS), Z + 0.5, FAR), "On the edge");
        assertTrue(AreaVisibility.isNear(X, Z, RADIUS, at(300), Z + 0.5, FAR), "At 300 blocks");
        assertTrue(AreaVisibility.isNear(X, Z, RADIUS, at(RADIUS + limit), Z + 0.5, FAR), "At the limit");
        assertFalse(AreaVisibility.isNear(X, Z, RADIUS, at(RADIUS + limit + 1), Z + 0.5, FAR), "Out of the limit");
        assertFalse(
                AreaVisibility.isNear(X, Z, RADIUS, X + 0.5, Z + 0.5 - RADIUS - limit - 1, FAR), "On the Z axis");
    }

    @Test
    void theOptionChangesTheDistance() {
        assertTrue(AreaVisibility.isNear(X, Z, RADIUS, at(RADIUS + 1000), Z + 0.5, 2048));
        assertFalse(AreaVisibility.isNear(X, Z, RADIUS, at(RADIUS + 1000), Z + 0.5, FAR));
    }

    @Test
    void theCenterOfAVeryLargeAreaIsFarFromItsEdge() {
        int radius = (int) AreaVisibility.sendDistance(FAR) + 10;
        assertFalse(AreaVisibility.isNear(X, Z, radius, at(0), Z + 0.5, FAR));
        assertTrue(AreaVisibility.isNear(X, Z, radius, at(10), Z + 0.5, FAR));
    }

    @Test
    void eachPlayerGetsTheAreasNearHim() {
        AreaSyncPayload.Area west = new AreaSyncPayload.Area(new BlockPos(-1000, 70, 0), 20);
        AreaSyncPayload.Area center = new AreaSyncPayload.Area(new BlockPos(0, 70, 0), 75);
        AreaSyncPayload.Area east = new AreaSyncPayload.Area(new BlockPos(1000, 70, 0), 38);
        List<AreaSyncPayload.Area> all = List.of(west, center, east);
        assertEquals(List.of(center), AreaVisibility.select(all, 0, 0, FAR), "A player at the center");
        assertEquals(List.of(center), AreaVisibility.select(all, 0, 300, FAR), "A player at 300 blocks");
        assertEquals(List.of(west, center), AreaVisibility.select(all, -500, 0, FAR), "A player between");
        assertEquals(List.of(east), AreaVisibility.select(all, 1600, 0, FAR), "A player in the east");
        assertEquals(List.of(), AreaVisibility.select(all, 0, 3000, FAR), "A player far from all areas");
        assertEquals(all, AreaVisibility.select(all, 0, 0, 2048), "A large far distance");
    }

    @Test
    void theListHasAMaximumSize() {
        List<AreaSyncPayload.Area> all = new ArrayList<>();
        for (int i = 0; i < AreaSyncPayload.MAX_AREAS + 10; i++) {
            all.add(new AreaSyncPayload.Area(new BlockPos(i % 64, 70, i / 64), 20));
        }
        assertEquals(AreaSyncPayload.MAX_AREAS, AreaVisibility.select(all, 0, 0, FAR).size());
    }
}
