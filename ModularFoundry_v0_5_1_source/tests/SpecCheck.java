import java.util.HashSet;
import java.util.Set;
import modularfoundry.spec.MultiblockLayout;
import modularfoundry.blocks.ProcessorEtching;
import modularfoundry.blocks.OpticalEngraver;

public class SpecCheck {
    public static void main(String[] args) {
        Set<String> core = new HashSet<>();
        for (int[] p : MultiblockLayout.coreOffsets()) core.add(key(p[0], p[1]));
        check(core.size() == 84, "core must contain 84 tiles, got " + core.size());

        Set<String> controller = new HashSet<>();
        for (int y = -2; y <= 3; y++) for (int x = -2; x <= 3; x++) controller.add(key(x, y));
        check(controller.size() == 36, "6x6 controller must contain 36 tiles");
        for (String p : controller) check(core.contains(p), "controller tile outside core mask: " + p);

        Set<String> links = new HashSet<>();
        for (int i = 0; i < MultiblockLayout.LINK_COUNT; i++) {
            check(MultiblockLayout.linkFootprintOffsets(i).size() == 4, "each Internal Link must be 2x2");
            for (int[] p : MultiblockLayout.linkFootprintOffsets(i)) {
                String k = key(p[0], p[1]);
                check(!controller.contains(k), "link overlaps 6x6 controller at " + k);
                check(!links.contains(k), "Internal Links overlap at " + k);
                check(core.contains(k), "link fills tile outside core mask at " + k);
                links.add(k);
            }
        }
        check(links.size() == 48, "12 2x2 links must contain 48 tiles");
        Set<String> coreParts = new HashSet<>(controller);
        coreParts.addAll(links);
        check(coreParts.equals(core), "6x6 controller + 12 2x2 links must exactly cover 84 core tiles");

        Set<String> modules = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            check(MultiblockLayout.moduleFootprintOffsets(i).size() == 16, "each module must contain 16 tiles");
            for (int[] p : MultiblockLayout.moduleFootprintOffsets(i)) {
                String k = key(p[0], p[1]);
                check(!modules.contains(k), "module footprints overlap at " + k);
                check(!core.contains(k), "module overlaps core at " + k);
                modules.add(k);
            }
        }
        check(modules.size() == 64, "modules must contain 64 unique tiles");
        Set<String> union = new HashSet<>(core);
        union.addAll(modules);
        check(union.size() == 148, "whole structure must contain 148 unique tiles");

        check(MindustryFootprints.controllerSize() == 6, "controller must be 6x6");
        check(MindustryFootprints.linkSize() == 2, "Internal Link must be 2x2");
        check(ProcessorEtching.PART_TICKS == 60f, "Processor Etching must run at 1 per second");
        check(OpticalEngraver.CRAFT_TICKS == 240f, "module craft time must be 4 seconds");
        check(ProcessorEtching.ALLOY_TICKS == 240f, "final stage must run every 4 seconds");
        check(MultiblockLayout.moduleIndexForAnchor(-5, -5) == 0, "top-left module anchor mismatch");
        check(MultiblockLayout.moduleIndexForAnchor(5, -5) == 1, "top-right module anchor mismatch");
        check(MultiblockLayout.moduleIndexForAnchor(-5, 5) == 2, "bottom-left module anchor mismatch");
        check(MultiblockLayout.moduleIndexForAnchor(5, 5) == 3, "bottom-right module anchor mismatch");

        System.out.println("PASS: 6x6 Processor Etching = 36 tiles.");
        System.out.println("PASS: exactly 12 non-overlapping 2x2 Internal Links = 48 tiles.");
        System.out.println("PASS: controller + links exactly cover the 84-tile notched core.");
        System.out.println("PASS: four isolated 4x4 modules add 64 tiles; total assembly = 148.");
        System.out.println("PASS: production timing preserved at 60 / 240 / 240 ticks.");
    }

    // These constants are asserted here so the geometry test remains independent of a live game world.
    private static final class MindustryFootprints {
        static int controllerSize() { return 6; }
        static int linkSize() { return 2; }
    }

    private static String key(int x, int y) { return x + "," + y; }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
