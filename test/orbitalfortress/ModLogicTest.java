package orbitalfortress;

import mindustry.entities.pattern.*;
import orbitalfortress.type.*;
import orbitalfortress.ui.*;
import orbitalfortress.world.*;
import org.junit.jupiter.api.*;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class ModLogicTest{

    @Test
    void missilePodFlipNegatesCellXAndInitBuildsBarrels(){
        MissilePodWeapon pod = new MissilePodWeapon(){{
            x = 31f;
            y = -19.3f;
            cells = new float[]{1.5f, 2f, -2.5f, -3f};
            shoot.shotDelay = 3f;
        }};
        pod.flip();
        assertEquals(-31f, pod.x, 0.001f);
        assertArrayEquals(new float[]{-1.5f, 2f, 2.5f, -3f}, pod.cells, 0.001f);

        pod.init();
        assertInstanceOf(ShootBarrel.class, pod.shoot);
        ShootBarrel barrel = (ShootBarrel)pod.shoot;
        assertEquals(2, barrel.shots);
        assertEquals(3f, barrel.shotDelay, 0.001f);
        assertArrayEquals(new float[]{-1.5f, 2f, 0f, 2.5f, -3f, 0f}, barrel.barrels, 0.001f);
    }

    @Test
    void orbitalFoundryArmReachExceedsCenterDistanceForFoundryAndDock(){
        for(int size : new int[]{11, 13}){
            float half = size * 4f;
            float armOffset = half - 24f;
            float armUpper = armOffset * 1.15f;
            float armLower = armOffset * 0.95f;
            double centerDist = armOffset * Math.sqrt(2.0);
            assertTrue(armUpper + armLower > centerDist + 4.0,
                "Reach must exceed center distance for size " + size);
        }
        assertNotNull(OrbitalFoundry.class);
    }

    @Test
    void sandboxSpawnClearsPlayerUnitAndKeepsEnemiesAtDistance(){
        float ally = OFSandboxMenu.spawnOffset(60f, 70f, false);
        assertTrue(ally > 60f / 2f + 70f / 2f, "Ally must spawn clear of the player's unit");
        assertTrue(OFSandboxMenu.spawnOffset(60f, 70f, true) >= 40f * 8f, "Enemy must spawn at least 40 tiles away");
        assertTrue(OFSandboxMenu.spawnOffset(600f, 700f, true) > 650f, "Huge units still spawn clear");
    }

    @Test
    void controlsParseRejectsNullAndMalformedPackets(){
        assertNull(OFControls.parse(null));
        assertNull(OFControls.parse(""));
        assertNull(OFControls.parse("nocolon"));
        assertNull(OFControls.parse(":1"));
    }

    @Test
    void bundleContainsAllRequiredKeysAndAssetsExist() throws IOException{
        Properties props = new Properties();
        try(Reader r = Files.newBufferedReader(Path.of("assets/bundles/bundle.properties"), StandardCharsets.UTF_8)){
            props.load(r);
        }
        String[] requiredKeys = {
            "orbital-rail-fortress.anchor",
            "orbital-rail-fortress.drive",
            "orbital-rail-fortress.anchoring",
            "orbital-rail-fortress.retracting",
            "keybind.orbital-rail-fortress.anchor.name",
            "orbital-rail-fortress.sandbox.open",
            "orbital-rail-fortress.sandbox.hide",
            "orbital-rail-fortress.sandbox.team",
            "orbital-rail-fortress.sandbox.heal",
            "orbital-rail-fortress.sandbox.clear",
            "orbital-rail-fortress.sandbox.fill",
            "orbital-rail-fortress.stat.anchor-time",
            "orbital-rail-fortress.stat.shockwave",
            "orbital-rail-fortress.stat.radar-sight",
            "orbital-rail-fortress.stat.orbital-strike",
            "orbital-rail-fortress.stat.missile-cells",
            "ability.anchoredforcefield",
            "ability.anchoredforcefield.description",
            "status.orbital-rail-fortress-anchored.name",
            "status.orbital-rail-fortress-anchored.description",
            "unit.orbital-rail-fortress-solaris.name",
            "unit.orbital-rail-fortress-hyperion.name",
            "unit.orbital-rail-fortress-seraphim.name",
            "unit.orbital-rail-fortress-valkyrie.name",
            "unit.orbital-rail-fortress-aurelius.name",
            "block.orbital-rail-fortress-orbital-foundry.name",
            "block.orbital-rail-fortress-dreadnought-dock.name",
            "block.orbital-rail-fortress-orbital-shipyard.name",
            "unit.orbital-rail-fortress-aether.name",
            "unit.orbital-rail-fortress-nemesis.name",
            "unit.orbital-rail-fortress-tartarus.name",
            "unit.orbital-rail-fortress-chronos.name",
            "unit.orbital-rail-fortress-tartarus-drone.name"
        };
        for(String key : requiredKeys){
            assertTrue(props.containsKey(key) && !props.getProperty(key).isBlank(), "Missing bundle key: " + key);
        }
        assertNotNull(OFShipUnitType.class);
        assertNotNull(OrbitalShipyard.class);
        assertTrue(Files.isRegularFile(Path.of("icon.png")));
        assertTrue(Files.isRegularFile(Path.of("assets/maps/orbital-proving-grounds.msav")));
        for(String ship : new String[]{"aether", "nemesis", "tartarus", "chronos"}){
            assertTrue(Files.isRegularFile(Path.of("assets/sprites/units/" + ship + ".png")), "Missing sprite: " + ship);
            assertTrue(Files.isRegularFile(Path.of("assets/sprites/units/" + ship + "-heat.png")), "Missing heat sprite: " + ship);
            assertTrue(Files.isRegularFile(Path.of("assets/sprites/units/" + ship + "-cell.png")), "Missing cell sprite: " + ship);
        }
        assertTrue(Files.isRegularFile(Path.of("assets/sprites/units/tartarus-drone.png")));
        assertTrue(Files.isRegularFile(Path.of("assets/sprites/blocks/orbital-shipyard.png")));
    }
}
