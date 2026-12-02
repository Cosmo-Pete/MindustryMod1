package orbitalfortress.content;

import arc.audio.*;

import static mindustry.Vars.*;

/** Custom sounds (assets/sounds/*.ogg, synthesized for this mod). On a dedicated server they are silent stand-ins. */
public class OFSounds{
    /** Rising reactor whine while a beam charges (4 s). */
    public static Sound charge;
    /** Orbital strike impact: deep boom with a crackle. */
    public static Sound strike;
    /** Anchor legs biting into the ground: metallic clamp. */
    public static Sound anchor;
    /** Micro-missile launch hiss. */
    public static Sound missile;
    /** Hyperion plasma beam: deep hum with crackle, played for as long as the beam fires (6 s, longer than the beam). */
    public static Sound beam;
    /** Hyperion beam ignition: a downward zap with a thump. */
    public static Sound beamStart;

    public static void load(){
        charge = tree.loadSound("orbital-charge");
        strike = tree.loadSound("orbital-strike");
        anchor = tree.loadSound("orbital-anchor");
        missile = tree.loadSound("orbital-missile");
        beam = tree.loadSound("orbital-beam");
        beamStart = tree.loadSound("orbital-beam-start");
    }
}
