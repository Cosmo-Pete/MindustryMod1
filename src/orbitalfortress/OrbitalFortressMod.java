package orbitalfortress;

import arc.util.*;
import mindustry.mod.*;
import orbitalfortress.content.*;
import orbitalfortress.ui.*;

public class OrbitalFortressMod extends Mod{

    @Override
    public void loadContent(){
        Log.info("[Orbital Rail-Fortress] Loading content.");
        OFSounds.load();
        OFStatusEffects.load();
        OFUnitTypes.load();
        OFBlocks.load();
        OFBlocks.loadTechTree();
    }

    @Override
    public void init(){
        OFControls.init();
        OFSandboxMenu.init();
    }
}
