package orbitalfortress.type;

import arc.math.*;
import arc.util.*;
import mindustry.entities.abilities.*;
import mindustry.gen.*;

/** Force field that only runs while its {@link SiegeTankUnitType} is anchored; it fades out quickly once the tank drives. */
public class AnchoredForceFieldAbility extends ForceFieldAbility{

    public AnchoredForceFieldAbility(float radius, float regen, float max, float cooldown, int sides, float rotation){
        super(radius, regen, max, cooldown, sides, rotation);
    }

    @Override
    public void update(Unit unit){
        if(unit.type instanceof SiegeTankUnitType type && type.isAnchored(unit)){
            super.update(unit);
        }else{
            // collapse the field while driving (no break effect: it is switched off, not broken)
            unit.shield = Math.max(0f, unit.shield - max / 40f * Time.delta);
            radiusScale = Mathf.lerpDelta(radiusScale, 0f, 0.15f);
            wasBroken = true;
        }
    }
}
