package orbitalfortress.type;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.util.*;
import mindustry.entities.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.content.*;
import orbitalfortress.content.*;

import java.util.*;

import static mindustry.Vars.*;

/**
 * A tank that anchors itself before firing its main weapon (weapon index 0).
 * <ul>
 *     <li>While the main weapon warms up, charges or fires, the tank cannot move.</li>
 *     <li>While the main weapon's continuous bullet is active, lightning arcs out of the anchors
 *     and fires are left along the beam.</li>
 *     <li>When the beam ends, the anchors vent a shockwave that knocks back, damages and slows nearby enemies.</li>
 *     <li>When the anchors bite into the ground, dust bursts out at every foot; the reactor glows softly while idle.</li>
 * </ul>
 */
public class SiegeTankUnitType extends OFTankUnitType{
    /** Anchor foot positions (world units, x right / y forward) of the right side; mirrored for the left side. */
    public Vec2[] anchorFeet = {};
    /** Distance along the main weapon's barrel (from its mount) where the charge glow sits. */
    public float reactorY = 0f;
    /** Hull turn speed (degrees/tick) while anchored. */
    public float anchoredTurnSpeed = 0.4f;

    public Color energyColor = Color.valueOf("ffd37f");
    public Color lightningColor = Color.valueOf("c9f0ff");

    public float lightningChance = 0.12f, lightningDamage = 45f;
    public int lightningLength = 9;
    public float fireChance = 0.08f;

    public float shockwaveRadius = 15f * 8f, shockwaveDamage = 350f, shockwaveForce = 20f;
    public float shockwaveSlowDuration = 60f * 4f;

    public Effect shockwaveEffect = new Effect(45f, 300f, e -> {
        Draw.color(Color.valueOf("ffd37f"), Color.valueOf("c9f0ff"), e.fin());
        Lines.stroke(8f * e.fout());
        Lines.circle(e.x, e.y, e.rotation * e.finpow());
        Draw.alpha(0.25f * e.fout());
        Fill.circle(e.x, e.y, e.rotation * e.finpow());
        Draw.reset();
    });

    /** Per-unit anchor state. Weak keys, so dead units are dropped automatically. */
    protected final Map<Unit, AnchorState> states = new WeakHashMap<>();

    protected static class AnchorState{
        boolean beamActive, planted;
        /** Player-controlled only: the anchor mode the player picked, and the deploy progress (0 = driving, 1 = anchored). */
        boolean playerAnchor;
        float deploy;
    }

    /** How fast the anchors deploy / retract in player mode (fraction per tick; 1/80 = about 1.3 s). */
    public float deploySpeed = 1f / 80f;

    public SiegeTankUnitType(String name){
        super(name);
    }

    public boolean isAnchored(Unit unit){
        if(unit.mounts.length == 0) return false;
        WeaponMount main = unit.mounts[0];
        if(main.charging || main.bullet != null) return true;
        if(unit.isPlayer()){
            AnchorState state = states.get(unit);
            return state != null && state.deploy > 0.02f;
        }
        return main.warmup > 0.05f;
    }

    /** Anchor mode a player picked for this unit (only used while a player controls it). */
    public boolean getPlayerAnchor(Unit unit){
        AnchorState state = states.get(unit);
        return state != null && state.playerAnchor;
    }

    public void setPlayerAnchor(Unit unit, boolean anchored){
        states.computeIfAbsent(unit, u -> new AnchorState()).playerAnchor = anchored;
    }

    @Override
    public void update(Unit unit){
        super.update(unit);
        if(unit.mounts.length == 0) return;

        AnchorState state = states.computeIfAbsent(unit, u -> new AnchorState());
        WeaponMount main = unit.mounts[0];

        if(unit.isPlayer()){
            // Player mode: the player switches between driving and anchored (see OFControls).
            // Driving: the main weapon is locked (warmup held at 0, below its minWarmup).
            // Anchored: the legs stay planted even without shooting; the beam fires when the player shoots.
            state.deploy = Mathf.approachDelta(state.deploy, state.playerAnchor ? 1f : 0f, deploySpeed);
            if(!main.charging && main.bullet == null){
                main.warmup = state.deploy;
                // driving requested: no new shot may start, even while the legs are still retracting
                // (a charge or beam already in progress finishes first, then the legs come up)
                if(!state.playerAnchor) main.reload = Math.max(main.reload, 1f);
            }
        }else{
            state.deploy = main.warmup;
            state.playerAnchor = false;
        }

        boolean anchored = isAnchored(unit);

        if(anchored){
            unit.apply(OFStatusEffects.anchored, 10f);
            unit.vel.setZero();

            // The anchored status also stops normal turning, so slowly traverse the hull toward the target here,
            // so the main weapon (which has a limited rotation arc) can bring its beam on target.
            if(main.shoot && anchoredTurnSpeed > 0f){
                float targetAngle = Angles.angle(unit.x, unit.y, main.aimX, main.aimY);
                unit.rotation = Angles.moveToward(unit.rotation, targetAngle, anchoredTurnSpeed * Time.delta);
            }
        }

        // anchors bite into the ground: dust at every foot
        boolean planted = main.warmup > 0.9f;
        if(planted && !state.planted && !headless){
            for(Vec2 foot : anchorFeet){
                for(int side : Mathf.signs){
                    Tmp.v1.set(foot.x * side, foot.y).rotate(unit.rotation - 90f).add(unit);
                    Fx.landShock.at(Tmp.v1.x, Tmp.v1.y);
                    Fx.unitLandSmall.at(Tmp.v1.x, Tmp.v1.y, 0f, floorColor(Tmp.v1.x, Tmp.v1.y));
                }
            }
            Effect.shake(3f, 20f, unit);
        }
        state.planted = planted;

        boolean beamActive = main.bullet != null;
        if(beamActive){
            updateBeamEffects(unit, main);
        }

        // Firing ends -> the anchors vent the excess energy as a shockwave.
        // (Done when the beam stops rather than when the legs retract: the legs only retract once no enemy
        // is in weapon range, so a shockwave at that moment would never hit anything.)
        if(state.beamActive && !beamActive){
            shockwave(unit);
        }
        state.beamActive = beamActive;
    }

    protected void updateBeamEffects(Unit unit, WeaponMount main){
        // electric discharges out of the anchors (they ground the excess energy)
        if(anchorFeet.length > 0 && Mathf.chanceDelta(lightningChance)){
            Vec2 foot = anchorFeet[Mathf.random(anchorFeet.length - 1)];
            float side = Mathf.randomSign();
            Tmp.v1.set(foot.x * side, foot.y).rotate(unit.rotation - 90f).add(unit);
            float angle = unit.rotation - 90f + (side > 0 ? 0f : 180f) + Mathf.range(70f);
            Lightning.create(unit.team, lightningColor, lightningDamage, Tmp.v1.x, Tmp.v1.y, angle, lightningLength + Mathf.random(5));
        }

        // molten trail: leave fires along the beam
        Bullet beam = main.bullet;
        if(Mathf.chanceDelta(fireChance)){
            float len = Mathf.random(Mathf.dst(beam.x, beam.y, beam.aimX, beam.aimY));
            Tmp.v2.trns(beam.rotation(), len).add(beam.x, beam.y);
            var tile = world.tileWorld(Tmp.v2.x, Tmp.v2.y);
            if(tile != null) Fires.create(tile);
        }
    }

    protected void shockwave(Unit unit){
        shockwaveEffect.at(unit.x, unit.y, shockwaveRadius);
        Effect.shake(6f, 30f, unit);
        Units.nearbyEnemies(unit.team, unit.x, unit.y, shockwaveRadius, other -> {
            float dst = other.dst(unit);
            float power = 1f - Mathf.clamp(dst / shockwaveRadius);
            Tmp.v1.set(other).sub(unit).setLength(shockwaveForce * (0.5f + power) * 60f);
            other.impulse(Tmp.v1);
            other.damage(shockwaveDamage * (0.4f + 0.6f * power));
            other.apply(mindustry.content.StatusEffects.slow, shockwaveSlowDuration);
        });
    }

    @Override
    public void draw(Unit unit){
        super.draw(unit);
        if(unit.mounts.length == 0) return;

        WeaponMount main = unit.mounts[0];
        // idle: soft breathing glow; charging: grows; firing: full
        float idle = 0.12f + Mathf.absin(Time.time, 25f, 0.08f);
        float glow = main.bullet != null ? 1f : Math.max(idle, main.charge);
        if(glow > 0.001f){
            // follow the main weapon: mount position, then along its current aim
            float aim = unit.rotation + (main.weapon.rotate ? main.rotation : main.weapon.baseRotation);
            Tmp.v1.trns(unit.rotation - 90f, main.weapon.x, main.weapon.y).add(unit);
            Tmp.v1.add(Tmp.v2.trns(aim, reactorY));
            float pulse = 1f + Mathf.absin(Time.time, 3f, 0.15f);
            Draw.z(Layer.effect);
            Draw.blend(Blending.additive);
            Draw.color(energyColor, glow * 0.8f);
            Fill.circle(Tmp.v1.x, Tmp.v1.y, (4f + 10f * glow) * pulse);
            Draw.color(Color.white, glow * 0.9f);
            Fill.circle(Tmp.v1.x, Tmp.v1.y, (2f + 5f * glow) * pulse);
            Draw.blend();
            Draw.reset();
            Drawf.light(Tmp.v1.x, Tmp.v1.y, 60f + 80f * glow, energyColor, 0.8f * glow);
        }
    }

    private static Color floorColor(float x, float y){
        var tile = world.tileWorld(x, y);
        return tile == null ? Color.gray : tile.floor().mapColor;
    }
}
