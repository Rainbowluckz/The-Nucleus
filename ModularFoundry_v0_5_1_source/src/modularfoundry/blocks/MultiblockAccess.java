package modularfoundry.blocks;

import mindustry.Vars;
import mindustry.gen.Building;

final class MultiblockAccess {
    private MultiblockAccess() { }

    static ProcessorEtching.ProcessorEtchingBuild controller(int controllerPos) {
        if (controllerPos < 0 || Vars.world == null) return null;
        Building building = Vars.world.build(controllerPos);
        if (building instanceof ProcessorEtching.ProcessorEtchingBuild) {
            return (ProcessorEtching.ProcessorEtchingBuild) building;
        }
        return null;
    }

    static boolean clearTile(int x, int y) {
        if (Vars.world == null) return false;
        mindustry.world.Tile tile = Vars.world.tile(x, y);
        return tile != null && tile.build == null && tile.block().isAir();
    }
}
