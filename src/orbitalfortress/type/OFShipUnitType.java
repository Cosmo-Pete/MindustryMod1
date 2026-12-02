package orbitalfortress.type;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.units.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.meta.*;

/**
 * Custom flying orbital warship UnitType supporting layered hull/heat glow overlays,
 * pulsing multi-stage jet thruster plumes, framerate-independent turning verniers,
 * sequentially lit carrier runway beacons, rotating radar dishes, shield-node electrical
 * discharges, and progressive railgun barrel charging.
 */
public class OFShipUnitType extends UnitType{
    private static final Color turnFlameInner = Color.white;
    private static final Color railSparkColor = Color.valueOf("7de2ff");
    private static final Color runwayAmber = Color.valueOf("ff9a3b");
    private static final Color runwayHot = Color.valueOf("ffe39e");
    private static final Color ventHotColor = Color.valueOf("ffb866");

    public static final Effect ventSteamEffect = new Effect(38f, e -> {
        Draw.color(Color.white, ventHotColor, e.fin());
        Draw.alpha(0.65f * e.fout());
        Angles.randLenVectors(e.id, 4, 2f + e.finpow() * 14f, e.rotation, 32f, (x, y) ->
            Fill.circle(e.x + x, e.y + y, 1.5f + e.fin() * 3.8f));
        Draw.reset();
    });

    /** Tracks last-frame rotation and smoothed angular velocity (deg/60Hz tick) per unit ID. */
    private static final IntFloatMap lastRotations = new IntFloatMap();
    private static final IntFloatMap smoothTurnRate = new IntFloatMap();

    static{
        Events.on(ResetEvent.class, e -> clearTurnTracking());
    }

    public static void clearTurnTracking(){
        lastRotations.clear();
        smoothTurnRate.clear();
    }

    public static int trackedUnitsCount(){
        return smoothTurnRate.size;
    }

    /** Definition of a rear jet thruster plume or wing maneuvering vernier. */
    public static class ThrusterSpec{
        public final float x, y;
        public final float width, length;
        /** 0 = rear main drive; -1 = left-wing vernier (flares on right turn); +1 = right-wing vernier (flares on left turn). */
        public final int turnSign;
        public final Color outerColor;
        public final Color innerColor;

        public ThrusterSpec(float x, float y, float width, float length, Color outerColor, Color innerColor, int turnSign){
            this.x = x;
            this.y = y;
            this.width = width;
            this.length = length;
            this.outerColor = outerColor;
            this.innerColor = innerColor;
            this.turnSign = turnSign;
        }

        public ThrusterSpec(float x, float y, float width, float length, Color outerColor){
            this(x, y, width, length, outerColor, Color.white, 0);
        }
    }

    public final Seq<ThrusterSpec> thrusters = new Seq<>();

    /** Optional additive emissive glow mask (<name>-heat.png). */
    public TextureRegion heatRegion;
    public Color heatGlowColor = Color.valueOf("7be8ff");
    public float heatPulseBase = 0.42f;
    public float heatPulseAmp = 0.28f;
    public float heatPulseSpeed = 0.06f;

    /** Optional continuously spinning radar dish (<name>-radar.png). */
    public TextureRegion radarRegion;
    public boolean hasRadar = false;
    public float radarX = 0f, radarY = 0f, radarSpinSpeed = 2.4f;

    /** Carrier flight-deck sequential guide lights (e.g. Tartarus left runway). */
    public boolean hasRunwayLights = false;
    public float runwayX = 0f, runwayHalfWidth = 7.5f, runwayYStart = -78f, runwayYEnd = 10f;
    public float runwayLightRadius = 2.4f;
    public int runwayLightCount = 8;

    /** Symmetrical energy/shield nodes that occasionally arc small ambient sparks. */
    public boolean hasShieldNodes = false;
    public float shieldNodeX = 43f, shieldNodeY = 24.7f;
    public Color shieldNodeColor = Color.valueOf("7ef0ff");

    /** Progressive charge channel along central barrel (weapon[0]). */
    public boolean hasRailChargeChannel = false;
    public float railStartY = -38.9f, railEndY = 127.9f, railWidth = 3.8f, railSparkSpread = 6.5f;
    public Color railChargeColor = Color.valueOf("57ceff");
    /** Optional side radiator vent effect while recoiling after firing weapon[0]. */
    public float ventX = 0f, ventY = 0f;

    public OFShipUnitType(String name){
        super(name);
        flying = true;
        lowAltitude = false;
        drawCell = true;
        createScorch = false;
    }

    @Override
    public void load(){
        super.load();
        heatRegion = Core.atlas.find(name + "-heat");
        radarRegion = Core.atlas.find(name + "-radar");
    }

    @Override
    public void setStats(){
        super.setStats();
        if(fogRadius >= 45f){
            stats.add(Stat.abilities, Core.bundle.format("orbital-rail-fortress.stat.radar-sight", Strings.autoFixed(fogRadius, 0)));
        }
        if(hasRailChargeChannel && weapons.size > 0 && weapons.get(0).shoot.firstShotDelay > 0f){
            stats.add(Stat.abilities, Core.bundle.format("orbital-rail-fortress.stat.rail-charge",
                Strings.autoFixed(weapons.get(0).shoot.firstShotDelay / 60f, 1)));
        }
        if(hasRunwayLights){
            stats.add(Stat.abilities, Core.bundle.get("orbital-rail-fortress.stat.runway"));
        }
    }

    @Override
    public void killed(Unit unit){
        super.killed(unit);
        lastRotations.remove(unit.id, 0f);
        smoothTurnRate.remove(unit.id, 0f);
    }

    @Override
    public void update(Unit unit){
        super.update(unit);
        if(Vars.headless) return;

        if(unit.dead || !unit.isAdded()){
            lastRotations.remove(unit.id, 0f);
            smoothTurnRate.remove(unit.id, 0f);
            return;
        }

        // Normalize angular delta per 60Hz tick so vernier intensity matches across 60/144/240 FPS
        float prev = lastRotations.get(unit.id, unit.rotation);
        float dAngle = Angles.angleDist(unit.rotation, prev);
        float signed = Angles.forwardDistance(prev, unit.rotation) <= Angles.backwardDistance(prev, unit.rotation) ? dAngle : -dAngle;
        float dt = Math.max(Time.delta, 0.01f);
        float omega = signed / dt;
        float prevSmooth = smoothTurnRate.get(unit.id, 0f);
        smoothTurnRate.put(unit.id, Mathf.lerpDelta(prevSmooth, omega, 0.25f));
        lastRotations.put(unit.id, unit.rotation);

        if(Vars.player != null && unit.inFogTo(Vars.player.team())) return;

        // Ambient sparks on flanking shield nodes
        if(hasShieldNodes && Mathf.chanceDelta(0.11f)){
            float side = Mathf.randomBoolean() ? 1f : -1f;
            Tmp.v1.set(side * shieldNodeX, shieldNodeY).rotate(unit.rotation - 90f);
            float sx = unit.x + Tmp.v1.x, sy = unit.y + Tmp.v1.y;
            if(Mathf.chance(0.35f)){
                Fx.hitEmpSpark.at(sx, sy, Mathf.random(360f), shieldNodeColor);
            }else{
                Fx.sparkShoot.at(sx, sy, unit.rotation + Mathf.range(45f), shieldNodeColor);
            }
        }

        // Railgun charge lightning & radiator vent steam when weapon[0] is charging or cooling
        if(hasRailChargeChannel && unit.mounts.length > 0){
            WeaponMount main = unit.mounts[0];
            if(main.charge > 0.08f && Mathf.chanceDelta(0.12f + main.charge * 0.45f)){
                float along = Mathf.lerp(railStartY, railEndY, Mathf.random());
                float side = Mathf.randomBoolean() ? railSparkSpread : -railSparkSpread;
                Tmp.v1.set(side, along).rotate(unit.rotation - 90f);
                Fx.chainEmp.at(unit.x + Tmp.v1.x, unit.y + Tmp.v1.y, unit.rotation + Mathf.range(50f), railSparkColor);
            }
            if(ventX > 0f && main.heat > 0.25f && Mathf.chanceDelta(0.32f * main.heat)){
                for(int s : Mathf.signs){
                    Tmp.v1.set(s * ventX, ventY).rotate(unit.rotation - 90f);
                    ventSteamEffect.at(unit.x + Tmp.v1.x, unit.y + Tmp.v1.y, unit.rotation - 90f * s);
                }
            }
        }

        // Low-HP hull battle damage smoke & sparks on crippled warships
        if(unit.healthf() < 0.38f && Mathf.chanceDelta(0.18f * (1f - unit.healthf()))){
            Tmp.v1.rnd(hitSize * 0.38f);
            if(Mathf.chance(0.45f)){
                Fx.smoke.at(unit.x + Tmp.v1.x, unit.y + Tmp.v1.y);
            }else{
                Fx.hitEmpSpark.at(unit.x + Tmp.v1.x, unit.y + Tmp.v1.y, Mathf.random(360f), heatGlowColor);
            }
        }
    }

    @Override
    public void drawEngines(Unit unit){
        if(!Vars.headless && (Vars.player == null || !unit.inFogTo(Vars.player.team()))){
            drawThrusterPlumes(unit);
        }
        super.drawEngines(unit);
    }

    private void drawThrusterPlumes(Unit unit){
        float scale = useEngineElevation ? unit.elevation : 1f;
        if(scale <= 0.001f || thrusters.isEmpty()) return;

        float speedFrac = speed > 0f ? Mathf.clamp(unit.vel.len() / speed, 0f, 1.25f) : 0f;
        float turnRate = smoothTurnRate.get(unit.id, 0f);
        float rot = unit.rotation - 90f;
        float backAngle = unit.rotation + 180f;

        float z = Draw.z();
        Draw.blend(Blending.additive);

        for(int i = 0; i < thrusters.size; i++){
            ThrusterSpec t = thrusters.get(i);
            float thrust;
            if(t.turnSign == 0){
                thrust = (0.55f + 0.65f * speedFrac) * scale;
            }else{
                float turnMatch = Mathf.clamp((turnRate * t.turnSign) * 1.6f, 0f, 1f);
                thrust = (0.35f + 0.45f * speedFrac + 0.95f * turnMatch) * scale;
            }

            float pulse = 0.88f + 0.14f * Mathf.sin(Time.time * 0.45f + i * 1.1f);
            float w = t.width * pulse * (0.8f + 0.35f * thrust);
            float len = t.length * thrust * pulse;

            Tmp.v1.set(t.x, t.y).rotate(rot);
            float ex = unit.x + Tmp.v1.x;
            float ey = unit.y + Tmp.v1.y;

            Draw.color(t.outerColor, 0.72f);
            Fill.circle(ex, ey, w * 0.65f);
            Drawf.tri(ex, ey, w, len, backAngle);

            Color inner = t.turnSign != 0 && Math.abs(turnRate) > 0.15f ? turnFlameInner : t.innerColor;
            Draw.color(inner, 0.88f);
            Fill.circle(ex, ey, w * 0.36f);
            Drawf.tri(ex, ey, w * 0.52f, len * 0.58f, backAngle);
            if(i == 0 || i == thrusters.size - 1 || t.turnSign == 0){
                Drawf.light(ex, ey, len * 1.15f, t.outerColor, 0.28f * thrust);
            }
        }

        Draw.blend();
        Draw.color();
        Draw.z(z);
    }

    @Override
    public void drawCell(Unit unit){
        super.drawCell(unit);
        if(Vars.headless || (Vars.player != null && unit.inFogTo(Vars.player.team()))) return;

        float z = Draw.z();
        float rot = unit.rotation - 90f;
        float shootWarm = unit.mounts.length > 0 ? unit.mounts[0].warmup : 0f;

        // 1. Additive reactor/circuitry heat glow overlay
        if(heatRegion.found()){
            float alpha = Mathf.clamp(heatPulseBase + heatPulseAmp * Mathf.sin(Time.time * heatPulseSpeed) + shootWarm * 0.25f, 0f, 1f);
            Draw.blend(Blending.additive);
            Draw.color(heatGlowColor, alpha);
            Draw.rect(heatRegion, unit.x, unit.y, rot);
            Draw.blend();
            Draw.color();
        }

        // 2. Carrier deck sequential guide lights (e.g. Tartarus runway)
        if(hasRunwayLights && runwayLightCount > 0){
            Draw.blend(Blending.additive);
            float cycle = (Time.time * 0.08f) % runwayLightCount;
            for(int i = 0; i < runwayLightCount; i++){
                float frac = runwayLightCount == 1 ? 0.5f : (float)i / (runwayLightCount - 1);
                float ly = Mathf.lerp(runwayYStart, runwayYEnd, frac);
                float dist = Math.abs(cycle - i);
                if(dist > runwayLightCount * 0.5f) dist = runwayLightCount - dist;
                float lit = Mathf.clamp(1f - dist * 0.65f, 0.15f, 1f);
                for(int s : Mathf.signs){
                    Tmp.v1.set(runwayX + s * runwayHalfWidth, ly).rotate(rot);
                    Draw.color(runwayAmber, lit * 0.85f);
                    Fill.circle(unit.x + Tmp.v1.x, unit.y + Tmp.v1.y, runwayLightRadius);
                    Draw.color(runwayHot, lit * 0.9f);
                    Fill.circle(unit.x + Tmp.v1.x, unit.y + Tmp.v1.y, runwayLightRadius * 0.48f);
                }
            }
            Draw.blend();
            Draw.color();
        }

        // 3. Progressive giant railgun barrel charge channel (lights up rear-to-muzzle strictly during charge/heat)
        if(hasRailChargeChannel && unit.mounts.length > 0){
            WeaponMount main = unit.mounts[0];
            float charge = main.charge;
            float heatFlash = main.heat;
            if(charge > 0.001f || heatFlash > 0.02f){
                int segs = 7;
                Draw.blend(Blending.additive);
                for(int i = 0; i < segs; i++){
                    float t0 = (float)i / segs;
                    float t1 = (float)(i + 1) / segs;
                    float segProg = charge > 0.001f
                        ? Mathf.clamp((charge - t0) * (segs * 0.85f), 0.1f, 1f)
                        : 0.45f * heatFlash;
                    float y0 = Mathf.lerp(railStartY, railEndY, t0 + 0.025f);
                    float y1 = Mathf.lerp(railStartY, railEndY, t1 - 0.025f);
                    Tmp.v1.set(0f, y0).rotate(rot);
                    Tmp.v2.set(0f, y1).rotate(rot);

                    Lines.stroke(railWidth * (0.65f + 0.35f * segProg + 0.35f * heatFlash));
                    Draw.color(heatFlash > 0.25f ? Color.white : railChargeColor, Mathf.clamp(segProg * 0.8f + heatFlash * 0.5f, 0f, 1f));
                    Lines.line(unit.x + Tmp.v1.x, unit.y + Tmp.v1.y, unit.x + Tmp.v2.x, unit.y + Tmp.v2.y, false);
                }
                Draw.blend();
                Draw.color();
            }
        }

        // 4. Continuously spinning radar dish respecting hull hit flash/tint and turret layering
        if(hasRadar && radarRegion.found()){
            Draw.z(z + 0.02f);
            applyColor(unit);
            Tmp.v1.set(radarX, radarY).rotate(rot);
            Draw.rect(radarRegion, unit.x + Tmp.v1.x, unit.y + Tmp.v1.y, rot + Time.time * radarSpinSpeed);
        }

        Draw.z(z);
        Draw.reset();
    }
}
