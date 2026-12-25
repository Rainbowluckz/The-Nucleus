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
import mindustry.type.Item;
import mindustry.type.ItemStack;
import mindustry.world.Block;
import mindustry.world.Tile;
import modularfoundry.ModularFoundry;
import modularfoundry.spec.MultiblockLayout;

/** Real 6x6 controller. Its only structural children are twelve hidden 2x2 links. */
public class ProcessorEtching extends Block {
    public static final int PART_CAPACITY = 40;
    public static final int MULTI_PART_CAPACITY = 40;
    public static final float PART_TICKS = 60f;       // Consume 1 Scrap and make 1 Processor Part per second.
    public static final float ALLOY_TICKS = 240f;     // 4 Processor Multi Parts -> 1 Surge Alloy per 4 seconds.

    private static final Color core = Color.valueOf("4c6272");
    private static final Color coreEdge = Color.valueOf("9ab5c6");

    public ProcessorEtching() {
        super("processor-etching");
        localizedName = "Processor Etching";
        description = "6x6 core of a modular production structure with twelve hidden 2x2 Internal Links.";
        category = Category.crafting;
        requirements(Category.crafting, ItemStack.with(Items.copper, 1));
        size = 6;
        health = 1;
        hasItems = true;
        acceptsItems = true;
        itemCapacity = 40;
        update = true;
        solid = true;
        destructible = true;
        breakable = true;
        hasLiquids = false;
        hasPower = false;
        drawDynamic = true;
        sync = true;
        buildType = ProcessorEtchingBuild::new;
    }

    @Override
    public boolean canPlaceOn(Tile tile, Team team, int rotation) {
        if (tile == null || Vars.world == null || !super.canPlaceOn(tile, team, rotation)) return false;
        int ax = tile.x;
        int ay = tile.y;

        // The 84-tile core must be empty. The four module footprints may either be
        // empty (modules placed later) or contain the exact 4x4 Optical Engraver
        // already positioned at its matching anchor (modules placed first).
        for (int[] offset : MultiblockLayout.coreOffsets()) {
            if (!MultiblockAccess.clearTile(ax + offset[0], ay + offset[1])) return false;
        }
        for (int i = 0; i < MultiblockLayout.MODULE_COUNT; i++) {
            int mx = ax + MultiblockLayout.moduleAnchorX(i);
            int my = ay + MultiblockLayout.moduleAnchorY(i);
            Building existing = Vars.world.build(mx, my);
            boolean moduleAlreadyBuilt = existing instanceof OpticalEngraver.OpticalEngraverBuild
                && existing.tileX() == mx && existing.tileY() == my && existing.team == team;
            if (moduleAlreadyBuilt) {
                OpticalEngraver.OpticalEngraverBuild module = (OpticalEngraver.OpticalEngraverBuild) existing;
                if (module.controllerPos >= 0 && MultiblockAccess.controller(module.controllerPos) != null) return false;
                for (int[] offset : MultiblockLayout.moduleFootprintOffsets(i)) {
                    if (Vars.world.build(ax + offset[0], ay + offset[1]) != module) return false;
                }
            } else {
                for (int[] offset : MultiblockLayout.moduleFootprintOffsets(i)) {
                    if (!MultiblockAccess.clearTile(ax + offset[0], ay + offset[1])) return false;
                }
            }
        }
        return true;
    }

    public static class ProcessorEtchingBuild extends Building {
        private int processorParts;
        private int processorMultiParts;
        private int reservedMultiParts;
        private float etchingProgress;
        private float finalProgress;
        private boolean tearingDown;

        @Override
        public void placed() {
            super.placed();
            buildInternalLinks();
            bindPrebuiltModules();
        }

        private void bindPrebuiltModules() {
            for (int i = 0; i < MultiblockLayout.MODULE_COUNT; i++) {
                int mx = tileX() + MultiblockLayout.moduleAnchorX(i);
                int my = tileY() + MultiblockLayout.moduleAnchorY(i);
                Building building = Vars.world.build(mx, my);
                if (building instanceof OpticalEngraver.OpticalEngraverBuild
                    && building.tileX() == mx && building.tileY() == my && building.team == team) {
                    ((OpticalEngraver.OpticalEngraverBuild) building).bindController(pos(), i);
                }
            }
        }

        private void buildInternalLinks() {
            for (int i = 0; i < MultiblockLayout.LINK_COUNT; i++) {
                int lx = tileX() + MultiblockLayout.linkAnchorX(i);
                int ly = tileY() + MultiblockLayout.linkAnchorY(i);
                Tile target = Vars.world.tile(lx, ly);
                if (target == null || target.build != null) {
                    collapseCore(this);
                    return;
                }
                target.setBlock(ModularFoundry.internalLink, team, 0);
                if (!(target.build instanceof InternalLinkBlock.InternalLinkBuild)) {
                    collapseCore(this);
                    return;
                }
                ((InternalLinkBlock.InternalLinkBuild) target.build).bindController(pos());
            }
        }

        @Override
        public boolean acceptItem(Building source, Item item) {
            return canReceiveScrap(item);
        }

        public boolean canReceiveScrap(Item item) {
            return item == Items.scrap && items != null && items.get(Items.scrap) < block.itemCapacity;
        }

        public int scrapSpace() {
            return items == null ? 0 : Math.max(0, block.itemCapacity - items.get(Items.scrap));
        }

        public boolean receiveScrap(Item item) {
            if (!canReceiveScrap(item)) return false;
            items.add(Items.scrap, 1);
            noSleep();
            return true;
        }

        /** Move one finished alloy into a perimeter link's tiny output buffer. */
        public boolean offerSurgeAlloy(InternalLinkBlock.InternalLinkBuild link) {
            if (link == null || items == null || items.get(Items.surgeAlloy) <= 0
                || link.items == null || link.items.get(Items.surgeAlloy) >= link.block.itemCapacity) return false;
            items.remove(Items.surgeAlloy, 1);
            link.items.add(Items.surgeAlloy, 1);
            return true;
        }

        @Override
        public int getMaximumAccepted(Item item) {
            return item == Items.scrap ? block.itemCapacity : 0;
        }

        @Override
        public void updateTile() {
            if (tearingDown || Vars.world == null || !coreTilesIntact()) return;

            float dt = delta();

            // The main 6x6 controller receives Scrap naturally; no separate input block exists.
            boolean canEtch = processorParts < PART_CAPACITY && items != null && items.get(Items.scrap) > 0;
            if (canEtch) {
                etchingProgress += dt;
                while (etchingProgress >= PART_TICKS && items.get(Items.scrap) > 0 && processorParts < PART_CAPACITY) {
                    etchingProgress -= PART_TICKS;
                    items.remove(Items.scrap, 1);
                    processorParts++;
                }
            } else {
                etchingProgress = Math.min(etchingProgress, PART_TICKS);
            }

            // The final recipe is internal: 4 Multi Parts -> 1 ordinary Surge Alloy.
            if (processorMultiParts >= 4 && items.get(Items.surgeAlloy) < block.itemCapacity) {
                finalProgress += dt;
                while (finalProgress >= ALLOY_TICKS && processorMultiParts >= 4
                    && items.get(Items.surgeAlloy) < block.itemCapacity) {
                    finalProgress -= ALLOY_TICKS;
                    processorMultiParts -= 4;
                    items.add(Items.surgeAlloy, 1);
                }
            } else {
                finalProgress = Math.min(finalProgress, ALLOY_TICKS);
            }

            // Output is handed to one of the twelve perimeter Internal Links.
            // Those links are part of the core itself and expose the natural conveyor edges.
        }

        public boolean coreTilesIntact() {
            if (Vars.world == null || tile == null || tile.block() != ModularFoundry.processorEtching) return false;
            for (int i = 0; i < MultiblockLayout.LINK_COUNT; i++) {
                int lx = tileX() + MultiblockLayout.linkAnchorX(i);
                int ly = tileY() + MultiblockLayout.linkAnchorY(i);
                Building part = Vars.world.build(lx, ly);
                if (!(part instanceof InternalLinkBlock.InternalLinkBuild)
                    || ((InternalLinkBlock.InternalLinkBuild) part).controllerPos != pos()
                    || part.team != team) return false;
            }
            return true;
        }

        public boolean canAcceptModule(int moduleIndex) {
            if (moduleIndex < 0 || moduleIndex >= MultiblockLayout.MODULE_COUNT || tearingDown || Vars.world == null) return false;
            int mx = tileX() + MultiblockLayout.moduleAnchorX(moduleIndex);
            int my = tileY() + MultiblockLayout.moduleAnchorY(moduleIndex);
            Building atAnchor = Vars.world.build(mx, my);
            return atAnchor == null;
        }

        public boolean hasModule(int moduleIndex, Building expected) {
            if (moduleIndex < 0 || moduleIndex >= MultiblockLayout.MODULE_COUNT || Vars.world == null) return false;
            int mx = tileX() + MultiblockLayout.moduleAnchorX(moduleIndex);
            int my = tileY() + MultiblockLayout.moduleAnchorY(moduleIndex);
            return Vars.world.build(mx, my) == expected;
        }

        public boolean reserveMultiPartOutput() {
            if (processorMultiParts + reservedMultiParts >= MULTI_PART_CAPACITY) return false;
            reservedMultiParts++;
            return true;
        }

        public void cancelMultiPartReservation() {
            if (reservedMultiParts > 0) reservedMultiParts--;
        }

        public boolean completeReservedMultiPart() {
            if (reservedMultiParts <= 0) return false;
            reservedMultiParts--;
            if (processorMultiParts >= MULTI_PART_CAPACITY) return false;
            processorMultiParts++;
            return true;
        }

        public boolean consumeProcessorPart() {
            if (processorParts <= 0) return false;
            processorParts--;
            return true;
        }

        public int getProcessorParts() {
            return processorParts;
        }

        public int getProcessorMultiParts() {
            return processorMultiParts;
        }

        public int getReservedMultiParts() {
            return reservedMultiParts;
        }

        public int getConnectedModuleCount() {
            if (Vars.world == null) return 0;
            int count = 0;
            for (int i = 0; i < MultiblockLayout.MODULE_COUNT; i++) {
                int mx = tileX() + MultiblockLayout.moduleAnchorX(i);
                int my = tileY() + MultiblockLayout.moduleAnchorY(i);
                Building building = Vars.world.build(mx, my);
                if (building instanceof OpticalEngraver.OpticalEngraverBuild) {
                    OpticalEngraver.OpticalEngraverBuild module = (OpticalEngraver.OpticalEngraverBuild) building;
                    if (module.controllerPos == pos() && module.moduleIndex == i && module.team == team) count++;
                }
            }
            return count;
        }

        /**
         * Core-only teardown. It removes the controller and its twelve Internal Links,
         * never Optical Engravers and never any unrelated neighboring block.
         */
        public void collapseCore(Building source) {
            if (tearingDown || Vars.world == null) return;
            tearingDown = true;

            for (int i = 0; i < MultiblockLayout.LINK_COUNT; i++) {
                int lx = tileX() + MultiblockLayout.linkAnchorX(i);
                int ly = tileY() + MultiblockLayout.linkAnchorY(i);
                Tile linkTile = Vars.world.tile(lx, ly);
                if (linkTile != null && linkTile.build instanceof InternalLinkBlock.InternalLinkBuild) {
                    InternalLinkBlock.InternalLinkBuild link = (InternalLinkBlock.InternalLinkBuild) linkTile.build;
                    if (link.controllerPos == pos() && link != source) {
                        link.markRemovingFromCore();
                        linkTile.remove();
                    }
                }
            }

            if (this != source && tile != null) tile.remove();
        }

        @Override
        public void draw() {
            float width = block.size * Vars.tilesize;
            Draw.color(core);
            Fill.rect(x, y, width, width);
            Draw.color(coreEdge);
            Lines.square(x, y, width / 2f - 1f);
            Lines.square(x, y, width / 3f);
            Fill.square(x, y, 3f);
            Draw.reset();
        }

        @Override
        public void display(Table table) {
            super.display(table);
            table.add("Core: " + (coreTilesIntact() ? "12 / 12 Internal Links" : "damaged")).row();
            table.add("Scrap buffer: " + items.get(Items.scrap) + " / " + block.itemCapacity).row();
            table.add("Processor Part: " + processorParts + " / " + PART_CAPACITY).row();
            table.add("Processor Multi Part: " + processorMultiParts + " / " + MULTI_PART_CAPACITY).row();
            table.add("Reserved module outputs: " + reservedMultiParts).row();
            table.add("Optical Engravers: " + getConnectedModuleCount() + " / 4").row();
            table.add("Surge Alloy buffer: " + items.get(Items.surgeAlloy) + " / " + block.itemCapacity).row();
            table.add("Processor Etching: " + Math.min(100, (int) (etchingProgress / PART_TICKS * 100f)) + "%").row();
            table.add("Final stage: " + Math.min(100, (int) (finalProgress / ALLOY_TICKS * 100f)) + "%").row();
        }

        @Override
        public void onRemoved() {
            // Destroying the root takes down only its own hidden 2x2 links.
            // Optical Engravers intentionally remain untouched and become unlinked.
            if (!tearingDown) collapseCore(this);
            super.onRemoved();
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.i(processorParts);
            write.i(processorMultiParts);
            write.f(etchingProgress);
            write.f(finalProgress);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            processorParts = read.i();
            processorMultiParts = read.i();
            reservedMultiParts = 0; // Module reservations are rebuilt from their saved progress.
            etchingProgress = read.f();
            finalProgress = read.f();
            tearingDown = false;
        }
    }
}
