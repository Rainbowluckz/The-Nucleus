package modularfoundry;

import arc.graphics.Color;
import mindustry.mod.Mod;
import mindustry.type.Item;
import modularfoundry.blocks.InternalLinkBlock;
import modularfoundry.blocks.OpticalEngraver;
import modularfoundry.blocks.ProcessorEtching;

/** Standalone Modular Foundry mod. No external mod or runtime library is required. */
public class ModularFoundry extends Mod {
    public static Item processorPart;
    public static Item processorMultiPart;

    public static ProcessorEtching processorEtching;
    public static OpticalEngraver opticalEngraver;
    public static InternalLinkBlock internalLink;

    @Override
    public void loadContent() {
        processorPart = new Item("processor-part", Color.valueOf("91b8d8"));
        processorPart.localizedName = "Processor Part";
        processorPart.description = "Internal virtual resource stored in the Modular Foundry production chain.";
        processorPart.hidden = true;

        processorMultiPart = new Item("processor-multi-part", Color.valueOf("d4a6e8"));
        processorMultiPart.localizedName = "Processor Multi Part";
        processorMultiPart.description = "Internal virtual resource produced by Optical Engravers.";
        processorMultiPart.hidden = true;

        // Register the hidden 2x2 structure pieces before the controller creates them.
        internalLink = new InternalLinkBlock();
        processorEtching = new ProcessorEtching();
        opticalEngraver = new OpticalEngraver();
    }
}
