package orbitalfortress.content;

import arc.audio.*;

import static mindustry.Vars.*;

/** Custom sounds (assets/sounds/*.ogg, synthesized for this mod). On a dedicated server they are silent stand-ins. */
public class OFSounds{
    /** Rising reactor whine while a heavy cannon or railgun charges. */
    public static Sound charge;
    /** Orbital strike impact: deep boom with a crackle. */
    public static Sound strike;
    /** Anchor legs biting into the ground: metallic clamp. */
    public static Sound anchor;
    /** Micro-missile launch hiss. */
    public static Sound missile;

    public static void load(){
        charge = tree.loadSound("orbital-charge");
        strike = tree.loadSound("orbital-strike");
        anchor = tree.loadSound("orbital-anchor");
        missile = tree.loadSound("orbital-missile");
    }
}
