package orbitalfortress.type;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.world.meta.*;

import static mindustry.Vars.*;

/**
 * Siege tank whose main weapon (index 0) is a rail cannon fixed along the hull: it anchors, the leg hydraulics turn
 * the hull to aim, the rail slot glows up as the cannon recharges and flashes white when it fires.
 */
public class RailTankUnitType extends SiegeTankUnitType{
    /** Rail slot from railStart to railEnd along the hull axis (world units, forward = +). */
    public float railStart = -16f, railEnd = 18f, railWidth = 1.6f;
    public Color railColor = Color.valueOf("8fd8ff"), railFlashColor = Color.white;

    public RailTankUnitType(String name){
        super(name);
        // the rail is fixed in the hull: once anchored, the leg hydraulics turn the hull to aim it
        reactorGlow = false;
        shockwaveOnBeamEnd = false;
        anchoredTurnSpeed = 0.9f;
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.add(Stat.range, Core.bundle.format("orbital-rail-fortress.stat.radar-sight", (int)fogRadius));
    }

    @Override
    public void draw(Unit unit){
        float prevZ = Draw.z();
        super.draw(unit);
        if(unit.mounts.length == 0 || (player != null && unit.inFogTo(player.team()))){
            Draw.z(prevZ);
            return;
        }

        WeaponMount main = unit.mounts[0];
        float reload = main.weapon.reload;
        float charged = 1f - Mathf.clamp(main.reload / reload); // 0 right after a shot, 1 when ready
        float flash = Mathf.clamp((main.reload / reload - 0.85f) / 0.15f); // brief flash right after firing

        Draw.z(unit.isAdded() ? Layer.effect - 1f : Layer.blockOver + 0.01f);
        Draw.blend(Blending.additive);
        float pulse = charged >= 0.999f ? 0.8f + Mathf.absin(Time.time, 6f, 0.2f) : 1f;
        float filled = Mathf.lerp(railStart, railEnd, charged);
        Tmp.v1.trns(unit.rotation, railStart).add(unit);
        Tmp.v2.trns(unit.rotation, filled).add(unit);
        Draw.color(railColor, 0.55f * pulse);
        Lines.stroke(railWidth * 2.2f);
        Lines.line(Tmp.v1.x, Tmp.v1.y, Tmp.v2.x, Tmp.v2.y);
        Draw.color(Color.white, 0.5f * pulse);
        Lines.stroke(railWidth * 0.8f);
        Lines.line(Tmp.v1.x, Tmp.v1.y, Tmp.v2.x, Tmp.v2.y);

        // traveling charge nodes moving forward along the energized rail
        if(charged > 0.25f){
            for(int i = 0; i < 3; i++){
                float p = ((Time.time * 0.03f + i / 3f) % 1f) * charged;
                float nodePos = Mathf.lerp(railStart, railEnd, p);
                Tmp.v3.trns(unit.rotation, nodePos).add(unit);
                Draw.color(Color.white, 0.65f * charged);
                Fill.circle(Tmp.v3.x, Tmp.v3.y, railWidth * 1.15f);
            }
        }
        // muzzle ready bloom
        if(charged >= 0.99f){
            Tmp.v3.trns(unit.rotation, railEnd).add(unit);
            Draw.color(railColor, 0.45f * pulse);
            Fill.circle(Tmp.v3.x, Tmp.v3.y, railWidth * 2.2f);
        }

        if(flash > 0f){
            Tmp.v2.trns(unit.rotation, railEnd).add(unit);
            Draw.color(railFlashColor, flash);
            Lines.stroke(railWidth * 3.8f * flash);
            Lines.line(Tmp.v1.x, Tmp.v1.y, Tmp.v2.x, Tmp.v2.y);
            Fill.circle(Tmp.v2.x, Tmp.v2.y, railWidth * 3.2f * flash);
        }
        Draw.blend();
        Draw.reset();

        Drawf.light(Tmp.v2.x, Tmp.v2.y, 40f, railColor, 0.6f * charged + flash);
        Draw.z(prevZ);
    }
}
