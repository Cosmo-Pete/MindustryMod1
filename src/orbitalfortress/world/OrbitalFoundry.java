package orbitalfortress.world;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.util.*;
import mindustry.entities.*;
import mindustry.entities.units.*;
import mindustry.graphics.*;
import mindustry.world.blocks.units.*;

import static mindustry.Vars.*;

/**
 * Large unit factory (11x11 Orbital Foundry / 13x13 Dreadnought Dock) with an animated assembly line.
 * <ul>
 *     <li>The unit is printed layer by layer from its rear: faint hologram for the unbuilt part, scan line at the front.</li>
 *     <li>A gantry crane rides the rails above the bay and follows the build front; its trolley welds back and forth.</li>
 *     <li>Four two-jointed robot arms (inverse kinematics) move their welding heads along the build front.</li>
 *     <li>Blast doors on all four ports; the output doors slide open while a finished unit rolls out.</li>
 *     <li>Radar dishes spin on the corner towers, beacons blink, vents puff steam, the build pad glows.</li>
 * </ul>
 * Sprites: {@code <name>}, -top, -out, -door, -gantry, -trolley, -radar, -arm-(upper|lower|joint|base|head)
 * (assets/sprites/blocks).
 * All offsets below are world units from the block centre.
 */
public class OrbitalFoundry extends UnitFactory{

    /** Layout offsets (world units). Left at -1 they are derived from the block size in {@link #init()},
     * matching the sprite generator (frame 44 px, corner towers 96 px, ports 96 px wide). */
    public float towerOffset = -1f, beaconOffset = -1f;
    /** Robot arms: base offset (diagonal), upper arm and forearm lengths between joint centres (-1 = auto from size). */
    public float armOffset = -1f, armUpper = -1f, armLower = -1f, armThickness = 1.2f;
    public float doorDepth = -1f, doorHalf = 6f, doorTravel = 12f;
    public float gantryTravel = -1f;
    public float trolleyTravel = -1f;
    public float ventAlong = 13.75f, ventOut = -1f;
    public float padRadius = -1f;

    public Color glowColor = Color.valueOf("ffc44d");
    public Color weldColor = Color.valueOf("bfe9ff");
    public Color holoColor = Color.valueOf("7fd6ff");
    public Color beaconColor = Color.valueOf("ff5a4a");

    public TextureRegion doorRegion, gantryRegion, trolleyRegion, radarRegion;
    public TextureRegion armUpperRegion, armLowerRegion, armJointRegion, armBaseRegion, armHeadRegion;

    public Effect weldEffect = new Effect(14f, e -> {
        Draw.color(Color.white, e.color, e.fin());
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
        ambientSound = mindustry.gen.Sounds.loopUnitBuilding;
        ambientSoundVolume = 0.09f;
        createSound = mindustry.gen.Sounds.unitCreateBig;
        createSoundVolume = 1f;
    }

    /** Computes default size-dependent layout offsets: [armOffset, armUpper, armLower, gantryTravel, padRadius]. */
    public static float[] defaultArmMetrics(int blockSize){
        float half = blockSize * 4f;
        float armOffset = half - 24f;
        return new float[]{armOffset, armOffset * 1.15f, armOffset * 0.95f, half - 18f, 20f * blockSize / 11f};
    }

    /** Derives size-dependent gantry, tower, blast-door, and IK arm offsets when left at -1. */
    public void deriveLayout(){
        float half = size * 4f; // half the block size in world units
        float[] metrics = defaultArmMetrics(size);
        if(towerOffset < 0) towerOffset = half - 12f;
        if(beaconOffset < 0) beaconOffset = half - 2.5f;
        if(armOffset < 0) armOffset = metrics[0];
        if(armUpper < 0) armUpper = metrics[1];
        if(armLower < 0) armLower = metrics[2];
        if(doorDepth < 0) doorDepth = half - 5.9f;
        if(gantryTravel < 0) gantryTravel = metrics[3];
        if(trolleyTravel < 0) trolleyTravel = half - 24f;
        if(ventOut < 0) ventOut = half - 8f;
        if(padRadius < 0) padRadius = metrics[4];
    }

    @Override
    public void init(){
        deriveLayout();
        super.init();
    }

    @Override
    public void load(){
        super.load();
        armUpperRegion = Core.atlas.find(name + "-arm-upper");
        armLowerRegion = Core.atlas.find(name + "-arm-lower");
        armJointRegion = Core.atlas.find(name + "-arm-joint");
        armBaseRegion = Core.atlas.find(name + "-arm-base");
        armHeadRegion = Core.atlas.find(name + "-arm-head");
        doorRegion = Core.atlas.find(name + "-door");
        gantryRegion = Core.atlas.find(name + "-gantry");
        trolleyRegion = Core.atlas.find(name + "-trolley");
        radarRegion = Core.atlas.find(name + "-radar");
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list){
        super.drawPlanRegion(plan, list);
        float px = plan.drawx(), py = plan.drawy();
        if(doorRegion.found()){
            for(int p = 0; p < 4; p++){
                float a = p * 90f;
                for(int s : Mathf.signs){
                    Tmp.v1.set(doorDepth, s * doorHalf).rotate(a);
                    Draw.rect(doorRegion, px + Tmp.v1.x, py + Tmp.v1.y,
                        doorRegion.width * doorRegion.scl(), -s * doorRegion.height * doorRegion.scl(), a);
                }
            }
        }
        if(gantryRegion.found()){
            float rot = plan.rotation * 90f - 90f;
            Tmp.v1.set(0f, -gantryTravel).rotate(rot);
            Draw.rect(gantryRegion, px + Tmp.v1.x, py + Tmp.v1.y, plan.rotation * 90f + 90f);
        }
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
        /** Current welding-head position of each arm, relative to the block centre. */
        private final Vec2[] armTips = {new Vec2(), new Vec2(), new Vec2(), new Vec2()};
        private final Vec2[] armTargets = {new Vec2(), new Vec2(), new Vec2(), new Vec2()};
        private boolean armsInit, doorsOpening;
        private float frontY, halfW, halfH, unitScale = 1f;

        private void updateAssemblyMetrics(UnitPlan plan){
            if(plan == null || headless){
                halfW = 0f;
                halfH = 0f;
                unitScale = 1f;
                frontY = -gantryTravel;
                return;
            }
            TextureRegion full = plan.unit.fullIcon;
            float rawW = full.width * full.scl();
            float rawH = full.height * full.scl();
            float maxPit = size * 8f - 18f;
            unitScale = Math.min(1f, maxPit / Math.max(1f, Math.max(rawW, rawH)));
            halfW = rawW * unitScale / 2f;
            halfH = rawH * unitScale / 2f;
            float frac = Mathf.clamp(progress / plan.time);
            frontY = Mathf.clamp(-halfH + 2f * halfH * frac, -gantryTravel, gantryTravel);
        }

        @Override
        public void updateTile(){
            super.updateTile();
            UnitPlan plan = currentPlan >= 0 && currentPlan < plans.size ? plans.get(currentPlan) : null;
            float frac = plan != null ? Mathf.clamp(progress / plan.time) : 0f;
            boolean busy = plan != null && efficiency > 0f && payload == null;
            work = Mathf.approachDelta(work, busy ? 1f : 0f, 1f / 45f);

            float targetDoor = payload != null ? 1f : (busy && frac > 0.92f ? (frac - 0.92f) / 0.08f * 0.45f : 0f);
            boolean openingNow = targetDoor > 0.3f && doorOpen < 0.08f;
            if(openingNow && !doorsOpening && !headless){
                mindustry.gen.Sounds.door.at(x, y, Mathf.random(0.95f, 1.05f), 0.35f);
            }
            doorsOpening = targetDoor > 0.3f;
            doorOpen = Mathf.approachDelta(doorOpen, targetDoor, 1f / 40f);
            radarRot += Time.delta * (0.6f + 1.8f * work);

            if(headless) return;

            updateAssemblyMetrics(plan);
            float t = Time.time;
            float rot = rotdeg() - 90f;

            // update gantry position and sparks in simulation step so off-screen units stay synced
            float gantryTarget = plan != null && work > 0.01f && payload == null ? Mathf.clamp(frontY, -gantryTravel, gantryTravel) : -gantryTravel;
            boolean fastMove = Math.abs(gantryPos - gantryTarget) > 1.8f;
            gantryPos = Mathf.approachDelta(gantryPos, gantryTarget, 0.65f);
            if(fastMove && Mathf.chanceDelta(0.18f)){
                float railX = (size * 4f - 6.5f) * Mathf.randomSign();
                Tmp.v3.set(railX, gantryPos).rotate(rot).add(x, y);
                weldEffect.at(Tmp.v3.x, Tmp.v3.y, 0f, weldColor);
            }
            if(work > 0.35f && plan != null && payload == null && frac < 0.999f && Mathf.chanceDelta(0.16f * work)){
                float maxTrolley = halfW > 0f ? Math.min(trolleyTravel, Math.max(8f, halfW * 0.65f)) : trolleyTravel;
                float slide = Mathf.sin(t * 0.045f) * maxTrolley * work;
                Tmp.v3.set(slide, frontY).rotate(rot).add(x, y);
                weldEffect.at(Tmp.v3.x, Tmp.v3.y, 0f, weldColor);
            }

            // update IK arm tips in simulation step
            if(!armsInit){
                for(int i = 0; i < 4; i++){
                    Point2 d = Geometry.d8edge(i);
                    armTips[i].set(d.x, d.y).scl(armOffset * 0.55f);
                }
                armsInit = true;
            }
            float reach = armUpper + armLower;
            float minReach = Math.abs(armUpper - armLower) + 1.5f;
            float targetHalfW = halfW > 0f ? Math.max(10f, halfW * 0.68f) : armOffset * 0.7f;
            for(int i = 0; i < 4; i++){
                Point2 d = Geometry.d8edge(i);
                float bx = d.x * armOffset, by = d.y * armOffset;
                float phase = i * 1.9f;
                Vec2 target = armTargets[i];
                if(plan != null && work > 0.01f && payload == null){
                    Tmp.v1.set(bx, by).rotate(-rot);
                    float sideX = Tmp.v1.x >= 0f ? 1f : -1f;
                    float lx = sideX * Mathf.lerp(4f, targetHalfW, 0.5f + 0.5f * Mathf.sin(t * 0.055f + phase));
                    float ly = Mathf.clamp(frontY, Tmp.v1.y - reach * 0.72f, Tmp.v1.y + reach * 0.72f)
                        + Mathf.sin(t * 0.11f + phase) * 1.4f;
                    target.set(lx, ly).rotate(rot);
                    float distToTarget = Mathf.dst(bx, by, target.x, target.y);
                    if(distToTarget > reach - 1.5f){
                        float ang = Angles.angle(bx, by, target.x, target.y);
                        target.set(bx + Angles.trnsx(ang, reach - 1.5f), by + Angles.trnsy(ang, reach - 1.5f));
                    }else if(distToTarget < minReach){
                        float ang = Angles.angle(bx, by, target.x, target.y);
                        target.set(bx + Angles.trnsx(ang, minReach), by + Angles.trnsy(ang, minReach));
                    }
                }else{
                    target.set(bx, by).scl(0.55f).add(Mathf.sin(t * 0.02f + phase) * 1.2f, Mathf.cos(t * 0.017f + phase) * 1.2f);
                }
                armTips[i].lerpDelta(target, 0.08f);
            }

            // steam from the wall vents while working
            if(work > 0.3f && Mathf.chanceDelta(0.05f * work)){
                int side = Mathf.random(3), sign = Mathf.randomSign();
                Tmp.v1.set(ventOut, ventAlong * sign).rotate(side * 90f);
                steamEffect.at(x + Tmp.v1.x, y + Tmp.v1.y, side * 90f + 180f);
            }
        }

        @Override
        public void draw(){
            float prevZ = Draw.z();
            float t = Time.time;
            float rot = rotdeg() - 90f; // unit sprite faces the output
            UnitPlan plan = currentPlan >= 0 && currentPlan < plans.size ? plans.get(currentPlan) : null;
            updateAssemblyMetrics(plan);

            Draw.rect(region, x, y);

            // build pad glow + orbiting segments + progress arc (under the unit)
            float frac = plan != null && payload == null ? Mathf.clamp(progress / plan.time) : 0f;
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
            if(frac > 0.005f){
                Draw.color(holoColor, 0.45f + 0.4f * work);
                Lines.stroke(1.6f);
                Lines.arc(x, y, padRadius + 2.4f, frac, rotdeg() - 90f);
            }
            Draw.blend();
            Draw.reset();

            // the unit being assembled (skip while a completed unit rolls out so holograms do not overlap it)
            if(plan != null && payload == null){
                drawAssembly(plan.unit.fullIcon, rot, frac, t);
            }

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

            // output chevrons under topRegion (matches UnitFactory.icons/drawPlanRegion)
            Draw.z(Layer.blockOver + 0.08f);
            Draw.rect(outRegion, x, y, rotdeg());
            if(work > 0.01f || payload != null || doorOpen > 0.05f){
                Draw.blend(Blending.additive);
                float outAlpha = (payload != null || doorOpen > 0.2f ? 0.9f : 0.45f * work) * Mathf.absin(t, 7f, 1f);
                Draw.color(glowColor, outAlpha);
                Draw.rect(outRegion, x, y, rotdeg());
                Draw.blend();
                Draw.color();
            }

            Draw.z(Layer.blockOver + 0.1f);
            Draw.rect(topRegion, x, y);

            // output safety strobes on port jambs above topRegion while doors are open
            if(doorOpen > 0.08f){
                Draw.z(Layer.blockOver + 0.12f);
                Draw.blend(Blending.additive);
                float strobe = doorOpen * (0.4f + 0.6f * Mathf.absin(t, 4f, 1f));
                for(int s : Mathf.signs){
                    Tmp.v1.set(size * 4f - 2.5f, s * 10.5f).rotate(rotdeg());
                    Draw.color(glowColor, strobe);
                    Fill.circle(x + Tmp.v1.x, y + Tmp.v1.y, 1.8f);
                    Draw.color(Color.white, strobe * 0.7f);
                    Fill.circle(x + Tmp.v1.x, y + Tmp.v1.y, 0.8f);
                }
                Draw.blend();
                Draw.color();
            }

            drawGantry(plan, rot, t, frac);
            drawArms(plan, t);
            drawTowers(t);

            Draw.reset();
            Draw.z(prevZ);
        }

        protected void drawGantry(UnitPlan plan, float rot, float t, float frac){
            if(!gantryRegion.found()) return;

            Draw.z(Layer.blockOver + 0.15f);
            Tmp.v1.set(0f, gantryPos).rotate(rot).add(x, y);
            Draw.rect(gantryRegion, Tmp.v1.x, Tmp.v1.y, rotdeg() + 90f);

            float maxTrolley = halfW > 0f ? Math.min(trolleyTravel, Math.max(8f, halfW * 0.65f)) : trolleyTravel;
            float slide = Mathf.sin(t * 0.045f) * maxTrolley * work;
            Tmp.v2.set(slide, gantryPos).rotate(rot).add(x, y);
            Draw.rect(trolleyRegion, Tmp.v2.x, Tmp.v2.y, rot);

            if(work > 0.35f && plan != null && payload == null && frac < 0.999f){
                float flick = 0.65f + Mathf.absin(t, 1.4f, 0.35f);
                float scanX = Mathf.sin(t * 0.09f) * Math.max(6f, halfW * 0.7f);
                Tmp.v3.set(slide, frontY).rotate(rot).add(x, y);
                Tmp.v4.set(scanX, frontY).rotate(rot).add(x, y);
                Draw.z(Layer.blockOver + 0.155f);
                Draw.blend(Blending.additive);
                // faint sweeping laser scanner fan
                Draw.color(holoColor, 0.28f * work);
                Lines.stroke(0.9f);
                Lines.line(Tmp.v2.x, Tmp.v2.y, Tmp.v4.x, Tmp.v4.y);
                // main plasma weld beam
                Draw.color(weldColor, 0.55f * work * flick);
                Lines.stroke(1.6f);
                Lines.line(Tmp.v2.x, Tmp.v2.y, Tmp.v3.x, Tmp.v3.y);
                Fill.circle(Tmp.v3.x, Tmp.v3.y, 1.5f * flick);
                Draw.color(Color.white, 0.8f * work * flick);
                Lines.stroke(0.7f);
                Lines.line(Tmp.v2.x, Tmp.v2.y, Tmp.v3.x, Tmp.v3.y);
                Fill.circle(Tmp.v3.x, Tmp.v3.y, 0.7f * flick);
                Draw.blend();
                Draw.color();
                Drawf.light(Tmp.v3.x, Tmp.v3.y, 22f, weldColor, 0.5f * work * flick);
            }
        }

        protected void drawArms(UnitPlan plan, float t){
            if(!armUpperRegion.found() || !armsInit) return;
            float reach = armUpper + armLower;

            for(int i = 0; i < 4; i++){
                Point2 d = Geometry.d8edge(i);
                float bx = d.x * armOffset, by = d.y * armOffset;

                // two-link inverse kinematics. The elbow always bends to the same side (counter-clockwise from
                // the base->head line) for every arm: a fixed choice, so the arm never flips between the two
                // solutions (they are equally valid when the head points straight at the centre).
                float tx = armTips[i].x, ty = armTips[i].y;
                float dist = Mathf.clamp(Mathf.dst(bx, by, tx, ty), Math.abs(armUpper - armLower) + 0.5f, reach - 0.05f);
                float toTip = Angles.angle(bx, by, tx, ty);
                float bend = Mathf.radDeg * (float)Math.acos(Mathf.clamp((armUpper * armUpper + dist * dist - armLower * armLower) / (2f * armUpper * dist), -1f, 1f));
                float ex = bx + Angles.trnsx(toTip + bend, armUpper), ey = by + Angles.trnsy(toTip + bend, armUpper);
                float hx = bx + Angles.trnsx(toTip, dist), hy = by + Angles.trnsy(toTip, dist);
                float upperAng = Angles.angle(bx, by, ex, ey), lowerAng = Angles.angle(ex, ey, hx, hy);

                Draw.z(Layer.blockOver + 0.16f);
                Draw.rect(armBaseRegion, x + bx, y + by, upperAng);
                drawSegment(armUpperRegion, bx, by, ex, ey, upperAng, armUpper);
                drawSegment(armLowerRegion, ex, ey, hx, hy, lowerAng, armLower);
                Draw.rect(armHeadRegion, x + hx + Angles.trnsx(lowerAng, 1.5f), y + hy + Angles.trnsy(lowerAng, 1.5f), lowerAng);
                Draw.rect(armJointRegion, x + bx, y + by);
                Draw.rect(armJointRegion, x + ex, y + ey);

                // welding: torch flame and plasma arc at the nozzle once the head is on target
                if(work > 0.5f && armTips[i].dst(armTargets[i]) < 4.5f && plan != null && payload == null){
                    float nx = x + hx + Angles.trnsx(lowerAng, 5.5f), ny = y + hy + Angles.trnsy(lowerAng, 5.5f);
                    float flick = 0.6f + Mathf.absin(t + i * 5f, 1.3f, 0.4f);
                    Draw.z(Layer.blockOver + 0.17f);
                    Draw.blend(Blending.additive);
                    Draw.color(weldColor, flick);
                    Fill.circle(nx, ny, 1.3f);
                    Draw.color(Color.white, flick);
                    Fill.circle(nx, ny, 0.6f);
                    Draw.blend();
                    Draw.color();
                    Drawf.light(nx, ny, 18f, weldColor, 0.75f * flick);
                    if(Mathf.chanceDelta(0.12f * work)) weldEffect.at(nx, ny, 0f, weldColor);
                }
            }
        }

        private void drawSegment(TextureRegion region, float ax, float ay, float bx, float by, float angle, float length){
            // segment sprites are horizontal with a joint cap (1.5 units) at each end
            Draw.rect(region, x + (ax + bx) / 2f, y + (ay + by) / 2f, length + 3f, region.height * region.scl() * armThickness, angle);
        }

        protected void drawTowers(float t){
            Draw.z(Layer.blockOver + 0.2f);
            for(int i = 0; i < 4; i++){
                Point2 d = Geometry.d8edge(i);
                float tx = x + d.x * towerOffset, ty = y + d.y * towerOffset;
                if(radarRegion.found()) Draw.rect(radarRegion, tx, ty, radarRot * (i % 2 == 0 ? 1f : -1f) + i * 45f);
                Drawf.light(tx, ty, 34f + 22f * work, glowColor, 0.2f + 0.45f * work * Mathf.absin(t + i * 13f, 9f, 1f));

                // subtle status glow ring around radar pit while active
                if(work > 0.05f){
                    Draw.blend(Blending.additive);
                    Draw.color(holoColor, 0.22f * work * (0.7f + Mathf.absin(t + i * 7f, 6f, 0.3f)));
                    Lines.stroke(1.1f);
                    Lines.circle(tx, ty, 9.2f);
                    Draw.blend();
                    Draw.color();
                }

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
        protected void drawAssembly(TextureRegion full, float rot, float frac, float t){
            float alpha = Mathf.clamp(0.35f + work);
            Draw.z(Layer.blockOver);

            Draw.blend(Blending.additive);
            Draw.mixcol(holoColor, 1f);
            Draw.alpha(0.18f * alpha * (0.8f + Mathf.absin(t, 4f, 0.2f)));
            Draw.rect(full, x, y, halfW * 2f, halfH * 2f, rot);
            Draw.mixcol();
            Draw.blend();

            if(frac > 0.001f){
                built.set(full);
                built.v = Mathf.lerp(full.v2, full.v, frac);
                built.height = Math.max(1, (int)(full.height * frac));
                float hBuilt = 2f * halfH * frac;
                Tmp.v1.set(0f, -halfH + hBuilt / 2f).rotate(rot).add(x, y);
                Draw.color(Color.white, alpha);
                Draw.rect(built, Tmp.v1.x, Tmp.v1.y, halfW * 2f, hBuilt, rot);
            }

            if(work > 0.01f && frac < 0.999f){
                float fy = -halfH + 2f * halfH * frac;
                Tmp.v1.set(-halfW, fy).rotate(rot).add(x, y);
                Tmp.v2.set(halfW, fy).rotate(rot).add(x, y);
                Draw.blend(Blending.additive);
                // holo-projector beams from each corner plinth to the scan-line end on the same side of the unit
                for(int i = 0; i < 4; i++){
                    Point2 d = Geometry.d8edge(i);
                    float px = d.x * armOffset, py = d.y * armOffset;
                    Tmp.v3.set(px, py).rotate(-rot);
                    Vec2 end = Tmp.v3.x >= 0f ? Tmp.v2 : Tmp.v1;
                    Draw.color(holoColor, 0.14f * work);
                    Lines.stroke(0.9f);
                    Lines.line(x + px, y + py, end.x, end.y);
                }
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
