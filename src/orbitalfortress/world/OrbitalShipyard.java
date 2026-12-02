package orbitalfortress.world;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.graphics.*;

/**
 * Dedicated 13x13 aerospace orbital shipyard that constructs orbital warships.
 * Extends {@link OrbitalFoundry} with cyan zero-g docking rings, energy tethers,
 * and orbital launch pad illumination while keeping identical conveyor/payload
 * port mechanics and assembly arm inverse kinematics.
 *
 * Sprites: {@code <name>}, -top, -out, -door, -gantry, -trolley, -radar, -arm-(upper|lower|joint|base|head)
 */
public class OrbitalShipyard extends OrbitalFoundry{
    private static final Color tetherColor = Color.valueOf("72e5ff");
    private static final Color tetherHot = Color.white;

    public OrbitalShipyard(String name){
        super(name);
        glowColor = Color.valueOf("57dcff");
        weldColor = Color.valueOf("c4f6ff");
        holoColor = Color.valueOf("66e5ff");
        beaconColor = Color.valueOf("57dcff");
    }

    public class OrbitalShipyardBuild extends OrbitalFoundryBuild{
        @Override
        public void draw(){
            super.draw();
            if(work <= 0.01f) return;

            float z = Draw.z();
            Draw.z(Layer.blockOver + 0.02f);
            Draw.blend(Blending.additive);

            // Rotating orbital docking ring framing the ship under construction
            float ringR = padRadius * 1.15f;
            float baseRot = Time.time * 0.45f;
            Draw.color(tetherColor, 0.28f * work);
            Lines.stroke(1.4f);
            Lines.poly(x, y, 8, ringR, baseRot);
            Draw.color(tetherHot, 0.16f * work * (0.7f + 0.3f * Mathf.sin(Time.time * 0.1f)));
            Lines.stroke(0.9f);
            Lines.poly(x, y, 8, ringR * 0.78f, -baseRot * 1.4f);

            // Four subtle energy stabilization beams from corner towers toward the center cradle
            float edge = size * 4f - 10f;
            Draw.color(tetherColor, 0.22f * work);
            Lines.stroke(1.1f);
            for(int sx : Mathf.signs){
                for(int sy : Mathf.signs){
                    float tx = x + sx * edge, ty = y + sy * edge;
                    float len = Mathf.dst(tx, ty, x, y);
                    Tmp.v1.set(x - tx, y - ty).setLength(len * 0.32f);
                    Lines.line(tx, ty, tx + Tmp.v1.x, ty + Tmp.v1.y);
                }
            }

            Draw.blend();
            Draw.color();
            Draw.z(z);
        }
    }
}
