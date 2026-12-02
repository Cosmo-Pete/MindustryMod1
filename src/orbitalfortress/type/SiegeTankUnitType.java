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
import orbitalfortress.entities.*;

import java.util.*;

import static mindustry.Vars.*;

/**
 * A tank that anchors itself before firing its main weapon (weapon index 0, normally a {@link SiegeWeapon}).
 * <ul>
 *     <li>While the main weapon warms up, charges or fires, the tank cannot move. Under AI control it anchors on its
 *     own when a target is in range; a player switches between driving and anchored mode (see OFControls).</li>
 *     <li>Optional: main turret locked forward while driving ({@link #lockMainForward}), force field only while
 *     anchored ({@link AnchoredForceFieldAbility}), shockwave after the beam or after every salvo, steam from vents.</li>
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
    /** Hull turn speed (degrees/tick) while anchored (0 = the hull does not turn; the turret aims). */
    public float anchoredTurnSpeed = 0.4f;
    /** Draw a glow at the main weapon's muzzle (idle breathing, grows with the charge, full while a beam fires). */
    public boolean reactorGlow = true;
    /** Hold the main turret pointing forward while driving. */
    public boolean lockMainForward = false;
    /** When to release the shockwave: when a continuous beam ends, and/or after every main-weapon salvo. */
    public boolean shockwaveOnBeamEnd = true, shockwaveOnSalvo = false;
    /** Ticks after the first shot of a salvo until its shockwave (lets the whole salvo leave the barrels first). */
    public float salvoShockwaveDelay = 30f;
    /** Steam vents (world units, x right / y forward; mirrored) that puff after every main-weapon shot. */
    public Vec2[] shotVents = {};

    public Effect ventSteamEffect = new Effect(60f, e -> {
        Draw.color(Color.white, Color.lightGray, e.fin());
        Draw.alpha(0.55f * e.fout());
        Angles.randLenVectors(e.id, 4, 2f + e.finpow() * 12f, e.rotation, 30f, (x, y) ->
            Fill.circle(e.x + x, e.y + y, 1.4f + e.fin() * 3.6f));
        Draw.reset();
    });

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
    /** Played when the legs plant (set in content, e.g. OFSounds.anchor). */
    public arc.audio.Sound anchorSound = Sounds.none;

    public SiegeTankUnitType(String name){
        super(name);
    }

    public boolean isAnchored(Unit unit){
        if(unit.mounts.length == 0) return false;
        WeaponMount main = unit.mounts[0];
        if(main.charging || beamActive(main)) return true;
        if(unit.isPlayer()){
            AnchorState state = states.get(unit);
            return state != null && state.deploy > 0.02f;
        }
        return main.warmup > 0.05f;
    }

    /**
     * True while a continuous main weapon is firing its beam. (The engine keeps {@code mount.bullet} pointing at the
     * last projectile for every weapon, and only clears it for continuous ones, so it means "beam active" only there.)
     */
    public static boolean beamActive(WeaponMount mount){
        return mount.weapon.continuous && mount.bullet != null;
    }

    /** Anchor mode a player picked for this unit (only used while a player controls it). */
    public boolean getPlayerAnchor(Unit unit){
        AnchorState state = states.get(unit);
        return state != null && state.playerAnchor;
    }

    public void setPlayerAnchor(Unit unit, boolean anchored){
        states.computeIfAbsent(unit, u -> new AnchorState()).playerAnchor = anchored;
    }

    /** Current anchor deployment progress (0 = driving, 1 = fully planted). */
    public float getDeployProgress(Unit unit){
        AnchorState state = states.get(unit);
        return state != null ? state.deploy : (unit.mounts.length > 0 ? unit.mounts[0].warmup : 0f);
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
            if(!main.charging && !beamActive(main)){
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
            anchorSound.at(unit.x, unit.y, Mathf.random(0.9f, 1.05f), 1f);
        }
        state.planted = planted;

        boolean beamActive = beamActive(main);
        if(beamActive){
            updateBeamEffects(unit, main);
        }

        // Firing ends -> the anchors vent the excess energy as a shockwave.
        // (Done when the beam stops rather than when the legs retract: the legs only retract once no enemy
        // is in weapon range, so a shockwave at that moment would never hit anything.)
        if(shockwaveOnBeamEnd && state.beamActive && !beamActive){
            shockwave(unit);
        }
        state.beamActive = beamActive;
    }

    /** Called by {@link SiegeWeapon} once per main-weapon salvo (before its projectiles leave). */
    public void onMainSalvo(Unit unit, WeaponMount mount){
        if(shockwaveOnSalvo){
            Time.run(salvoShockwaveDelay, () -> {
                if(unit.isValid()) shockwave(unit);
            });
        }
    }

    /** Called by {@link SiegeWeapon} for every projectile of the main weapon: steam from the vents. */
    public void onMainBullet(Unit unit, WeaponMount mount){
        if(headless) return;
        for(Vec2 vent : shotVents){
            for(int side : Mathf.signs){
                Tmp.v1.set(vent.x * side, vent.y).rotate(unit.rotation - 90f).add(unit);
                ventSteamEffect.at(Tmp.v1.x, Tmp.v1.y, unit.rotation - 90f + (side > 0 ? 0f : 180f));
            }
        }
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
        if(!headless && player != null && unit == player.unit() && main.weapon.bullet instanceof OrbitalStrikeBulletType strike){
            drawStrikePreview(unit, main, strike);
        }
        if(!reactorGlow) return;
        // idle: soft breathing glow; charging: grows; firing: full
        float idle = 0.12f + Mathf.absin(Time.time, 25f, 0.08f);
        float glow = beamActive(main) ? 1f : Math.max(idle, main.charge);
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

    /** Draws an orbital strike target reticle and impact radius preview for the local player. */
    protected void drawStrikePreview(Unit unit, WeaponMount main, OrbitalStrikeBulletType strike){
        float wx = unit.x + Angles.trnsx(unit.rotation - 90f, main.weapon.x, main.weapon.y);
        float wy = unit.y + Angles.trnsy(unit.rotation - 90f, main.weapon.x, main.weapon.y);
        float maxR = strike.range > 0f ? strike.range : strike.speed * strike.lifetime;
        float dist = Mathf.dst(wx, wy, unit.aimX, unit.aimY);
        float clamped = Math.min(dist, maxR);
        float ang = Angles.angle(wx, wy, unit.aimX, unit.aimY);
        float tx = wx + Angles.trnsx(ang, clamped);
        float ty = wy + Angles.trnsy(ang, clamped);

        boolean ready = isAnchored(unit) && main.warmup >= main.weapon.minWarmup;
        Color col = ready ? energyColor : Color.lightGray;
        float alpha = ready ? (0.45f + Mathf.absin(Time.time, 5f, 0.25f)) : 0.25f;

        Draw.z(Layer.overlayUI);
        Draw.color(col, alpha);
        Lines.stroke(ready ? 1.5f : 1.1f);
        Lines.dashCircle(tx, ty, strike.strikeRadius);
        for(int i = 0; i < 4; i++){
            float a = i * 90f + Time.time * (ready ? 0.8f : 0.2f);
            Lines.lineAngle(
                tx + Angles.trnsx(a, strike.strikeRadius * 0.45f),
                ty + Angles.trnsy(a, strike.strikeRadius * 0.45f),
                a, strike.strikeRadius * 0.4f
            );
        }
        Draw.alpha(alpha * 0.22f);
        Fill.circle(tx, ty, strike.strikeRadius);
        Draw.reset();
    }

    private static Color floorColor(float x, float y){
        var tile = world.tileWorld(x, y);
        return tile == null ? Color.gray : tile.floor().mapColor;
    }
}
