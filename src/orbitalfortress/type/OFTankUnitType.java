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
    public TreadAnim[] treadAnims = {};
    /** Sprite pixels the tread pattern scrolls per world unit driven. */
    public float treadScrollSpeed = 1f;

    public Spinner[] spinners = {};
    /** Rear contact points of the treads (world units, right side; mirrored): dust and track marks while driving. */
    public Vec2[] trackPoints = {};
    public float trackWidth = 6f, trackInterval = 7f;
    /** How many debris shards and secondary explosions when the tank is destroyed. */
    public int debrisCount = 18, secondaryExplosions = 5;

    /** Dark tread marks pressed into the ground; they fade out slowly. */
    public Effect trackEffect = new Effect(60f * 7f, e -> {
        Draw.color(Color.black);
        Draw.alpha(0.22f * e.fout());
        Fill.rect(e.x, e.y, e.data instanceof Float w ? w : 6f, 2.2f, e.rotation);
        Draw.reset();
    }).layer(Layer.debris - 0.5f);

    public Effect debrisEffect = new Effect(110f, 400f, e -> {
        Angles.randLenVectors(e.id, (int)e.rotation, 6f + e.finpow() * 70f, (x, y) -> {
            float size = 1.4f + Mathf.randomSeed(e.id + (long)(x * 31f), 0f, 2.6f);
            Draw.color(Mathf.randomSeed(e.id + (long)(y * 17f)) < 0.35f ? Color.valueOf("e8b634") : Color.valueOf("d9dee4"), Color.darkGray, e.fin());
            Draw.alpha(e.fout());
            Fill.square(e.x + x, e.y + y, size * e.fout() + 0.4f, e.time * 6f + x * 10f);
        });
        Draw.reset();
    });
    /** Exhaust outlets (world units, x right / y forward); smoke drifts backward while moving. */
    public Vec2[] exhausts = {};
    public float exhaustChance = 0.25f;

    public Effect exhaustEffect = new Effect(55f, e -> {
        Draw.color(Color.valueOf("5c5f66"), Color.valueOf("a7abb3"), e.fin());
        Draw.alpha(0.55f * e.fout());
        Angles.randLenVectors(e.id, 2, 1f + e.finpow() * 7f, e.rotation, 20f, (x, y) ->
            Fill.circle(e.x + x, e.y + y, 0.8f + e.fin() * 2.6f));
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
        if(!headless && trackPoints.length > 0 && unit.moving() && !unit.inFogTo(mindustry.Vars.player.team())){
            float dist = unit instanceof Tankc tank ? tank.treadTime() : Time.time;
            int step = (int)(dist / trackInterval);
            if(step != (int)((dist - unit.deltaLen()) / trackInterval)){
                for(Vec2 p : trackPoints){
                    for(int side : Mathf.signs){
                        Tmp.v1.set(p.x * side, p.y).rotate(unit.rotation - 90f).add(unit);
                        trackEffect.at(Tmp.v1.x, Tmp.v1.y, unit.rotation, (Object)trackWidth);
                        if(Mathf.chance(0.5f)) Effect.floorDustAngle(treadEffect, Tmp.v1.x, Tmp.v1.y, unit.rotation + 180f);
                    }
                }
            }
        }
        if(exhausts.length > 0 && unit.moving() && Mathf.chanceDelta(exhaustChance)){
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
        super.draw(unit);
        if(spinners.length == 0) return;
        float z = Draw.z();
        applyColor(unit);
        for(Spinner sp : spinners){
            if(sp.region == null || !sp.region.found()) continue;
            Tmp.v1.set(sp.x, sp.y).rotate(unit.rotation - 90f).add(unit);
            Draw.rect(sp.region, Tmp.v1.x, Tmp.v1.y, unit.rotation - 90f + Time.time * sp.speed + unit.id * 37f);
        }
        Draw.reset();
        Draw.z(z);
    }
}
