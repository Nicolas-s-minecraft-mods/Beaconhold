package io.github.nicolasgoyon.safehaven.client.dome;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DomeShellTest {
    private static final double EPSILON = 1e-6;

    @Test
    void theMeshHasAFixedSmallSize() {
        assertEquals(2304, DomeShell.VERTEX_COUNT);
        assertEquals(DomeShell.SEGMENTS * DomeShell.RINGS * 4, DomeShell.VERTEX_COUNT);
    }

    @Test
    void eachVertexIsOnTheUpperHalfOfTheUnitSphere() {
        float minY = 1.0F;
        float maxY = 0.0F;
        for (int v = 0; v < DomeShell.VERTEX_COUNT; v++) {
            double x = DomeShell.unitX(v);
            double y = DomeShell.unitY(v);
            double z = DomeShell.unitZ(v);
            assertEquals(1.0, Math.sqrt(x * x + y * y + z * z), 1e-5, "Vertex " + v);
            assertTrue(y >= -1e-6, "Vertex " + v + " is under the horizon");
            minY = Math.min(minY, (float) y);
            maxY = Math.max(maxY, (float) y);
        }
        assertEquals(0.0, minY, 1e-6, "The dome touches the horizon");
        assertEquals(1.0, maxY, 1e-6, "The dome has a top");
    }

    @Test
    void theQuadsCloseAroundTheVerticalAxis() {
        int lastSegment = DomeShell.SEGMENTS - 1;
        int lastQuadOfFirstRing = lastSegment * 4;
        assertEquals(DomeShell.unitX(0), DomeShell.unitX(lastQuadOfFirstRing + 1), EPSILON);
        assertEquals(DomeShell.unitZ(0), DomeShell.unitZ(lastQuadOfFirstRing + 1), EPSILON);
    }

    @Test
    void theRimIsBrightWhenTheViewIsParallelToTheSurface() {
        assertEquals(1.0, DomeShell.rim(0.0), EPSILON);
        assertEquals(0.0, DomeShell.rim(1.0), EPSILON);
        assertEquals(0.0, DomeShell.rim(-1.0), EPSILON);
        assertEquals(DomeShell.rim(0.3), DomeShell.rim(-0.3), EPSILON);
        assertTrue(DomeShell.rim(0.1) > DomeShell.rim(0.5));
        assertEquals(0.0, DomeShell.rim(1.5), EPSILON);
    }

    @Test
    void theRimIsWhiterThanTheSurface() {
        assertEquals(0.4F, DomeShell.rimColor(0.4F, 0.0), EPSILON);
        assertEquals(0.4F + 0.6F * 0.6F, DomeShell.rimColor(0.4F, 1.0), EPSILON);
        assertEquals(1.0F, DomeShell.rimColor(1.0F, 1.0), EPSILON);
        assertTrue(DomeShell.rimColor(0.4F, 0.5) < DomeShell.rimColor(0.4F, 1.0));
    }

    @Test
    void theAlphaGoesFromTheSurfaceToTheRim() {
        assertEquals(0.04F, DomeShell.alpha(0.0, 4, 70, 1.0), EPSILON);
        assertEquals(0.70F, DomeShell.alpha(1.0, 4, 70, 1.0), EPSILON);
        assertEquals(0.35F, DomeShell.alpha(1.0, 4, 70, 0.5), EPSILON);
        assertEquals(0.0F, DomeShell.alpha(1.0, 4, 70, 0.0), EPSILON);
        assertEquals(1.0F, DomeShell.alpha(1.0, 4, 300, 1.0), EPSILON);
        assertEquals(0.0F, DomeShell.alpha(0.0, -5, 70, 1.0), EPSILON);
    }

    @Test
    void theDomeFadesInSmoothlyWithTheDistanceFromTheEdge() {
        assertEquals(0.0, DomeShell.fade(-30, 24, 128), EPSILON, "Inside the area");
        assertEquals(0.0, DomeShell.fade(24, 24, 128), EPSILON);
        assertEquals(0.5, DomeShell.fade(76, 24, 128), EPSILON);
        assertEquals(1.0, DomeShell.fade(128, 24, 128), EPSILON);
        assertEquals(1.0, DomeShell.fade(1000, 24, 128), EPSILON);
        double previous = 0.0;
        for (int d = 24; d <= 128; d++) {
            double value = DomeShell.fade(d, 24, 128);
            assertTrue(value >= previous, "The fade only goes up");
            assertTrue(value - previous < 0.02, "No pop at " + d);
            previous = value;
        }
        assertEquals(1.0, DomeShell.fade(25, 24, 24), EPSILON, "With no fade length, a step");
    }

    @Test
    void theDomeFadesOutSmoothlyAtTheFarDistanceOfTheClient() {
        assertEquals(1.0, DomeShell.farFade(100, 512), EPSILON);
        assertEquals(1.0, DomeShell.farFade(435, 512), EPSILON);
        assertEquals(0.0, DomeShell.farFade(512, 512), EPSILON);
        assertEquals(0.0, DomeShell.farFade(900, 512), EPSILON);
        assertEquals(0.0, DomeShell.farFade(10, 0), EPSILON, "A far distance of 0 hides the dome");
        double previous = 1.0;
        for (int d = 430; d <= 512; d++) {
            double value = DomeShell.farFade(d, 512);
            assertTrue(value <= previous, "The fade only goes down");
            assertTrue(previous - value < 0.03, "No pop at " + d);
            previous = value;
        }
        assertEquals(0.0, DomeShell.fade(10, 24, 128, 512), EPSILON, "Near the edge");
        assertEquals(1.0, DomeShell.fade(300, 24, 128, 512), EPSILON, "At 300 blocks");
        assertEquals(0.0, DomeShell.fade(600, 24, 128, 512), EPSILON, "Out of the far distance");
    }

    @Test
    void aDomeBehindTheFarPlaneMovesTowardTheCamera() {
        assertEquals(1.0, DomeShell.farScale(400, 512), EPSILON);
        double scale = DomeShell.farScale(1000, 512);
        assertEquals(512 * 0.9 / 1000, scale, EPSILON);
        assertTrue(1000 * scale < 512);
    }

    @Test
    void theSelectionKeepsTheNearestItemsInOrder() {
        double[] distances = {50, 10, 70, 30, 20, 90, 5};
        int[] selected = new int[3];
        double[] selectedDistances = new double[3];
        assertEquals(3, DomeShell.selectNearest(distances, distances.length, selected, selectedDistances));
        assertArrayEquals(new int[] {6, 1, 4}, selected);
        assertArrayEquals(new double[] {5, 10, 20}, selectedDistances, EPSILON);
        assertEquals(2, DomeShell.selectNearest(distances, 2, selected, selectedDistances));
        assertEquals(1, selected[0]);
        assertEquals(0, DomeShell.selectNearest(distances, 7, new int[0], new double[0]));
    }
}
