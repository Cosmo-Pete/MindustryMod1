package orbitalfortress.type;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.entities.*;
import mindustry.entities.abilities.*;
import mindustry.gen.*;

/** Force field that only runs while its {@link SiegeTankUnitType} is anchored; caches shield capacity across repositions. */
public class AnchoredForceFieldAbility extends ForceFieldAbility{
    private boolean prevAnchored;
    private float cachedShield = -1f;

    public static final Effect shieldToggleEffect = new Effect(24f, 220f, e -> {
        Draw.color(e.color, Color.white, 0.35f * e.fout());
        Lines.stroke(2.2f * e.fout());
        Lines.poly(e.x, e.y, 6, e.rotation * (0.75f + 0.3f * e.finpow()));
        Draw.reset();
    });

    public AnchoredForceFieldAbility(float radius, float regen, float max, float cooldown, int sides, float rotation){
        super(radius, regen, max, cooldown, sides, rotation);
    }

    @Override
    public void created(Unit unit){
        super.created(unit);
        // start unshielded until anchored (preserve full capacity in cachedShield)
        cachedShield = unit.shield;
        unit.shield = 0f;
        radiusScale = 0f;
    }

    @Override
    public void update(Unit unit){
        boolean anchored = unit.type instanceof SiegeTankUnitType type && type.isAnchored(unit);
        if(anchored && !prevAnchored){
            unit.shield = Math.min(scaledMax(unit), cachedShield >= 0f ? cachedShield : scaledMax(unit));
            wasBroken = unit.shield <= 0f;
            if(!mindustry.Vars.headless){
                shieldToggleEffect.at(unit.x, unit.y, radius, unit.team.color);
                Sounds.shieldWave.at(unit.x, unit.y, 1f, 0.5f);
            }
        }else if(!anchored && prevAnchored){
            cachedShield = unit.shield;
            unit.shield = 0f;
            radiusScale = 0f;
        }
        prevAnchored = anchored;

        if(anchored){
            super.update(unit);
            cachedShield = unit.shield;
        }else{
            unit.shield = 0f;
            radiusScale = Mathf.lerpDelta(radiusScale, 0f, 0.15f);
            wasBroken = true;
        }
    }

    @Override
    public void draw(Unit unit){
        if(unit.type instanceof SiegeTankUnitType type && type.isAnchored(unit)){
            super.draw(unit);
        }
    }
}
