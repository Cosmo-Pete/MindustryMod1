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
import mindustry.world.blocks.units.UnitFactory.*;

/**
 * Unit factory with animated assembly: the unit is printed layer by layer from its rear (hologram for the unbuilt part,
 * scan line at the build front), four robotic arms (region {@code <name>-arm}, hip at the region centre)
 * sweep and weld over the build pad while it works, the pad ring glows and its light segments orbit,
 * the corner cells pulse and the output marker blinks.
 */
public class OrbitalFoundry extends UnitFactory{
    /** Arm hip offset from the block centre, world units (arms sit at (+-armOffset, +-armOffset)). */
    public float armOffset = 18f;
    /** Distance from hip to the arm's claw, world units. */
    public float armReach = 12f;
    /** Angle the arm region points at when drawn unrotated (degrees). */
    public float armBaseAngle = 33.8f;
    public float armSwing = 14f, armExtend = 2.5f;
    public float padRadius = 16f;
    public float cellOffset = 26.5f;
    public Color glowColor = Color.valueOf("ffc44d");
    public Color weldColor = Color.valueOf("bfe9ff");
    public Color holoColor = Color.valueOf("7fd6ff");

    public TextureRegion armRegion;

    public Effect weldEffect = new Effect(14f, e -> {
        Draw.color(Color.white, weldColor, e.fin());
        Lines.stroke(e.fout() * 1.2f);
        Angles.randLenVectors(e.id, 5, 1f + e.fin() * 6f, (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), e.fout() * 2.5f));
        Draw.reset();
    });

    public OrbitalFoundry(String name){
        super(name);
    }

    @Override
    public void load(){
        super.load();
        armRegion = Core.atlas.find(name + "-arm");
    }

    public class OrbitalFoundryBuild extends UnitFactoryBuild{
        /** 0..1, how busy the foundry looks (eases in and out). */
        public float work;

        @Override
        public void updateTile(){
            super.updateTile();
            boolean busy = currentPlan != -1 && efficiency > 0f && payload == null;
            work = Mathf.approachDelta(work, busy ? 1f : 0f, 1f / 45f);
        }

        /** Scratch region for the already-built part of the unit. */
        private final TextureRegion built = new TextureRegion();

        @Override
        public void draw(){
            // same layering as the vanilla unit factory, but with a layer-by-layer assembly instead of the build shader
            Draw.rect(region, x, y);
            Draw.rect(outRegion, x, y, rotdeg());

            float t = Time.time;
            float frac = 0f, rot = rotdeg() - 90f, halfW = 0f, halfH = 0f;
            UnitPlan plan = currentPlan != -1 ? plans.get(currentPlan) : null;
            if(plan != null){
                frac = Mathf.clamp(progress / plan.time);
                TextureRegion full = plan.unit.fullIcon;
                halfW = full.width * full.scl() / 2f;
                halfH = full.height * full.scl() / 2f;
                drawAssembly(full, rot, frac, halfH, t);
            }

            Draw.z(Layer.blockOver);
            payRotation = rotdeg();
            drawPayload();

            Draw.z(Layer.blockOver + 0.1f);
            Draw.rect(topRegion, x, y);

            // pad glow + orbiting light segments, under the unit
            Draw.z(Layer.blockOver - 0.1f);
            Draw.blend(Blending.additive);
            float glow = 0.25f + 0.75f * work;
            Draw.color(glowColor, glow * (0.35f + Mathf.absin(t, 10f, 0.15f)));
            Lines.stroke(3f);
            Lines.circle(x, y, padRadius);
            Draw.color(glowColor, glow * 0.9f);
            Lines.stroke(1.6f);
            for(int i = 0; i < 4; i++){
                Lines.arc(x, y, padRadius - 2.5f, 0.09f, t * (0.4f + 1.6f * work) + i * 90f);
            }
            Draw.blend();

            // blinking output marker
            if(work > 0.01f || payload != null){
                Draw.z(Layer.blockOver + 0.15f);
                Draw.blend(Blending.additive);
                Draw.color(glowColor, (payload != null ? 0.8f : 0.45f * work) * Mathf.absin(t, 7f, 1f));
                Draw.rect(outRegion, x, y, rotdeg());
                Draw.blend();
            }

            // corner power cells
            for(int i = 0; i < 4; i++){
                float cx = x + Geometry.d8edge(i).x * cellOffset, cy = y + Geometry.d8edge(i).y * cellOffset;
                Drawf.light(cx, cy, 30f + 20f * work, glowColor, 0.25f + 0.5f * work * Mathf.absin(t + i * 13f, 9f, 1f));
            }

            // assembly arms: while building, each claw tracks a point sweeping along the build front
            if(armRegion.found()){
                Draw.z(Layer.blockOver + 0.2f);
                Draw.color();
                float frontY = -halfH + 2f * halfH * frac;
                for(int i = 0; i < 4; i++){
                    float hx = x + Geometry.d8edge(i).x * armOffset, hy = y + Geometry.d8edge(i).y * armOffset;
                    float phase = i * 1.7f;
                    float ang;
                    if(plan != null && work > 0.01f){
                        float sweep = Mathf.sin(t * 0.05f + phase) * halfW * 0.6f;
                        Tmp.v1.set(sweep, frontY).rotate(rot).add(x, y);
                        float aim = Angles.angle(hx, hy, Tmp.v1.x, Tmp.v1.y);
                        ang = Angles.moveToward(Angles.angle(hx, hy, x, y), aim, armSwing * 2f * work);
                    }else{
                        ang = Angles.angle(hx, hy, x, y) + Mathf.sin(t * 0.02f + phase) * 3f;
                    }
                    float ext = (0.5f + 0.5f * Mathf.sin(t * 0.07f + phase * 2f)) * armExtend * work;
                    float ax = hx + Angles.trnsx(ang, ext), ay = hy + Angles.trnsy(ang, ext);
                    Draw.rect(armRegion, ax, ay, ang - armBaseAngle);

                    // welding sparks at the claw
                    if(work > 0.5f && Mathf.chanceDelta(0.08f * work)){
                        float tipx = ax + Angles.trnsx(ang, armReach), tipy = ay + Angles.trnsy(ang, armReach);
                        weldEffect.at(tipx, tipy);
                    }
                    if(work > 0.5f){
                        float tipx = ax + Angles.trnsx(ang, armReach), tipy = ay + Angles.trnsy(ang, armReach);
                        Drawf.light(tipx, tipy, 14f, weldColor, 0.5f + Mathf.absin(t + i * 7f, 2f, 0.5f));
                    }
                }
            }

            Draw.reset();
        }

        /** Unit grows from its rear to its nose: built part solid, rest a faint hologram, a bright scan line at the front. */
        protected void drawAssembly(TextureRegion full, float rot, float frac, float halfH, float t){
            float alpha = Mathf.clamp(0.35f + work);
            Draw.z(Layer.blockOver);

            // hologram of the whole unit
            Draw.blend(Blending.additive);
            Draw.mixcol(holoColor, 1f);
            Draw.alpha(0.18f * alpha * (0.8f + Mathf.absin(t, 4f, 0.2f)));
            Draw.rect(full, x, y, rot);
            Draw.mixcol();
            Draw.blend();

            // built part (rear of the sprite = bottom rows of the texture)
            if(frac > 0.001f){
                built.set(full);
                built.v = Mathf.lerp(full.v2, full.v, frac);
                built.height = Math.max(1, (int)(full.height * frac));
                float hBuilt = 2f * halfH * frac;
                Tmp.v1.set(0f, -halfH + hBuilt / 2f).rotate(rot).add(x, y);
                Draw.color(Color.white, alpha);
                Draw.rect(built, Tmp.v1.x, Tmp.v1.y, full.width * full.scl(), hBuilt, rot);
            }

            // scan line at the build front
            if(work > 0.01f && frac < 0.999f){
                float halfW = full.width * full.scl() / 2f;
                float fy = -halfH + 2f * halfH * frac;
                Tmp.v1.set(-halfW, fy).rotate(rot).add(x, y);
                Tmp.v2.set(halfW, fy).rotate(rot).add(x, y);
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
