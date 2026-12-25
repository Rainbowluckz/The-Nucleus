package modularfoundry.spec;

import java.util.ArrayList;
import java.util.List;

/**
 * Modular Foundry geometry, relative to the 6x6 Processor Etching anchor.
 * Mindustry v160.7 uses -(size - 1) / 2 as the multi-block size offset:
 * size 6 => anchor-2..anchor+3; size 2 => anchor..anchor+1;
 * size 4 => anchor-1..anchor+2.
 */
public final class MultiblockLayout {
    public static final int CORE_MIN = -4;
    public static final int CORE_MAX = 5;
    public static final int CORE_SIZE = 10;
    public static final int CONTROLLER_SIZE = 6;
    public static final int LINK_SIZE = 2;
    public static final int LINK_COUNT = 12;
    public static final int MODULE_SIZE = 4;
    public static final int MODULE_COUNT = 4;
    public static final int CORE_TILE_COUNT = 84;
    public static final int MODULE_TILE_COUNT = 16;
    public static final int TOTAL_TILE_COUNT = 148;

    // Anchor positions for the four 4x4 Optical Engravers.
    private static final int[] MODULE_X = {-5, 5, -5, 5};
    private static final int[] MODULE_Y = {-5, -5, 5, 5};

    // Each anchor creates one real 2x2 hidden Internal Link block.
    // First three are top, next three bottom, then left and right edges.
    private static final int[][] LINK_ANCHORS = {
        {-2, -4}, {0, -4}, {2, -4},
        {-2, 4},  {0, 4},  {2, 4},
        {-4, -2}, {-4, 0}, {-4, 2},
        {4, -2},  {4, 0},  {4, 2}
    };

    private MultiblockLayout() { }

    /** True for each occupied tile in the 10x10 core, excluding four 2x2 notches. */
    public static boolean isCoreTile(int x, int y) {
        if (x < CORE_MIN || x > CORE_MAX || y < CORE_MIN || y > CORE_MAX) return false;
        boolean cornerX = x <= -3 || x >= 4;
        boolean cornerY = y <= -3 || y >= 4;
        return !(cornerX && cornerY);
    }

    public static boolean isControllerTile(int x, int y) {
        return x >= -2 && x <= 3 && y >= -2 && y <= 3;
    }

    public static int linkAnchorX(int linkIndex) {
        checkLinkIndex(linkIndex);
        return LINK_ANCHORS[linkIndex][0];
    }

    public static int linkAnchorY(int linkIndex) {
        checkLinkIndex(linkIndex);
        return LINK_ANCHORS[linkIndex][1];
    }

    public static List<int[]> linkAnchors() {
        List<int[]> result = new ArrayList<>(LINK_COUNT);
        for (int[] anchor : LINK_ANCHORS) result.add(new int[]{anchor[0], anchor[1]});
        return result;
    }

    /** All four world-tile offsets occupied by a given 2x2 Internal Link. */
    public static List<int[]> linkFootprintOffsets(int linkIndex) {
        checkLinkIndex(linkIndex);
        int ax = LINK_ANCHORS[linkIndex][0];
        int ay = LINK_ANCHORS[linkIndex][1];
        List<int[]> result = new ArrayList<>(4);
        for (int y = ay; y <= ay + 1; y++) {
            for (int x = ax; x <= ax + 1; x++) result.add(new int[]{x, y});
        }
        return result;
    }

    public static boolean isModuleFootprintTile(int x, int y) {
        for (int i = 0; i < MODULE_COUNT; i++) {
            if (x >= MODULE_X[i] - 1 && x <= MODULE_X[i] + 2
                && y >= MODULE_Y[i] - 1 && y <= MODULE_Y[i] + 2) return true;
        }
        return false;
    }

    public static boolean isOccupied(int x, int y) {
        return isCoreTile(x, y) || isModuleFootprintTile(x, y);
    }

    public static int moduleAnchorX(int moduleIndex) {
        checkModuleIndex(moduleIndex);
        return MODULE_X[moduleIndex];
    }

    public static int moduleAnchorY(int moduleIndex) {
        checkModuleIndex(moduleIndex);
        return MODULE_Y[moduleIndex];
    }

    public static int moduleIndexForAnchor(int dx, int dy) {
        for (int i = 0; i < MODULE_COUNT; i++) {
            if (MODULE_X[i] == dx && MODULE_Y[i] == dy) return i;
        }
        return -1;
    }

    public static List<int[]> coreOffsets() {
        List<int[]> result = new ArrayList<>(CORE_TILE_COUNT);
        for (int y = CORE_MIN; y <= CORE_MAX; y++) {
            for (int x = CORE_MIN; x <= CORE_MAX; x++) {
                if (isCoreTile(x, y)) result.add(new int[]{x, y});
            }
        }
        return result;
    }

    public static List<int[]> moduleFootprintOffsets(int moduleIndex) {
        checkModuleIndex(moduleIndex);
        List<int[]> result = new ArrayList<>(MODULE_TILE_COUNT);
        int ax = MODULE_X[moduleIndex];
        int ay = MODULE_Y[moduleIndex];
        for (int y = ay - 1; y <= ay + 2; y++) {
            for (int x = ax - 1; x <= ax + 2; x++) result.add(new int[]{x, y});
        }
        return result;
    }

    private static void checkLinkIndex(int index) {
        if (index < 0 || index >= LINK_COUNT) throw new IllegalArgumentException("linkIndex must be in [0, 11]");
    }

    private static void checkModuleIndex(int index) {
        if (index < 0 || index >= MODULE_COUNT) throw new IllegalArgumentException("moduleIndex must be in [0, 3]");
    }
}
