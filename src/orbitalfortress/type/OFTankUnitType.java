package orbitalfortress.type;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.util.*;
import mindustry.entities.*;
import mindustry.gen.*;
import mindustry.type.unit.*;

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
    public void update(Unit unit){
        super.update(unit);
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
