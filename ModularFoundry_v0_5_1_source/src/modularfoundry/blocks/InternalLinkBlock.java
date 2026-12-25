package modularfoundry.blocks;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.content.Items;
import mindustry.gen.Building;
import mindustry.gen.Teamc;
import mindustry.type.Item;
import mindustry.world.Block;
import mindustry.world.meta.BuildVisibility;

/**
 * Hidden 2x2 structural member of the core. Its exposed perimeter edges are also
 * the core's integrated item interface: Scrap is forwarded inward and Surge Alloy
 * is buffered here for ordinary conveyor output. No separate port blocks exist.
 */
public class InternalLinkBlock extends Block {
    private static final Color base = Color.valueOf("3b4a58");
    private static final Color edge = Color.valueOf("526b7d");

    public InternalLinkBlock() {
        super("mf-internal-link");
        localizedName = "Internal Link";
        description = "Hidden 2x2 core link with integrated item transfer along the machine perimeter.";
        buildVisibility = BuildVisibility.hidden;
        size = 2;
        health = 1;
        solid = true;
        destructible = true;
        breakable = true;
        update = true;
        hasItems = true;
        acceptsItems = true;
        itemCapacity = 4;
        hasLiquids = false;
        hasPower = false;
        drawDynamic = true;
        buildType = InternalLinkBuild::new;
    }

    public static class InternalLinkBuild extends Building {
        public int controllerPos = -1;
        private boolean removingFromCore = false;

        public void bindController(int position) {
            controllerPos = position;
        }

        private ProcessorEtching.ProcessorEtchingBuild controller() {
            ProcessorEtching.ProcessorEtchingBuild controller = MultiblockAccess.controller(controllerPos);
            if (controller == null || controller.team != team || !controller.coreTilesIntact()) return null;
            return controller;
        }

        @Override
        public boolean acceptItem(Building source, Item item) {
            ProcessorEtching.ProcessorEtchingBuild core = controller();
            return item == Items.scrap && core != null && core.canReceiveScrap(item);
        }

        @Override
        public int getMaximumAccepted(Item item) {
            ProcessorEtching.ProcessorEtchingBuild core = controller();
            return item == Items.scrap && core != null ? core.scrapSpace() : 0;
        }

        @Override
        public int acceptStack(Item item, int amount, Teamc source) {
            ProcessorEtching.ProcessorEtchingBuild core = controller();
            if (item != Items.scrap || core == null || (source != null && source.team() != team)) return 0;
            return Math.min(amount, core.scrapSpace());
        }

        @Override
        public void handleItem(Building source, Item item) {
            ProcessorEtching.ProcessorEtchingBuild core = controller();
            if (item == Items.scrap && core != null) core.receiveScrap(item);
        }

        @Override
        public void handleStack(Item item, int amount, Teamc source) {
            ProcessorEtching.ProcessorEtchingBuild core = controller();
            if (item != Items.scrap || core == null || (source != null && source.team() != team)) return;
            for (int i = 0; i < amount && core.receiveScrap(item); i++) {
                // Forward each accepted item into the controller's own inventory.
            }
        }

        @Override
        public void updateTile() {
            ProcessorEtching.ProcessorEtchingBuild core = controller();
            if (core == null) return;

            // Keep a small output buffer on the perimeter link, then use vanilla dump
            // behavior so adjacent conveyors/router blocks collect the Surge Alloy.
            if (items.get(Items.surgeAlloy) < block.itemCapacity) {
                core.offerSurgeAlloy(this);
            }
            dump(Items.surgeAlloy);
        }

        @Override
        public void draw() {
            float width = block.size * Vars.tilesize;
            Draw.color(base);
            Fill.rect(x, y, width, width);
            Draw.color(edge);
            Lines.square(x, y, width / 2f - 1f);
            Lines.square(x, y, width / 4f);
            Draw.reset();
        }

        @Override
        public void onRemoved() {
            if (!removingFromCore) {
                ProcessorEtching.ProcessorEtchingBuild controller = MultiblockAccess.controller(controllerPos);
                if (controller != null) controller.collapseCore(this);
            }
            super.onRemoved();
        }

        /** Marks removals initiated by the controller's own teardown. */
        public void markRemovingFromCore() {
            removingFromCore = true;
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.i(controllerPos);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            controllerPos = read.i();
            removingFromCore = false;
        }
    }
}
