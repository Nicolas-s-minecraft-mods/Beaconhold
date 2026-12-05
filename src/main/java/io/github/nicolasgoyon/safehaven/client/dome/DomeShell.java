package io.github.nicolasgoyon.safehaven.client.dome;

/**
 * The rules of the hemisphere dome: the visual of an area from far. This class uses no class of the game.
 *
 * <p>The dome is a hemisphere. Its centre is the beacon, and its radius is the radius of the area. The surface is
 * almost transparent. The rim is bright: a vertex gets more light when the view direction is almost parallel to the
 * surface. Thus from far, the player sees a thin arc of light above the area. Near the edge and inside the area, the
 * dome has no light, and the vertical veil and the ring show the edge (see {@link DomeGeometry}).
 *
 * <p>The mesh is a fixed list of quads on a hemisphere of radius 1. The client scales and moves it for each dome.
 */
public final class DomeShell {
    /** The number of segments around the vertical axis. */
    public static final int SEGMENTS = 48;

    /** The number of rings from the horizon to the top. */
    public static final int RINGS = 12;

    /** The number of vertices of the mesh: 4 for each quad. */
    public static final int VERTEX_COUNT = SEGMENTS * RINGS * 4;

    /** The exponent of the rim function. A larger value gives a thinner rim. */
    static final double RIM_POWER = 5.0;

    /** The part of white that the color of the rim gets at the full light of the rim. */
    static final double RIM_WHITE = 0.6;

    /** The default opacity of the surface of the dome, in percent. */
    public static final int DEFAULT_SURFACE_OPACITY = 3;

    /** The default opacity of the rim of the dome, in percent. */
    public static final int DEFAULT_RIM_BRIGHTNESS = 85;

    /** The default horizontal distance in blocks from the edge of the area where the dome starts to fade in. */
    public static final int DEFAULT_FADE_START = 24;

    /** The default horizontal distance in blocks from the edge of the area where the dome has its full light. */
    public static final int DEFAULT_FADE_END = 128;

    /** The maximum number of domes that the client draws in one frame. The client draws the nearest domes. */
    public static final int MAX_DOMES = 16;

    /** The fraction of the far distance of the client where the dome fades out. */
    static final double FAR_FADE_FRACTION = 0.15;

    /** The fraction of the far plane distance that the farthest point of a dome can use. */
    static final double FAR_PLANE_FRACTION = 0.9;

    /**
     * The positions of the vertices on the hemisphere of radius 1: X, Y and Z for each vertex. A position is also the
     * normal of the surface at this vertex. The vertices are in quads: 4 vertices for each quad.
     */
    private static final float[] UNIT = makeMesh();

    private DomeShell() {
    }

    private static float[] makeMesh() {
        float[] mesh = new float[VERTEX_COUNT * 3];
        int i = 0;
        for (int ring = 0; ring < RINGS; ring++) {
            for (int segment = 0; segment < SEGMENTS; segment++) {
                int[][] corners = {{segment, ring}, {segment + 1, ring}, {segment + 1, ring + 1}, {segment, ring + 1}};
                for (int[] corner : corners) {
                    double azimuth = 2.0 * Math.PI * (corner[0] % SEGMENTS) / SEGMENTS;
                    double elevation = 0.5 * Math.PI * corner[1] / RINGS;
                    double horizontal = Math.cos(elevation);
                    mesh[i++] = (float) (horizontal * Math.cos(azimuth));
                    mesh[i++] = (float) Math.sin(elevation);
                    mesh[i++] = (float) (horizontal * Math.sin(azimuth));
                }
            }
        }
        return mesh;
    }

    /**
     * Gives the X coordinate of a vertex of the hemisphere of radius 1.
     *
     * @param vertex the index of the vertex, from 0 to {@link #VERTEX_COUNT} - 1
     * @return the X coordinate, also the X part of the normal
     */
    public static float unitX(int vertex) {
        return UNIT[vertex * 3];
    }

    /**
     * Gives the Y coordinate of a vertex of the hemisphere of radius 1.
     *
     * @param vertex the index of the vertex, from 0 to {@link #VERTEX_COUNT} - 1
     * @return the Y coordinate, from 0 to 1, also the Y part of the normal
     */
    public static float unitY(int vertex) {
        return UNIT[vertex * 3 + 1];
    }

    /**
     * Gives the Z coordinate of a vertex of the hemisphere of radius 1.
     *
     * @param vertex the index of the vertex, from 0 to {@link #VERTEX_COUNT} - 1
     * @return the Z coordinate, also the Z part of the normal
     */
    public static float unitZ(int vertex) {
        return UNIT[vertex * 3 + 2];
    }

    /**
     * Gives the light of the rim at a vertex.
     *
     * @param cosine the cosine of the angle between the view direction and the normal of the surface, from -1 to 1
     * @return 1 when the view direction is parallel to the surface, 0 when it is perpendicular to the surface
     */
    public static double rim(double cosine) {
        double edgeOn = 1.0 - Math.min(1.0, Math.abs(cosine));
        return Math.pow(edgeOn, RIM_POWER);
    }

    /**
     * Gives one part (red, green or blue) of the color of a vertex. The rim is whiter than the surface, so that it shows
     * on a light sky by day.
     *
     * @param channel the part of the color of the option, from 0 to 1
     * @param rim the light of the rim, from {@link #rim(double)}
     * @return a value from {@code channel} to 1
     */
    public static float rimColor(float channel, double rim) {
        return (float) (channel + (1.0 - channel) * RIM_WHITE * Math.max(0.0, Math.min(1.0, rim)));
    }

    /**
     * Gives the opacity of a vertex of the dome.
     *
     * @param rim the light of the rim, from {@link #rim(double)}
     * @param surfacePercent the opacity of the surface, in percent
     * @param rimPercent the opacity of the rim, in percent
     * @param fade the fade of the dome, from {@link #fade(double, int, int)}
     * @return a value from 0 to 1
     */
    public static float alpha(double rim, int surfacePercent, int rimPercent, double fade) {
        double surface = clampPercent(surfacePercent);
        double value = surface + (clampPercent(rimPercent) - surface) * rim;
        return (float) Math.max(0.0, Math.min(1.0, value * fade));
    }

    private static double clampPercent(int percent) {
        return Math.max(0, Math.min(100, percent)) / 100.0;
    }

    /**
     * Gives the fade of the dome with the distance from the player to the edge of the area. The fade is smooth: its
     * slope is 0 at the start and at the end.
     *
     * @param edgeDistance the horizontal distance from the player to the edge, negative inside the area
     * @param start the distance where the dome starts to fade in
     * @param end the distance where the dome has its full light
     * @return 0 at {@code start} and nearer, 1 at {@code end} and farther, a smooth value between
     */
    public static double fade(double edgeDistance, double start, double end) {
        if (edgeDistance <= start) {
            return 0.0;
        }
        if (edgeDistance >= end) {
            return 1.0;
        }
        double t = (edgeDistance - start) / (end - start);
        return t * t * (3.0 - 2.0 * t);
    }

    /**
     * Gives the fade of the dome at the limit of the far distance of the client. The fade is smooth over the last
     * {@link #FAR_FADE_FRACTION} of the distance.
     *
     * @param edgeDistance the horizontal distance from the player to the edge of the area
     * @param farDistance the value of the client option {@code dome.farDistance}
     * @return 1 far from the limit, 0 at the limit and farther, a smooth value between
     */
    public static double farFade(double edgeDistance, int farDistance) {
        if (farDistance <= 0) {
            return 0.0;
        }
        double start = farDistance * (1.0 - FAR_FADE_FRACTION);
        return 1.0 - fade(edgeDistance, start, farDistance);
    }

    /**
     * Gives the full fade of the dome: the fade in near the area and the fade out at the far distance of the client.
     *
     * @param edgeDistance the horizontal distance from the player to the edge, negative inside the area
     * @param start the distance where the dome starts to fade in
     * @param end the distance where the dome has its full light
     * @param farDistance the value of the client option {@code dome.farDistance}
     * @return a value from 0 to 1
     */
    public static double fade(double edgeDistance, int start, int end, int farDistance) {
        return fade(edgeDistance, start, end) * farFade(edgeDistance, farDistance);
    }

    /**
     * Gives the factor that moves a dome toward the camera, so that the dome stays in front of the far plane of the
     * projection. The client multiplies the vector from the camera to each vertex by this factor. Thus the dome keeps
     * its angular size.
     *
     * @param farthest the distance from the camera to the farthest point of the dome
     * @param farPlane the distance of the far plane of the projection
     * @return 1 when the dome is in front of {@link #FAR_PLANE_FRACTION} of the far plane, else a value less than 1
     */
    public static double farScale(double farthest, double farPlane) {
        double limit = farPlane * FAR_PLANE_FRACTION;
        if (farthest <= limit || farthest <= 0.0) {
            return 1.0;
        }
        return limit / farthest;
    }

    /**
     * Selects the nearest items. The method makes no new objects.
     *
     * @param distances the distance of each item
     * @param count the number of items in {@code distances}
     * @param selected the array that gets the indices of the selected items, nearest first. Its length is the maximum
     *     number of items to select.
     * @param selectedDistances an array with the same length as {@code selected}, for the distances
     * @return the number of selected items
     */
    public static int selectNearest(double[] distances, int count, int[] selected, double[] selectedDistances) {
        int size = 0;
        int cap = selected.length;
        if (cap == 0) {
            return 0;
        }
        for (int i = 0; i < count; i++) {
            double distance = distances[i];
            if (size == cap && distance >= selectedDistances[size - 1]) {
                continue;
            }
            int position = size < cap ? size++ : size - 1;
            while (position > 0 && selectedDistances[position - 1] > distance) {
                selected[position] = selected[position - 1];
                selectedDistances[position] = selectedDistances[position - 1];
                position--;
            }
            selected[position] = i;
            selectedDistances[position] = distance;
        }
        return size;
    }
}
