package orbitalfortress.content;

import arc.struct.*;
import mindustry.content.*;
import mindustry.content.TechTree.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.units.*;
import mindustry.world.blocks.units.UnitFactory.*;
import orbitalfortress.world.*;

import static mindustry.type.ItemStack.*;

public class OFBlocks{
    /** 11x11 factory that builds the faction's siege tanks. Sprites: assets/sprites/blocks/orbital-foundry*.png */
    public static Block orbitalFoundry;

    public static void load(){
        orbitalFoundry = new OrbitalFoundry("orbital-foundry"){{
            requirements(Category.units, with(
                Items.silicon, 3000, Items.thorium, 2000, Items.plastanium, 1200,
                Items.surgeAlloy, 1500, Items.phaseFabric, 800
            ));
            size = 11;
            consumePower(40f);
            plans = Seq.with(
                new UnitPlan(OFUnitTypes.solaris, 60f * 60f * 2f, with(
                    Items.silicon, 1200, Items.thorium, 800, Items.plastanium, 600, Items.surgeAlloy, 500
                )),
                new UnitPlan(OFUnitTypes.hyperion, 60f * 60f * 4f, with(
                    Items.silicon, 2500, Items.thorium, 1500, Items.plastanium, 1000, Items.surgeAlloy, 1200, Items.phaseFabric, 600
                ))
            );
        }};
    }

    /** Campaign research: foundry after the Tetrative Reconstructor, then Solaris, then Hyperion. */
    public static void loadTechTree(){
        TechNode parent = Blocks.tetrativeReconstructor.techNode;
        if(parent == null) return;

        TechNode foundry = new TechNode(parent, orbitalFoundry, orbitalFoundry.researchRequirements());
        TechNode solaris = new TechNode(foundry, OFUnitTypes.solaris, with(
            Items.silicon, 12000, Items.thorium, 8000, Items.plastanium, 6000, Items.surgeAlloy, 5000
        ));
        new TechNode(solaris, OFUnitTypes.hyperion, with(
            Items.silicon, 25000, Items.thorium, 15000, Items.plastanium, 10000, Items.surgeAlloy, 12000, Items.phaseFabric, 6000
        ));
    }
}
