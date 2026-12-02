package orbitalfortress;

import mindustry.entities.pattern.*;
import orbitalfortress.content.*;
import orbitalfortress.type.*;
import orbitalfortress.ui.*;
import orbitalfortress.world.*;
import org.junit.jupiter.api.*;

import javax.imageio.*;
import java.awt.image.*;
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
    void orbitalFactoriesInitDeriveValidArmReachForFoundryAndShipyard(){
        for(int s : new int[]{11, 13}){
            float[] metrics = OrbitalFoundry.defaultArmMetrics(s);
            float armOffset = metrics[0], armUpper = metrics[1], armLower = metrics[2];
            float reach = armUpper + armLower;
            double centerDist = armOffset * Math.sqrt(2.0);
            assertTrue(reach > centerDist + 4.0, "Arm reach must exceed center distance for size " + s);
            assertTrue(metrics[3] > 0f && metrics[4] > 0f);
        }
    }

    @Test
    void sandboxSpawnClearsPlayerUnitAndKeepsEnemiesAtDistance(){
        float ally = OFSandboxMenu.spawnOffset(60f, 70f, false);
        assertTrue(ally > 60f / 2f + 70f / 2f, "Ally must spawn clear of the player's unit");
        assertTrue(OFSandboxMenu.spawnOffset(60f, 70f, true) >= 40f * 8f, "Enemy must spawn at least 40 tiles away");
        assertTrue(OFSandboxMenu.spawnOffset(600f, 700f, true) > 650f, "Huge units still spawn clear");
    }

    @Test
    void controlsParseRejectsNullEmptyAndMalformedPackets(){
        assertNull(OFControls.parse(null));
        assertNull(OFControls.parse(""));
        assertNull(OFControls.parse("nocolon"));
        assertNull(OFControls.parse(":1"));
        assertNull(OFControls.parse("abc:1"));
        assertNull(OFControls.parse("42:2"));
    }

    @Test
    void shipTrackingClearsCleanly(){
        OFShipUnitType.clearTurnTracking();
        assertEquals(0, OFShipUnitType.trackedUnitsCount());
    }

    @Test
    void cameraZoomScalesOutMonotonicallyWithVehicleSize(){
        float base = 1.5f;
        float core = OFCameraZoom.minZoomFor(12f, base);
        float tank = OFCameraZoom.minZoomFor(70f, base);
        float aurelius = OFCameraZoom.minZoomFor(96f, base);
        float warship = OFCameraZoom.minZoomFor(180f, base);
        assertEquals(base, core, 0.001f);
        assertTrue(tank < core && aurelius < tank && warship < aurelius);
        assertTrue(OFCameraZoom.preferredZoomFor(180f, base) >= warship);
    }

    @Test
    void bundleContainsAllRequiredNameAndDescriptionKeys() throws IOException{
        Properties props = new Properties();
        try(Reader r = Files.newBufferedReader(Path.of("assets/bundles/bundle.properties"), StandardCharsets.UTF_8)){
            props.load(r);
        }
        String[] unitsAndBlocks = {
            "unit.orbital-rail-fortress-solaris",
            "unit.orbital-rail-fortress-hyperion",
            "unit.orbital-rail-fortress-seraphim",
            "unit.orbital-rail-fortress-valkyrie",
            "unit.orbital-rail-fortress-aurelius",
            "unit.orbital-rail-fortress-aether",
            "unit.orbital-rail-fortress-nemesis",
            "unit.orbital-rail-fortress-tartarus",
            "unit.orbital-rail-fortress-chronos",
            "unit.orbital-rail-fortress-tartarus-drone",
            "block.orbital-rail-fortress-orbital-foundry",
            "block.orbital-rail-fortress-dreadnought-dock",
            "block.orbital-rail-fortress-orbital-shipyard"
        };
        for(String prefix : unitsAndBlocks){
            assertTrue(props.containsKey(prefix + ".name") && !props.getProperty(prefix + ".name").isBlank(), "Missing .name: " + prefix);
            assertTrue(props.containsKey(prefix + ".description") && !props.getProperty(prefix + ".description").isBlank(), "Missing .description: " + prefix);
        }
        String[] statAndUiKeys = {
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
            "orbital-rail-fortress.stat.rail-charge",
            "orbital-rail-fortress.stat.runway",
            "ability.anchoredforcefield",
            "ability.anchoredforcefield.description",
            "status.orbital-rail-fortress-anchored.name",
            "status.orbital-rail-fortress-anchored.description"
        };
        for(String key : statAndUiKeys){
            assertTrue(props.containsKey(key) && !props.getProperty(key).isBlank(), "Missing bundle key: " + key);
        }
    }

    @Test
    void allAssetsExistWithValidDimensions() throws IOException{
        assertTrue(Files.isRegularFile(Path.of("icon.png")));
        assertTrue(Files.isRegularFile(Path.of("assets/maps/orbital-proving-grounds.msav")));

        for(String snd : new String[]{"orbital-anchor", "orbital-charge", "orbital-missile", "orbital-strike"}){
            assertTrue(Files.isRegularFile(Path.of("assets/sounds/" + snd + ".ogg")), "Missing sound: " + snd);
        }

        String[] allUnits = {
            "solaris", "hyperion", "seraphim", "valkyrie", "aurelius",
            "aether", "nemesis", "tartarus", "chronos"
        };
        for(String u : allUnits){
            assertTrue(Files.isRegularFile(Path.of("assets/sprites/units/" + u + ".png")), "Missing hull: " + u);
            assertTrue(Files.isRegularFile(Path.of("assets/sprites/units/" + u + "-cell.png")), "Missing cell: " + u);
        }
        for(String ship : new String[]{"aether", "nemesis", "tartarus", "chronos"}){
            BufferedImage img = ImageIO.read(Path.of("assets/sprites/units/" + ship + ".png").toFile());
            assertEquals(0, img.getWidth() % 2, "Even width expected for " + ship);
            assertEquals(0, img.getHeight() % 2, "Even height expected for " + ship);
            assertTrue(Files.isRegularFile(Path.of("assets/sprites/units/" + ship + "-heat.png")), "Missing heat: " + ship);
        }

        String[] turrets = {
            "chronos-turret", "chronos-pd", "tartarus-turret", "tartarus-pd",
            "aether-turret", "aether-pd", "nemesis-pd",
            "solaris-turret", "hyperion-battery", "seraphim-gun", "valkyrie-gun",
            "aurelius-railgun", "aurelius-defense"
        };
        for(String t : turrets){
            BufferedImage img = ImageIO.read(Path.of("assets/sprites/units/" + t + ".png").toFile());
            assertEquals(0, img.getWidth() % 2, "Even width expected for " + t);
            assertEquals(img.getWidth(), img.getHeight(), "Square turret expected for " + t);
        }

        assertTrue(Files.isRegularFile(Path.of("assets/sprites/units/tartarus-drone.png")));
        assertTrue(Files.isRegularFile(Path.of("assets/sprites/units/tartarus-railplate-heat.png")));
        for(String b : new String[]{"orbital-foundry", "dreadnought-dock", "orbital-shipyard"}){
            assertTrue(Files.isRegularFile(Path.of("assets/sprites/blocks/" + b + ".png")), "Missing block: " + b);
            assertTrue(Files.isRegularFile(Path.of("assets/sprites/blocks/" + b + "-top.png")), "Missing block top: " + b);
            assertTrue(Files.isRegularFile(Path.of("assets/sprites/blocks/" + b + "-out.png")), "Missing block out: " + b);
        }
        assertNotNull(OFShipUnitType.class);
        assertNotNull(OrbitalShipyard.class);
    }
}
