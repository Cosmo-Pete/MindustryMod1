package orbitalfortress.type;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;

/**
 * Tank whose main weapon (index 0) is a rail cannon fixed along the hull: the hull turns to aim it, the rail slot
 * glows up as the cannon recharges and flashes white when it fires.
 */
public class RailTankUnitType extends OFTankUnitType{
    /** Rail slot from railStart to railEnd along the hull axis (world units, forward = +). */
    public float railStart = -16f, railEnd = 18f, railWidth = 1.6f;
    public Color railColor = Color.valueOf("8fd8ff"), railFlashColor = Color.white;

    /** The rail is fixed along the hull, so the hull itself turns toward the main weapon's target (degrees/tick). */
    public float aimTurnSpeed = 0.9f;

    public RailTankUnitType(String name){
        super(name);
    }

    @Override
    public void update(Unit unit){
        super.update(unit);
        if(unit.mounts.length == 0) return;
        WeaponMount main = unit.mounts[0];
        if(main.shoot){
            unit.rotation = Angles.moveToward(unit.rotation, Angles.angle(unit.x, unit.y, main.aimX, main.aimY), aimTurnSpeed * Time.delta);
        }
    }

    @Override
    public void draw(Unit unit){
        super.draw(unit);
        if(unit.mounts.length == 0) return;

        WeaponMount main = unit.mounts[0];
        float reload = main.weapon.reload;
        float charged = 1f - Mathf.clamp(main.reload / reload); // 0 right after a shot, 1 when ready
        float flash = Mathf.clamp((main.reload / reload - 0.85f) / 0.15f); // brief flash right after firing

        Draw.z(Layer.effect - 1f);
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

        if(flash > 0f){
            Tmp.v2.trns(unit.rotation, railEnd).add(unit);
            Draw.color(railFlashColor, flash);
            Lines.stroke(railWidth * 3.5f * flash);
            Lines.line(Tmp.v1.x, Tmp.v1.y, Tmp.v2.x, Tmp.v2.y);
        }
        Draw.blend();
        Draw.reset();

        Drawf.light(Tmp.v2.x, Tmp.v2.y, 40f, railColor, 0.6f * charged + flash);
    }
}
