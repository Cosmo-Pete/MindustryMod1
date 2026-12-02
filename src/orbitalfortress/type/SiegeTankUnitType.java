package orbitalfortress.type;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.ui.layout.*;
import arc.struct.*;
import arc.util.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.pattern.*;
import mindustry.entities.units.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.ui.*;
import mindustry.world.meta.*;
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
    private static final Color
        anchorMarkColor = Color.valueOf("32353d"),
        shockwaveStartColor = Color.valueOf("ffd37f"),
        shockwaveEndColor = Color.valueOf("c9f0ff");

    private static final Seq<SiegeTankUnitType> allTypes = new Seq<>();
    private static boolean eventsRegistered;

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

    /** Persistent fading anchor clamp marks stamped where each outrigger bites into the terrain. */
    public Effect anchorMarkEffect = new Effect(60f * 10f, e -> {
        Draw.color(Color.black, 0.28f * e.fout());
        Fill.circle(e.x, e.y, 4.2f);
        Draw.color(anchorMarkColor, 0.22f * e.fout());
        Lines.stroke(1.4f);
        Lines.circle(e.x, e.y, 5.2f);
        Draw.reset();
    }).layer(Layer.debris - 0.3f);

    public Color energyColor = Color.valueOf("ffd37f");
    public Color lightningColor = Color.valueOf("c9f0ff");

    public float lightningChance = 0.12f, lightningDamage = 45f;
    public int lightningLength = 9;
    public float fireChance = 0.08f;

    public float shockwaveRadius = 15f * 8f, shockwaveDamage = 350f, shockwaveForce = 20f;
    public float shockwaveSlowDuration = 60f * 4f;

    public Effect shockwaveEffect = new Effect(48f, 320f, e -> {
        Draw.color(shockwaveStartColor, shockwaveEndColor, e.fin());
        Lines.stroke(8f * e.fout());
        Lines.circle(e.x, e.y, e.rotation * e.finpow());
        Lines.stroke(3f * e.fout());
        Lines.circle(e.x, e.y, e.rotation * 0.68f * e.fin());
        Draw.alpha(0.22f * e.fout());
        Fill.circle(e.x, e.y, e.rotation * e.finpow());
        Draw.color(Color.white, 0.7f * e.fout());
        Angles.randLenVectors(e.id, 14, e.rotation * (0.25f + 0.85f * e.finpow()), (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 6f * e.fout()));
        Draw.reset();
    });

    /** Per-unit anchor state. Weak keys, so dead units are dropped automatically. */
    protected final Map<Unit, AnchorState> states = new WeakHashMap<>();

    protected static class AnchorState{
        boolean beamActive, planted, playerAnchor, wasPlayer;
        float deploy, salvoTimer, shockwaveTimer = -1f;
    }

    /** How fast the anchors deploy / retract in player mode (fraction per tick; 1/80 = about 1.3 s). */
    public float deploySpeed = 1f / 80f;
    /** Played when the legs plant (set in content, e.g. OFSounds.anchor). */
    public arc.audio.Sound anchorSound = Sounds.none;

    public SiegeTankUnitType(String name){
        super(name);
        allTypes.add(this);
        if(!eventsRegistered){
            eventsRegistered = true;
            Events.on(ResetEvent.class, e -> allTypes.each(t -> t.states.clear()));
        }
    }

    public static void clearAllStates(){
        allTypes.each(t -> t.states.clear());
    }

    @Override
    public void setStats(){
        super.setStats();
        float anchorSec = 1f / Math.max(0.0001f, deploySpeed * 60f);
        stats.add(Stat.charge, Core.bundle.format("orbital-rail-fortress.stat.anchor-time", Strings.autoFixed(anchorSec, 1)));
        if(shockwaveOnBeamEnd || shockwaveOnSalvo){
            stats.add(Stat.abilities, Core.bundle.format("orbital-rail-fortress.stat.shockwave",
                (int)shockwaveDamage, Strings.autoFixed(shockwaveRadius / tilesize, 1)));
        }
    }

    @Override
    public void display(Unit unit, Table table){
        super.display(unit, table);
        table.row();
        table.add(new Bar(
            () -> Core.bundle.get(isAnchored(unit) ? "status.orbital-rail-fortress-anchored.name" : "orbital-rail-fortress.drive"),
            () -> energyColor,
            () -> getDeployProgress(unit)
        )).growX().height(18f).padTop(4f);
    }

    public boolean isAnchored(Unit unit){
        if(unit.mounts.length == 0) return false;
        WeaponMount main = unit.mounts[0];
        if(main.charging || beamActive(main)) return true;
        AnchorState state = states.get(unit);
        if(state != null && state.salvoTimer > 0f) return true;
        if(unit.isPlayer()){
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
        state.salvoTimer = Math.max(0f, state.salvoTimer - Time.delta);

        if(unit.isPlayer()){
            // Preserve AI anchor state when a player steps into an already-anchored tank
            if(!state.wasPlayer && main.warmup > 0.5f){
                state.playerAnchor = true;
                state.deploy = main.warmup;
            }
            boolean keepDeployed = state.playerAnchor || main.charging || beamActive(main) || state.salvoTimer > 0f;
            state.deploy = Mathf.approachDelta(state.deploy, keepDeployed ? 1f : 0f, deploySpeed);
            if(!main.charging && !beamActive(main) && state.salvoTimer <= 0f){
                main.warmup = state.deploy;
                if(!state.playerAnchor) main.reload = Math.max(main.reload, 1f);
            }
        }else{
            state.deploy = main.warmup;
            state.playerAnchor = false;
        }
        state.wasPlayer = unit.isPlayer();

        boolean anchored = isAnchored(unit);

        if(anchored){
            unit.apply(OFStatusEffects.anchored, 10f);
            unit.vel.setZero();

            // Slowly traverse the anchored hull toward the target (cursor when player-anchored, or main.aim when AI shoots)
            boolean aimActive = unit.isPlayer() ? state.playerAnchor : main.shoot;
            if(aimActive && anchoredTurnSpeed > 0f){
                float tx = unit.isPlayer() ? unit.aimX : main.aimX;
                float ty = unit.isPlayer() ? unit.aimY : main.aimY;
                float targetAngle = Angles.angle(unit.x, unit.y, tx, ty);
                unit.rotation = Angles.moveToward(unit.rotation, targetAngle, anchoredTurnSpeed * Time.delta);
            }
        }

        // anchors bite into the ground (or release with hydraulic steam)
        boolean planted = main.warmup > 0.9f;
        if(planted && !state.planted && !headless){
            for(Vec2 foot : anchorFeet){
                for(int side : Mathf.signs){
                    Tmp.v1.set(foot.x * side, foot.y).rotate(unit.rotation - 90f).add(unit);
                    anchorMarkEffect.at(Tmp.v1.x, Tmp.v1.y);
                    Fx.landShock.at(Tmp.v1.x, Tmp.v1.y);
                    Fx.unitLandSmall.at(Tmp.v1.x, Tmp.v1.y, 0f, floorColor(Tmp.v1.x, Tmp.v1.y));
                }
            }
            Effect.shake(3f, 20f, unit);
            anchorSound.at(unit.x, unit.y, Mathf.random(0.9f, 1.05f), 1f);
        }else if(!planted && state.planted && !headless){
            for(Vec2 foot : anchorFeet){
                for(int side : Mathf.signs){
                    Tmp.v1.set(foot.x * side, foot.y).rotate(unit.rotation - 90f).add(unit);
                    ventSteamEffect.at(Tmp.v1.x, Tmp.v1.y, unit.rotation - 90f + (side > 0 ? 0f : 180f));
                }
            }
            Sounds.door.at(unit.x, unit.y, 0.8f, 0.35f);
        }
        state.planted = planted;

        boolean beamActive = beamActive(main);
        if(beamActive){
            updateBeamEffects(unit, main);
        }else if(main.charging){
            anchorArcs(unit);
        }

        // Firing ends -> the anchors vent the excess energy as a shockwave.
        if(shockwaveOnBeamEnd && state.beamActive && !beamActive){
            shockwave(unit);
        }
        if(state.shockwaveTimer >= 0f){
            state.shockwaveTimer -= Time.delta;
            if(state.shockwaveTimer <= 0f){
                state.shockwaveTimer = -1f;
                if(unit.isValid()) shockwave(unit);
            }
        }
        state.beamActive = beamActive;
    }

    /** Called by {@link SiegeWeapon} once per main-weapon salvo (before its projectiles leave). */
    public void onMainSalvo(Unit unit, WeaponMount mount){
        AnchorState state = states.computeIfAbsent(unit, u -> new AnchorState());
        state.salvoTimer = Math.max(state.salvoTimer, mount.weapon.shoot.shots * mount.weapon.shoot.shotDelay + 4f);
        if(shockwaveOnSalvo){
            // counted from the first projectile (after any charge-up), ticked with game time so pauses & map resets are clean
            state.shockwaveTimer = mount.weapon.shoot.firstShotDelay + salvoShockwaveDelay;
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
        anchorArcs(unit);
        Bullet beam = main.bullet;
        // molten trail and impact sparks along the beam
        if(!net.client() && Mathf.chanceDelta(fireChance)){
            float len = Mathf.random(Mathf.dst(beam.x, beam.y, beam.aimX, beam.aimY));
            Tmp.v2.trns(beam.rotation(), len).add(beam.x, beam.y);
            var tile = world.tileWorld(Tmp.v2.x, Tmp.v2.y);
            if(tile != null) Fires.create(tile);
        }
        if(!headless && Mathf.chanceDelta(0.45f)){
            Fx.hitMeltdown.at(beam.aimX, beam.aimY, beam.rotation());
        }
    }

    /** Electric discharges out of the anchors while the main weapon charges or fires a beam (server-authoritative). */
    protected void anchorArcs(Unit unit){
        if(!net.client() && anchorFeet.length > 0 && Mathf.chanceDelta(lightningChance)){
            Vec2 foot = anchorFeet[Mathf.random(anchorFeet.length - 1)];
            float side = Mathf.randomSign();
            Tmp.v1.set(foot.x * side, foot.y).rotate(unit.rotation - 90f).add(unit);
            float angle = unit.rotation - 90f + (side > 0 ? 0f : 180f) + Mathf.range(70f);
            Lightning.create(unit.team, lightningColor, lightningDamage, Tmp.v1.x, Tmp.v1.y, angle, lightningLength + Mathf.random(5));
        }
    }

    protected void shockwave(Unit unit){
        if(!headless){
            shockwaveEffect.at(unit.x, unit.y, shockwaveRadius);
            Effect.shake(6f, 30f, unit);
            Sounds.shockwaveTower.at(unit.x, unit.y, 1.1f, 0.7f);
        }
        if(!net.client()){
            Units.nearbyEnemies(unit.team, unit.x, unit.y, shockwaveRadius, other -> {
                float dst = other.dst(unit);
                float power = 1f - Mathf.clamp(dst / shockwaveRadius);
                Tmp.v1.set(other).sub(unit).setLength(shockwaveForce * (0.5f + power) * 60f);
                other.impulse(Tmp.v1);
                other.damage(shockwaveDamage * (0.4f + 0.6f * power));
                other.apply(StatusEffects.slow, shockwaveSlowDuration);
            });
        }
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
        if(!headless && player != null && unit == player.unit() && main.weapon.bullet instanceof OrbitalStrikeBulletType strike){
            drawStrikePreview(unit, main, strike);
        }
        if(!reactorGlow){
            Draw.z(prevZ);
            return;
        }
        // idle: soft breathing glow; charging: grows; firing: full
        float idle = 0.12f + Mathf.absin(Time.time, 25f, 0.08f);
        float glow = beamActive(main) ? 1f : Math.max(idle, main.charge);
        if(glow > 0.001f){
            // follow the main weapon: mount position, then along its current aim
            float aim = unit.rotation + (main.weapon.rotate ? main.rotation : main.weapon.baseRotation);
            Tmp.v1.trns(unit.rotation - 90f, main.weapon.x, main.weapon.y).add(unit);
            Tmp.v1.add(Tmp.v2.trns(aim, reactorY));
            float pulse = 1f + Mathf.absin(Time.time, 3f, 0.15f);
            Draw.z(unit.isAdded() ? Layer.effect : Layer.blockOver + 0.01f);
            Draw.blend(Blending.additive);
            Draw.color(energyColor, glow * 0.8f);
            Fill.circle(Tmp.v1.x, Tmp.v1.y, (4f + 10f * glow) * pulse);
            Draw.color(Color.white, glow * 0.9f);
            Fill.circle(Tmp.v1.x, Tmp.v1.y, (2f + 5f * glow) * pulse);
            // converging charge rings while the main reactor charges up
            if(main.charging && main.charge > 0.01f){
                for(int r = 0; r < 2; r++){
                    float rp = 1f - ((Time.time * 0.04f + r * 0.5f) % 1f);
                    Draw.color(energyColor, main.charge * (1f - rp) * 0.85f);
                    Lines.stroke(1.4f + main.charge);
                    Lines.circle(Tmp.v1.x, Tmp.v1.y, 6f + rp * 22f * main.charge);
                }
            }
            Draw.blend();
            Draw.reset();
            Drawf.light(Tmp.v1.x, Tmp.v1.y, 60f + 80f * glow, energyColor, 0.8f * glow);
        }
        Draw.z(prevZ);
    }

    /** Draws an orbital strike target reticle and impact radius preview for the local player. */
    protected void drawStrikePreview(Unit unit, WeaponMount main, OrbitalStrikeBulletType strike){
        float aim = unit.rotation + (main.weapon.rotate ? main.rotation : main.weapon.baseRotation);
        float muzzle = main.weapon.shoot instanceof ShootBarrel sb && sb.barrels.length >= 2 ? sb.barrels[1] : main.weapon.shootY;
        float wx = unit.x + Angles.trnsx(unit.rotation - 90f, main.weapon.x, main.weapon.y) + Angles.trnsx(aim, muzzle);
        float wy = unit.y + Angles.trnsy(unit.rotation - 90f, main.weapon.x, main.weapon.y) + Angles.trnsy(aim, muzzle);
        float maxR = strike.range > 0f ? strike.range : strike.speed * strike.lifetime;
        float dist = Mathf.dst(wx, wy, unit.aimX, unit.aimY);
        float clamped = Math.min(dist, maxR);
        float ang = Angles.angle(wx, wy, unit.aimX, unit.aimY);
        float tx = wx + Angles.trnsx(ang, clamped);
        float ty = wy + Angles.trnsy(ang, clamped);

        boolean ready = isAnchored(unit) && main.warmup >= main.weapon.minWarmup && main.reload <= 0.01f;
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
