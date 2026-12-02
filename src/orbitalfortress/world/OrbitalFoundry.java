package orbitalfortress.world;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.util.*;
import mindustry.entities.*;
import mindustry.graphics.*;
import mindustry.world.blocks.units.*;

/**
 * 11x11 unit factory with an animated assembly line.
 * <ul>
 *     <li>The unit is printed layer by layer from its rear: faint hologram for the unbuilt part, scan line at the front.</li>
 *     <li>A gantry crane rides the rails above the bay and follows the build front; its trolley welds back and forth.</li>
 *     <li>Four robotic arms weld at the build front.</li>
 *     <li>Blast doors on all four ports; the output doors slide open while a finished unit rolls out.</li>
 *     <li>Radar dishes spin on the corner towers, beacons blink, vents puff steam, the build pad glows.</li>
 * </ul>
 * Sprites: {@code <name>}, -top, -out, -door, -gantry, -trolley, -radar, -arm (assets/sprites/blocks).
 * All offsets below are world units from the block centre.
 */
public class OrbitalFoundry extends UnitFactory{
    public float towerOffset = 32f, beaconOffset = 41.5f;
    public float armOffset = 20f, armReach = 14f, armBaseAngle = 33.8f, armExtend = 3f;
    public float doorDepth = 38.1f, doorHalf = 6f, doorTravel = 12f;
    public float gantryTravel = 26f;
    public float trolleyTravel = 20f;
    public float ventAlong = 13.75f, ventOut = 36f;
    public float padRadius = 20f;

    public Color glowColor = Color.valueOf("ffc44d");
    public Color weldColor = Color.valueOf("bfe9ff");
    public Color holoColor = Color.valueOf("7fd6ff");
    public Color beaconColor = Color.valueOf("ff5a4a");

    public TextureRegion armRegion, doorRegion, gantryRegion, trolleyRegion, radarRegion;

    public Effect weldEffect = new Effect(14f, e -> {
        Draw.color(Color.white, Color.valueOf("bfe9ff"), e.fin());
        Lines.stroke(e.fout() * 1.2f);
        Angles.randLenVectors(e.id, 5, 1f + e.fin() * 7f, (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), e.fout() * 2.5f));
        Draw.reset();
    });

    public Effect steamEffect = new Effect(70f, e -> {
        Draw.color(Color.white, Color.lightGray, e.fin());
        Draw.alpha(0.45f * e.fout());
        Angles.randLenVectors(e.id, 3, 2f + e.finpow() * 9f, e.rotation, 25f, (x, y) ->
            Fill.circle(e.x + x, e.y + y, 1.2f + e.fin() * 3.2f));
        Draw.reset();
    });

    public OrbitalFoundry(String name){
        super(name);
    }

    @Override
    public void load(){
        super.load();
        armRegion = Core.atlas.find(name + "-arm");
        doorRegion = Core.atlas.find(name + "-door");
        gantryRegion = Core.atlas.find(name + "-gantry");
        trolleyRegion = Core.atlas.find(name + "-trolley");
        radarRegion = Core.atlas.find(name + "-radar");
    }

    public class OrbitalFoundryBuild extends UnitFactoryBuild{
        /** 0..1, how busy the foundry looks (eases in and out). */
        public float work;
        /** 0..1, how far the output doors are open. */
        public float doorOpen;
        /** Gantry position along the build axis. */
        public float gantryPos = -gantryTravel;
        public float radarRot;

        private final TextureRegion built = new TextureRegion();
        private float frontY, halfW;

        @Override
        public void updateTile(){
            super.updateTile();
            boolean busy = currentPlan != -1 && efficiency > 0f && payload == null;
            work = Mathf.approachDelta(work, busy ? 1f : 0f, 1f / 45f);
            doorOpen = Mathf.approachDelta(doorOpen, payload != null ? 1f : 0f, 1f / 40f);
            radarRot += Time.delta * (0.6f + 1.8f * work);

            // steam from the wall vents while working
            if(work > 0.3f && Mathf.chanceDelta(0.04f * work)){
                int side = Mathf.random(3), sign = Mathf.randomSign();
                Tmp.v1.set(ventOut, ventAlong * sign).rotate(side * 90f);
                steamEffect.at(x + Tmp.v1.x, y + Tmp.v1.y, side * 90f + 180f);
            }
        }

        @Override
        public void draw(){
            float t = Time.time;
            float rot = rotdeg() - 90f; // unit sprite faces the output
            UnitPlan plan = currentPlan != -1 ? plans.get(currentPlan) : null;

            Draw.rect(region, x, y);

            // build pad glow + orbiting segments (under the unit)
            Draw.z(Layer.blockOver - 0.1f);
            Draw.blend(Blending.additive);
            float glow = 0.25f + 0.75f * work;
            Draw.color(glowColor, glow * (0.35f + Mathf.absin(t, 10f, 0.15f)));
            Lines.stroke(3f);
            Lines.circle(x, y, padRadius);
            Draw.color(glowColor, glow * 0.9f);
            Lines.stroke(1.8f);
            for(int i = 0; i < 4; i++){
                Lines.arc(x, y, padRadius - 2.5f, 0.09f, t * (0.4f + 1.6f * work) + i * 90f);
            }
            Draw.blend();
            Draw.reset();

            // the unit being assembled
            float frac = 0f, halfH = 0f;
            halfW = 0f;
            if(plan != null){
                frac = Mathf.clamp(progress / plan.time);
                TextureRegion full = plan.unit.fullIcon;
                halfW = full.width * full.scl() / 2f;
                halfH = full.height * full.scl() / 2f;
                drawAssembly(full, rot, frac, halfH, t);
            }
            frontY = -halfH + 2f * halfH * frac;

            Draw.z(Layer.blockOver);
            payRotation = rotdeg();
            drawPayload();

            // blast doors on all four ports; the output pair slides open while a unit rolls out
            if(doorRegion.found()){
                Draw.z(Layer.blockOver + 0.05f);
                for(int p = 0; p < 4; p++){
                    float a = p * 90f;
                    float open = p == rotation ? Interp.smooth.apply(doorOpen) : 0f;
                    for(int s : Mathf.signs){
                        Tmp.v1.set(doorDepth, s * (doorHalf + doorTravel * open)).rotate(a);
                        Draw.rect(doorRegion, x + Tmp.v1.x, y + Tmp.v1.y,
                            doorRegion.width * doorRegion.scl(), -s * doorRegion.height * doorRegion.scl(), a);
                    }
                }
            }

            Draw.z(Layer.blockOver + 0.1f);
            Draw.rect(topRegion, x, y);

            // output chevrons, blinking while active
            Draw.z(Layer.blockOver + 0.11f);
            Draw.rect(outRegion, x, y, rotdeg());
            if(work > 0.01f || payload != null){
                Draw.blend(Blending.additive);
                Draw.color(glowColor, (payload != null ? 0.9f : 0.5f * work) * Mathf.absin(t, 7f, 1f));
                Draw.rect(outRegion, x, y, rotdeg());
                Draw.blend();
                Draw.color();
            }

            drawGantry(plan, rot, t);
            drawArms(plan, rot, t);
            drawTowers(t);

            Draw.reset();
        }

        protected void drawGantry(UnitPlan plan, float rot, float t){
            if(!gantryRegion.found()) return;
            // follow the build front while working, otherwise park at the rear of the bay
            float target = plan != null && work > 0.01f && payload == null ? Mathf.clamp(frontY, -gantryTravel, gantryTravel) : -gantryTravel;
            gantryPos = Mathf.approachDelta(gantryPos, target, 0.6f);

            Draw.z(Layer.blockOver + 0.15f);
            Tmp.v1.set(0f, gantryPos).rotate(rot).add(x, y);
            Draw.rect(gantryRegion, Tmp.v1.x, Tmp.v1.y, rotdeg() + 90f);

            float slide = Mathf.sin(t * 0.04f) * trolleyTravel * work;
            Tmp.v2.set(slide, gantryPos).rotate(rot).add(x, y);
            Draw.rect(trolleyRegion, Tmp.v2.x, Tmp.v2.y, rot);

            if(work > 0.4f){
                Drawf.light(Tmp.v2.x, Tmp.v2.y, 18f, weldColor, 0.4f + Mathf.absin(t, 2f, 0.4f));
                if(Mathf.chanceDelta(0.12f * work)) weldEffect.at(Tmp.v2.x, Tmp.v2.y);
            }
        }

        protected void drawArms(UnitPlan plan, float rot, float t){
            if(!armRegion.found()) return;
            Draw.z(Layer.blockOver + 0.16f);
            for(int i = 0; i < 4; i++){
                float hx = x + Geometry.d8edge(i).x * armOffset, hy = y + Geometry.d8edge(i).y * armOffset;
                float phase = i * 1.7f;
                float rest = Angles.angle(hx, hy, x, y);
                float ang;
                if(plan != null && work > 0.01f){
                    float sweep = Mathf.sin(t * 0.05f + phase) * halfW * 0.6f;
                    Tmp.v1.set(sweep, frontY).rotate(rot).add(x, y);
                    ang = Angles.moveToward(rest, Angles.angle(hx, hy, Tmp.v1.x, Tmp.v1.y), 28f * work);
                }else{
                    ang = rest + Mathf.sin(t * 0.02f + phase) * 3f;
                }
                float ext = (0.5f + 0.5f * Mathf.sin(t * 0.07f + phase * 2f)) * armExtend * work;
                float ax = hx + Angles.trnsx(ang, ext), ay = hy + Angles.trnsy(ang, ext);
                Draw.rect(armRegion, ax, ay, ang - armBaseAngle);

                if(work > 0.5f){
                    float tipx = ax + Angles.trnsx(ang, armReach), tipy = ay + Angles.trnsy(ang, armReach);
                    if(Mathf.chanceDelta(0.08f * work)) weldEffect.at(tipx, tipy);
                    Drawf.light(tipx, tipy, 14f, weldColor, 0.5f + Mathf.absin(t + i * 7f, 2f, 0.5f));
                }
            }
        }

        protected void drawTowers(float t){
            Draw.z(Layer.blockOver + 0.2f);
            for(int i = 0; i < 4; i++){
                Point2 d = Geometry.d8edge(i);
                float tx = x + d.x * towerOffset, ty = y + d.y * towerOffset;
                if(radarRegion.found()) Draw.rect(radarRegion, tx, ty, radarRot * (i % 2 == 0 ? 1f : -1f) + i * 45f);
                Drawf.light(tx, ty, 34f + 22f * work, glowColor, 0.2f + 0.45f * work * Mathf.absin(t + i * 13f, 9f, 1f));

                // beacon on the outer corner: alternate blinking
                float bx = x + d.x * beaconOffset, by = y + d.y * beaconOffset;
                float blink = Mathf.clamp(Mathf.sin(t * 0.08f + i * Mathf.PI / 2f) * 2f);
                if(blink > 0f){
                    Draw.blend(Blending.additive);
                    Draw.color(beaconColor, blink);
                    Fill.circle(bx, by, 1.6f);
                    Draw.color(beaconColor, blink * 0.35f);
                    Fill.circle(bx, by, 3.2f);
                    Draw.blend();
                    Draw.color();
                    Drawf.light(bx, by, 18f, beaconColor, 0.8f * blink);
                }
            }
        }

        /** Unit grows from its rear to its nose: built part solid, rest a faint hologram, a bright scan line at the front. */
        protected void drawAssembly(TextureRegion full, float rot, float frac, float halfH, float t){
            float alpha = Mathf.clamp(0.35f + work);
            Draw.z(Layer.blockOver);

            Draw.blend(Blending.additive);
            Draw.mixcol(holoColor, 1f);
            Draw.alpha(0.18f * alpha * (0.8f + Mathf.absin(t, 4f, 0.2f)));
            Draw.rect(full, x, y, rot);
            Draw.mixcol();
            Draw.blend();

            if(frac > 0.001f){
                built.set(full);
                built.v = Mathf.lerp(full.v2, full.v, frac);
                built.height = Math.max(1, (int)(full.height * frac));
                float hBuilt = 2f * halfH * frac;
                Tmp.v1.set(0f, -halfH + hBuilt / 2f).rotate(rot).add(x, y);
                Draw.color(Color.white, alpha);
                Draw.rect(built, Tmp.v1.x, Tmp.v1.y, full.width * full.scl(), hBuilt, rot);
            }

            if(work > 0.01f && frac < 0.999f){
                float hw = full.width * full.scl() / 2f;
                float fy = -halfH + 2f * halfH * frac;
                Tmp.v1.set(-hw, fy).rotate(rot).add(x, y);
                Tmp.v2.set(hw, fy).rotate(rot).add(x, y);
                Draw.blend(Blending.additive);
                Draw.color(glowColor, work * (0.7f + Mathf.absin(t, 3f, 0.3f)));
                Lines.stroke(1.4f);
                Lines.line(Tmp.v1.x, Tmp.v1.y, Tmp.v2.x, Tmp.v2.y);
                Draw.color(Color.white, work * 0.8f);
                Lines.stroke(0.6f);
                Lines.line(Tmp.v1.x, Tmp.v1.y, Tmp.v2.x, Tmp.v2.y);
                Draw.blend();
            }
            Draw.reset();
        }
    }
}
