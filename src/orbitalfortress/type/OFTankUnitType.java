package orbitalfortress.type;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.util.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.graphics.*;
import mindustry.gen.*;
import mindustry.type.unit.*;

import static mindustry.Vars.*;

/**
 * Tank with scrolling treads drawn from pre-rendered frames.
 * <p>
 * Each {@link TreadAnim} is a rectangle of the body sprite (centre in world units, x right / y forward) whose
 * frames are loaded from {@code <unit>-tread<index>-<frame>}. Frames are the tread pattern scrolled 1 px at a time,
 * so they loop seamlessly; the frame follows the distance the tank has driven.
 * <p>
 * Also: {@link Spinner}s (parts that rotate continuously, e.g. radar dishes, region {@code <unit>-<suffix>})
 * and exhaust points that puff smoke while the tank drives.
 */
public class OFTankUnitType extends TankUnitType{
    private static final Color
        trackCleatColor = Color.valueOf("1b1d24"),
        debrisGold = Color.valueOf("e8b634"),
        debrisSilver = Color.valueOf("d9dee4"),
        debrisSpark = Color.valueOf("ffb33f"),
        exhaustHot = Color.valueOf("ffb33f"),
        exhaustSmoke = Color.valueOf("6d727c"),
        radarArcColor = Color.valueOf("8fd8ff");

    public TreadAnim[] treadAnims = {};
    /** Sprite pixels the tread pattern scrolls per world unit driven. */
    public float treadScrollSpeed = 1f;

    public Spinner[] spinners = {};
    /** Rear contact points of the treads (world units, right side; mirrored): dust and track marks while driving. */
    public Vec2[] trackPoints = {};
    public float trackWidth = 6f, trackInterval = 7f;
    /** How many debris shards and secondary explosions when the tank is destroyed. */
    public int debrisCount = 18, secondaryExplosions = 5;

    private Float boxedTrackWidth;

    /** Twin-ribbed tread marks pressed into the ground; they fade out slowly. */
    public Effect trackEffect = new Effect(60f * 8f, e -> {
        float w = e.data instanceof Float fw ? fw : 6f;
        Draw.color(Color.black, 0.24f * e.fout());
        Fill.rect(e.x, e.y, w, 2.4f, e.rotation);
        Draw.color(trackCleatColor, 0.22f * e.fout());
        Tmp.v1.trns(e.rotation, w * 0.28f, 0f);
        Fill.rect(e.x + Tmp.v1.x, e.y + Tmp.v1.y, w * 0.34f, 1.3f, e.rotation);
        Fill.rect(e.x - Tmp.v1.x, e.y - Tmp.v1.y, w * 0.34f, 1.3f, e.rotation);
        Draw.reset();
    }).layer(Layer.debris - 0.5f);

    public Effect debrisEffect = new Effect(120f, 420f, e -> {
        Angles.randLenVectors(e.id, (int)e.rotation, 6f + e.finpow() * 76f, (x, y) -> {
            float size = 1.6f + Mathf.randomSeed(e.id + (long)(x * 31f), 0f, 2.8f);
            boolean gold = Mathf.randomSeed(e.id + (long)(y * 17f)) < 0.35f;
            Draw.color(gold ? debrisGold : debrisSilver, Color.darkGray, e.fin());
            Draw.alpha(e.fout());
            float ang = e.time * (5f + Mathf.randomSeed(e.id + (long)x, 4f)) + x * 10f;
            Fill.rect(e.x + x, e.y + y, size * 1.5f * e.fout() + 0.5f, size * 0.9f * e.fout() + 0.4f, ang);
        });
        Draw.blend(Blending.additive);
        Draw.color(debrisSpark, 0.55f * e.fout());
        Angles.randLenVectors(e.id + 77, Math.max(6, (int)(e.rotation * 0.5f)), 8f + e.finpow() * 55f, (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 4.5f * e.fout()));
        Draw.blend();
        Draw.reset();
    });
    /** Exhaust outlets (world units, x right / y forward); smoke drifts backward while moving. */
    public Vec2[] exhausts = {};
    public float exhaustChance = 0.25f;

    public Effect exhaustEffect = new Effect(60f, e -> {
        Draw.color(exhaustHot, exhaustSmoke, Mathf.clamp(e.fin() * 3.5f));
        Draw.alpha(0.55f * e.fout());
        Angles.randLenVectors(e.id, 3, 1.2f + e.finpow() * 8.5f, e.rotation, 24f, (x, y) ->
            Fill.circle(e.x + x, e.y + y, 0.8f + e.fin() * 2.9f));
        Draw.reset();
    });

    public static class Spinner{
        public String suffix;
        public float x, y, speed;
        public TextureRegion region;

        public Spinner(String suffix, float x, float y, float speed){
            this.suffix = suffix;
            this.x = x;
            this.y = y;
            this.speed = speed;
        }
    }

    public static class TreadAnim{
        public float x, y;
        public int frames;
        public TextureRegion[] regions;

        public TreadAnim(float x, float y, int frames){
            this.x = x;
            this.y = y;
            this.frames = frames;
        }
    }

    public OFTankUnitType(String name){
        super(name);
    }

    @Override
    public void init(){
        super.init();
        boxedTrackWidth = trackWidth;
    }

    @Override
    public void load(){
        super.load();
        for(int i = 0; i < treadAnims.length; i++){
            TreadAnim anim = treadAnims[i];
            anim.regions = new TextureRegion[anim.frames];
            for(int f = 0; f < anim.frames; f++){
                anim.regions[f] = Core.atlas.find(name + "-tread" + i + "-" + f);
            }
        }
        for(Spinner sp : spinners){
            sp.region = Core.atlas.find(name + "-" + sp.suffix);
        }
    }

    @Override
    public void killed(Unit unit){
        super.killed(unit);
        if(headless) return;
        debrisEffect.at(unit.x, unit.y, debrisCount);
        // a chain of secondary explosions across the wreck
        for(int i = 0; i < secondaryExplosions; i++){
            float delay = 8f + i * Mathf.random(8f, 16f);
            float ox = Mathf.range(hitSize * 0.45f), oy = Mathf.range(hitSize * 0.45f), x = unit.x, y = unit.y;
            Time.run(delay, () -> {
                Fx.blastExplosion.at(x + ox, y + oy);
                Fx.fireSmoke.at(x + ox, y + oy);
                Effect.shake(2.5f, 10f, x + ox, y + oy);
                Sounds.explosion.at(x + ox, y + oy, Mathf.random(0.8f, 1.1f), 0.6f);
            });
        }
    }

    @Override
    public void update(Unit unit){
        super.update(unit);
        boolean visible = !headless && (player == null || !unit.inFogTo(player.team()));
        if(visible && trackPoints.length > 0 && unit.moving()){
            float dist = unit instanceof Tankc tank ? tank.treadTime() : Time.time;
            int step = (int)(dist / trackInterval);
            if(step != (int)((dist - unit.deltaLen()) / trackInterval)){
                for(Vec2 p : trackPoints){
                    for(int side : Mathf.signs){
                        Tmp.v1.set(p.x * side, p.y).rotate(unit.rotation - 90f).add(unit);
                        trackEffect.at(Tmp.v1.x, Tmp.v1.y, unit.rotation, boxedTrackWidth);
                        if(Mathf.chance(0.5f)) Effect.floorDustAngle(treadEffect, Tmp.v1.x, Tmp.v1.y, unit.rotation + 180f);
                    }
                }
            }
        }
        if(visible && exhausts.length > 0 && Mathf.chanceDelta(unit.moving() ? exhaustChance : exhaustChance * 0.16f)){
            Vec2 ex = exhausts[Mathf.random(exhausts.length - 1)];
            Tmp.v1.set(ex).rotate(unit.rotation - 90f).add(unit);
            exhaustEffect.at(Tmp.v1.x, Tmp.v1.y, unit.rotation + 180f);
        }
    }

    @Override
    public void drawBody(Unit unit){
        super.drawBody(unit);
        if(treadAnims.length == 0 || !(unit instanceof Tankc tank)) return;

        // treads scroll backward as the tank drives forward
        int step = (int)(tank.treadTime() * treadScrollSpeed);
        applyColor(unit);
        for(TreadAnim anim : treadAnims){
            int frame = Math.floorMod(-step, anim.frames);
            TextureRegion region = anim.regions[frame];
            if(!region.found()) continue;
            Tmp.v1.set(anim.x, anim.y).rotate(unit.rotation - 90f).add(unit);
            Draw.rect(region, Tmp.v1.x, Tmp.v1.y, unit.rotation - 90f);
        }
        Draw.reset();
    }

    @Override
    public void draw(Unit unit){
        float z = Draw.z();
        super.draw(unit);
        if(player != null && unit.inFogTo(player.team())){
            Draw.z(z);
            return;
        }
        if(unit.isAdded()) Draw.z(groundLayer + 0.02f);
        applyColor(unit);
        for(Spinner sp : spinners){
            if(sp.region == null || !sp.region.found()) continue;
            Tmp.v1.set(sp.x, sp.y).rotate(unit.rotation - 90f).add(unit);
            float spinAng = unit.rotation - 90f + Time.time * sp.speed + unit.id * 37f;
            Draw.rect(sp.region, Tmp.v1.x, Tmp.v1.y, spinAng);
            // subtle sweeping radar scan arc
            Draw.blend(Blending.additive);
            Draw.color(radarArcColor, 0.22f + 0.12f * Mathf.absin(Time.time, 8f, 1f));
            Lines.stroke(1.1f);
            Lines.arc(Tmp.v1.x, Tmp.v1.y, 10.5f, 0.22f, spinAng + 50f);
            Draw.blend();
            applyColor(unit);
        }
        drawExhaustGlow(unit);
        Draw.reset();
        Draw.z(z);
    }

    /** Engine glow in the exhaust outlets: dim while idling, bright and flickering while the tank drives. */
    protected void drawExhaustGlow(Unit unit){
        if(exhausts.length == 0 || !unit.isAdded()) return;
        float power = Mathf.clamp(unit.vel.len() / Math.max(speed, 0.01f));
        Draw.blend(Blending.additive);
        for(int i = 0; i < exhausts.length; i++){
            Vec2 ex = exhausts[i];
            Tmp.v1.set(ex).rotate(unit.rotation - 90f).add(unit);
            float flicker = Mathf.absin(Time.time + i * 13f + unit.id, 2.5f, 0.25f);
            float a = 0.28f + 0.5f * power + flicker * (0.3f + power);
            Draw.color(exhaustHot, Mathf.clamp(a * 0.55f));
            Fill.circle(Tmp.v1.x, Tmp.v1.y, 2.2f + 1.6f * power);
            Draw.color(Color.white, Mathf.clamp(a * 0.45f));
            Fill.circle(Tmp.v1.x, Tmp.v1.y, 0.9f + 0.6f * power);
            Drawf.light(Tmp.v1.x, Tmp.v1.y, 14f + 14f * power, exhaustHot, 0.35f + 0.4f * power);
        }
        Draw.blend();
        Draw.color();
    }
}
