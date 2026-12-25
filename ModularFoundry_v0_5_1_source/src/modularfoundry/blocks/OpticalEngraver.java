package modularfoundry.blocks;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.scene.ui.layout.Table;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.content.Items;
import mindustry.game.Team;
import mindustry.gen.Building;
import mindustry.type.Category;
import mindustry.type.ItemStack;
import mindustry.world.Block;
import mindustry.world.Tile;
import modularfoundry.spec.MultiblockLayout;

/** A standalone 4x4 production module. It can never remove or damage the core or a sibling. */
public class OpticalEngraver extends Block {
    public static final float CRAFT_TICKS = 240f; // 4 seconds at 60 ticks/second.
    private static final Color body = Color.valueOf("354c68");
    private static final Color edge = Color.valueOf("8eb5da");

    public OpticalEngraver() {
        super("optical-engraver");
        localizedName = "Optical Engraver";
        description = "A 4x4 module. Consumes 1 Processor Part and makes 1 Processor Multi Part in 4 seconds.";
        category = Category.crafting;
        requirements(Category.crafting, ItemStack.with(Items.copper, 1));
        size = 4;
        health = 400;
        solid = true;
        update = true;
        destructible = true;
        breakable = true;
        hasItems = false;
        hasLiquids = false;
        hasPower = false;
        configurable = false;
        sync = true;
        drawDynamic = true;
        buildType = OpticalEngraverBuild::new;
    }

    @Override
    public boolean canPlaceOn(Tile tile, Team team, int rotation) {
        if (tile == null || Vars.world == null || !super.canPlaceOn(tile, team, rotation)) return false;
        int moduleIndex = -1;
        for (int i = 0; i < MultiblockLayout.MODULE_COUNT; i++) {
            int cx = tile.x - MultiblockLayout.moduleAnchorX(i);
            int cy = tile.y - MultiblockLayout.moduleAnchorY(i);
            Building candidate = Vars.world.build(cx, cy);
            if (candidate instanceof ProcessorEtching.ProcessorEtchingBuild
                && candidate.tileX() == cx && candidate.tileY() == cy && candidate.team == team) {
                ProcessorEtching.ProcessorEtchingBuild controller = (ProcessorEtching.ProcessorEtchingBuild) candidate;
                if (controller.coreTilesIntact() && controller.canAcceptModule(i)) {
                    moduleIndex = i;
                    break;
                }
            }
        }
        if (moduleIndex < 0) return false;

        // A size-4 footprint occupies anchor-1..anchor+2 in v160.7.
        for (int y = -1; y <= 2; y++) {
            for (int x = -1; x <= 2; x++) {
                Tile occupied = Vars.world.tile(tile.x + x, tile.y + y);
                if (occupied == null || occupied.build != null || !occupied.block().isAir()) return false;
            }
        }
        return true;
    }

    public static class OpticalEngraverBuild extends Building {
        public int controllerPos = -1;
        public byte moduleIndex = -1;
        public float progress;
        public boolean hasInput;
        private boolean reservedOutput;

        public void bindController(int position, int index) {
            controllerPos = position;
            moduleIndex = (byte) index;
        }

        private ProcessorEtching.ProcessorEtchingBuild controller() {
            ProcessorEtching.ProcessorEtchingBuild controller = MultiblockAccess.controller(controllerPos);
            if (controller == null || controller.team != team || moduleIndex < 0 || moduleIndex >= 4) return null;
            return controller;
        }

        private boolean tryBindController() {
            if (Vars.world == null) return false;
            for (int i = 0; i < MultiblockLayout.MODULE_COUNT; i++) {
                int cx = tileX() - MultiblockLayout.moduleAnchorX(i);
                int cy = tileY() - MultiblockLayout.moduleAnchorY(i);
                Building candidate = Vars.world.build(cx, cy);
                if (candidate instanceof ProcessorEtching.ProcessorEtchingBuild
                    && candidate.tileX() == cx && candidate.tileY() == cy && candidate.team == team) {
                    ProcessorEtching.ProcessorEtchingBuild controller = (ProcessorEtching.ProcessorEtchingBuild) candidate;
                    if (controller.coreTilesIntact() && (controller.canAcceptModule(i) || controller.hasModule(i, this))) {
                        bindController(controller.pos(), i);
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public void placed() {
            super.placed();
            tryBindController();
        }

        @Override
        public void updateTile() {
            ProcessorEtching.ProcessorEtchingBuild controller = controller();
            if (controller == null) {
                // An orphan module waits in place; it never tears down or edits neighboring blocks.
                controllerPos = -1;
                moduleIndex = -1;
                tryBindController();
                return;
            }
            if (!controller.coreTilesIntact()) return;

            if (!hasInput) {
                if (!controller.reserveMultiPartOutput()) return;
                reservedOutput = true;
                if (!controller.consumeProcessorPart()) {
                    controller.cancelMultiPartReservation();
                    reservedOutput = false;
                    return;
                }
                hasInput = true;
                progress = 0f;
            } else if (!reservedOutput) {
                // Reservations are reconstructed after a save/load.
                if (!controller.reserveMultiPartOutput()) return;
                reservedOutput = true;
            }

            progress += delta();
            if (progress >= CRAFT_TICKS && reservedOutput && controller.completeReservedMultiPart()) {
                progress -= CRAFT_TICKS;
                hasInput = false;
                reservedOutput = false;
                if (progress < 0f) progress = 0f;
            }
        }

        @Override
        public void draw() {
            float width = block.size * Vars.tilesize;
            Draw.color(body);
            Fill.rect(x, y, width, width);
            Draw.color(edge);
            Lines.square(x, y, width / 2f - 1f);
            Lines.square(x, y, width / 4f);
            Fill.square(x, y, 3f);
            Draw.reset();
        }

        @Override
        public void display(Table table) {
            super.display(table);
            table.add("Module: " + (moduleIndex < 0 ? "unlinked" : (moduleIndex + 1))).row();
            table.add("Processor Part: " + (hasInput ? "processing" : "waiting")).row();
            table.add("Progress: " + Math.min(100, (int) (progress / CRAFT_TICKS * 100f)) + "%").row();
            table.add("Output reserved: " + (reservedOutput ? "yes" : "no")).row();
        }

        @Override
        public void onRemoved() {
            // Destroy only this module. Cancel its reserved output; do not refund its in-process input.
            ProcessorEtching.ProcessorEtchingBuild controller = controller();
            if (controller != null && reservedOutput) controller.cancelMultiPartReservation();
            hasInput = false;
            reservedOutput = false;
            progress = 0f;
            super.onRemoved();
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.i(controllerPos);
            write.b(moduleIndex);
            write.f(progress);
            write.bool(hasInput);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            controllerPos = read.i();
            moduleIndex = read.b();
            progress = read.f();
            hasInput = read.bool();
            reservedOutput = false;
        }
    }
}
