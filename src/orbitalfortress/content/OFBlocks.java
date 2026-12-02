package orbitalfortress.content;

import arc.struct.*;
import mindustry.content.*;
import mindustry.content.TechTree.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.units.UnitFactory.*;
import orbitalfortress.world.*;

import static mindustry.type.ItemStack.*;

public class OFBlocks{
    /** 11x11 factory that builds the faction's siege tanks. Sprites: assets/sprites/blocks/orbital-foundry*.png */
    public static Block orbitalFoundry;
    /** 13x13 dock for the T11 Aurelius. Sprites: assets/sprites/blocks/dreadnought-dock*.png */
    public static Block dreadnoughtDock;
    /** 13x13 aerospace dock that builds the orbital warships. Sprites: assets/sprites/blocks/orbital-shipyard*.png */
    public static Block orbitalShipyard;

    public static void load(){
        orbitalFoundry = new OrbitalFoundry("orbital-foundry"){{
            requirements(Category.units, with(
                Items.silicon, 3000, Items.thorium, 2000, Items.plastanium, 1200,
                Items.surgeAlloy, 1500, Items.phaseFabric, 800
            ));
            size = 11;
            health = 9000;
            armor = 12f;
            consumePower(40f);
            plans = Seq.with(
                new UnitPlan(OFUnitTypes.solaris, 60f * 60f * 2f, with(
                    Items.silicon, 1200, Items.thorium, 800, Items.plastanium, 600, Items.surgeAlloy, 500
                )),
                new UnitPlan(OFUnitTypes.hyperion, 60f * 60f * 4f, with(
                    Items.silicon, 2500, Items.thorium, 1500, Items.plastanium, 1000, Items.surgeAlloy, 1200, Items.phaseFabric, 600
                )),
                new UnitPlan(OFUnitTypes.seraphim, 60f * 60f * 4f, with(
                    Items.silicon, 2400, Items.thorium, 1600, Items.plastanium, 900, Items.surgeAlloy, 1300, Items.phaseFabric, 500
                )),
                new UnitPlan(OFUnitTypes.valkyrie, 60f * 60f * 4f, with(
                    Items.silicon, 2600, Items.thorium, 1400, Items.plastanium, 1100, Items.surgeAlloy, 1100, Items.phaseFabric, 500
                ))
            );
        }};
        loadDock();
        loadShipyard();
    }

    static void loadDock(){
        dreadnoughtDock = new OrbitalFoundry("dreadnought-dock"){{
            requirements(Category.units, with(
                Items.silicon, 6000, Items.thorium, 4000, Items.plastanium, 2500,
                Items.surgeAlloy, 3000, Items.phaseFabric, 2000
            ));
            size = 13;
            health = 16000;
            armor = 16f;
            consumePower(70f);
            plans = Seq.with(
                new UnitPlan(OFUnitTypes.aurelius, 60f * 60f * 8f, with(
                    Items.silicon, 5000, Items.thorium, 3500, Items.plastanium, 2500, Items.surgeAlloy, 3000, Items.phaseFabric, 1500
                ))
            );
        }};
    }

    static void loadShipyard(){
        orbitalShipyard = new OrbitalShipyard("orbital-shipyard"){{
            requirements(Category.units, with(
                Items.silicon, 5500, Items.thorium, 3500, Items.plastanium, 2200,
                Items.surgeAlloy, 2800, Items.phaseFabric, 1800
            ));
            size = 13;
            health = 15000;
            armor = 15f;
            consumePower(65f);
            plans = Seq.with(
                new UnitPlan(OFUnitTypes.aether, 60f * 60f * 4.5f, with(
                    Items.silicon, 2800, Items.thorium, 1800, Items.plastanium, 1400, Items.surgeAlloy, 1300, Items.phaseFabric, 800
                )),
                new UnitPlan(OFUnitTypes.nemesis, 60f * 60f * 4.5f, with(
                    Items.silicon, 2600, Items.thorium, 2000, Items.plastanium, 1100, Items.surgeAlloy, 1500, Items.phaseFabric, 700
                )),
                new UnitPlan(OFUnitTypes.tartarus, 60f * 60f * 6f, with(
                    Items.silicon, 3800, Items.thorium, 2600, Items.plastanium, 1800, Items.surgeAlloy, 2100, Items.phaseFabric, 1100
                )),
                new UnitPlan(OFUnitTypes.chronos, 60f * 60f * 9f, with(
                    Items.silicon, 5600, Items.thorium, 4000, Items.plastanium, 2800, Items.surgeAlloy, 3400, Items.phaseFabric, 1800
                )),
                new UnitPlan(OFUnitTypes.tartarusDrone, 60f * 20f, with(
                    Items.silicon, 120, Items.lead, 80, Items.graphite, 70
                ))
            );
        }};
    }

    /** Campaign research: Tetrative Reconstructor -> Orbital Foundry -> Solaris -> T10 trio, Foundry -> Dreadnought Dock -> Aurelius, and Orbital Shipyard -> Warships. */
    public static void loadTechTree(){
        TechNode parent = Blocks.tetrativeReconstructor.techNode;
        if(parent == null) return;

        TechNode foundry = new TechNode(parent, orbitalFoundry, orbitalFoundry.researchRequirements());
        TechNode solaris = new TechNode(foundry, OFUnitTypes.solaris, with(
            Items.silicon, 12000, Items.thorium, 8000, Items.plastanium, 6000, Items.surgeAlloy, 5000
        ));
        TechNode t10 = solaris;
        for(var unit : new mindustry.type.UnitType[]{OFUnitTypes.hyperion, OFUnitTypes.seraphim, OFUnitTypes.valkyrie}){
            new TechNode(t10, unit, with(
                Items.silicon, 25000, Items.thorium, 15000, Items.plastanium, 10000, Items.surgeAlloy, 12000, Items.phaseFabric, 6000
            ));
        }
        TechNode dock = new TechNode(foundry, dreadnoughtDock, dreadnoughtDock.researchRequirements());
        new TechNode(dock, OFUnitTypes.aurelius, with(
            Items.silicon, 50000, Items.thorium, 30000, Items.plastanium, 20000, Items.surgeAlloy, 25000, Items.phaseFabric, 15000
        ));

        TechNode shipyard = new TechNode(solaris, orbitalShipyard, orbitalShipyard.researchRequirements());
        new TechNode(shipyard, OFUnitTypes.aether, with(
            Items.silicon, 28000, Items.thorium, 18000, Items.plastanium, 14000, Items.surgeAlloy, 13000, Items.phaseFabric, 8000
        ));
        new TechNode(shipyard, OFUnitTypes.nemesis, with(
            Items.silicon, 26000, Items.thorium, 20000, Items.plastanium, 11000, Items.surgeAlloy, 15000, Items.phaseFabric, 7000
        ));
        TechNode tartarusNode = new TechNode(shipyard, OFUnitTypes.tartarus, with(
            Items.silicon, 38000, Items.thorium, 26000, Items.plastanium, 18000, Items.surgeAlloy, 21000, Items.phaseFabric, 11000
        ));
        new TechNode(tartarusNode, OFUnitTypes.tartarusDrone, with(
            Items.silicon, 3000, Items.lead, 2000, Items.graphite, 1800
        ));
        new TechNode(shipyard, OFUnitTypes.chronos, with(
            Items.silicon, 56000, Items.thorium, 40000, Items.plastanium, 28000, Items.surgeAlloy, 34000, Items.phaseFabric, 18000
        ));
    }
}
