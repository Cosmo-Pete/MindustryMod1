package orbitalfortress.type;

import arc.*;
import arc.graphics.g2d.*;
import arc.util.*;
import mindustry.gen.*;
import mindustry.type.unit.*;

/**
 * Tank with scrolling treads drawn from pre-rendered frames.
 * <p>
 * Each {@link TreadAnim} is a rectangle of the body sprite (centre in world units, x right / y forward) whose
 * frames are loaded from {@code <unit>-tread<index>-<frame>}. Frames are the tread pattern scrolled 1 px at a time,
 * so they loop seamlessly; the frame follows the distance the tank has driven.
 */
public class OFTankUnitType extends TankUnitType{
    public TreadAnim[] treadAnims = {};
    /** Sprite pixels the tread pattern scrolls per world unit driven. */
    public float treadScrollSpeed = 1f;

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
}
