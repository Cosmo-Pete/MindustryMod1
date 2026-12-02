package orbitalfortress.content;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.abilities.*;
import mindustry.entities.bullet.*;
import mindustry.entities.effect.*;
import mindustry.entities.part.*;
import mindustry.entities.part.DrawPart.*;
import mindustry.entities.pattern.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.type.weapons.*;
import orbitalfortress.entities.*;
import orbitalfortress.type.*;
import orbitalfortress.type.OFShipUnitType.*;

/**
 * Defines the four massive 3x-scale orbital flagship classes (Aether, Nemesis, Tartarus, Chronos)
 * plus Tartarus's autonomous strike drone. Loaded from {@link OFUnitTypes#load()}.
 */
public class OFShipTypes{
    /** Geometric scale multiplier applied to the 4 orbital warship hulls & local mount offsets relative to baseline. */
    private static final float S = 3.0f;

    private static final Color orangeFlame = Color.valueOf("ff8b38");
    private static final Color orangeFlameHot = Color.valueOf("ffe39e");
    private static final Color cyanFlame = Color.valueOf("57dcff");
    private static final Color cyanGlow = Color.valueOf("73f2ff");
    private static final Color blueVernier = Color.valueOf("4bb8ff");
    private static final Color coreCyan = Color.valueOf("66e8ff");
    private static final Color muzzleGold = Color.valueOf("ffbf40");

    // -------------------------------------------------------------------------
    // Bespoke High-Impact Orbital VFX
    // -------------------------------------------------------------------------

    private static final Effect aetherOrbTrail = new Effect(22f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(cyanFlame, cyanGlow, e.fin());
        Draw.alpha(0.75f * e.fout());
        Lines.stroke(1.8f * e.fout());
        Lines.circle(e.x, e.y, 4f + e.fin() * 8f);
        Angles.randLenVectors(e.id, 2, 3f + e.fin() * 10f, (x, y) ->
            Fill.circle(e.x + x, e.y + y, 1.4f * e.fout()));
        Draw.blend();
        Draw.reset();
    });

    private static final Effect aetherEmpHit = new Effect(36f, 220f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(cyanGlow, Color.white, e.fout() * 0.5f);
        Lines.stroke(4f * e.fout());
        Lines.poly(e.x, e.y, 6, 10f + e.finpow() * 105f, e.rotation);
        Lines.stroke(2.4f * e.fout());
        Lines.circle(e.x, e.y, 8f + e.finpow() * 85f);
        Angles.randLenVectors(e.id, 12, 12f + e.finpow() * 95f, (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 7f * e.fout()));
        Draw.blend();
        Draw.reset();
        Drawf.light(e.x, e.y, 130f, cyanGlow, e.fout() * 0.8f);
    });

    private static final Effect nemesisChargeEffect = new Effect(45f, 160f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(blueVernier, Color.white, e.fin());
        Lines.stroke(2.4f * e.fin());
        Lines.circle(e.x, e.y, 26f * e.fout() + 2f);
        Angles.randLenVectors(e.id, 5, 22f * e.fout(), (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 5f * e.fin()));
        Draw.blend();
        Draw.reset();
    });

    private static final Effect nemesisRailPoint = new Effect(24f, 80f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(blueVernier, Color.white, e.fout() * 0.6f);
        Drawf.tri(e.x, e.y, 8f * e.fout(), 18f * e.fout(), e.rotation);
        Drawf.tri(e.x, e.y, 8f * e.fout(), 18f * e.fout(), e.rotation + 180f);
        Lines.stroke(1.6f * e.fout());
        Lines.circle(e.x, e.y, 4f + e.fin() * 8f);
        Draw.blend();
        Draw.reset();
    });

    private static final Effect nemesisRailShoot = new Effect(30f, 200f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(Color.white, cyanGlow, e.fin());
        Drawf.tri(e.x, e.y, 16f * e.fout(), 55f * e.fout(), e.rotation);
        Lines.stroke(4.5f * e.fout());
        Lines.circle(e.x, e.y, 8f + e.finpow() * 34f);
        Angles.randLenVectors(e.id, 10, 6f + e.finpow() * 48f, e.rotation, 35f, (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 9f * e.fout()));
        Draw.blend();
        Draw.reset();
        Drawf.light(e.x, e.y, 120f, cyanGlow, e.fout());
    });

    private static final Effect nemesisRailImpact = new Effect(38f, 180f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(cyanGlow, Color.white, e.fout() * 0.5f);
        Lines.stroke(4.2f * e.fout());
        Lines.circle(e.x, e.y, 6f + e.finpow() * 68f);
        Lines.stroke(2.0f * e.fout());
        Lines.circle(e.x, e.y, 12f + e.finpow() * 42f);
        Angles.randLenVectors(e.id, 14, 8f + e.finpow() * 64f, (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 10f * e.fout()));
        Draw.blend();
        Draw.reset();
        Drawf.light(e.x, e.y, 110f, blueVernier, e.fout() * 0.8f);
    });

    private static final Effect tartarusRailPoint = new Effect(20f, 60f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(orangeFlame, orangeFlameHot, e.fout() * 0.65f);
        Drawf.tri(e.x, e.y, 6.5f * e.fout(), 14f * e.fout(), e.rotation);
        Drawf.tri(e.x, e.y, 6.5f * e.fout(), 14f * e.fout(), e.rotation + 180f);
        Draw.blend();
        Draw.reset();
    });

    private static final Effect tartarusRailImpact = new Effect(28f, 120f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(orangeFlameHot, orangeFlame, e.fin());
        Lines.stroke(3.2f * e.fout());
        Lines.circle(e.x, e.y, 4f + e.finpow() * 38f);
        Angles.randLenVectors(e.id, 10, 6f + e.finpow() * 40f, (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 7f * e.fout()));
        Draw.blend();
        Draw.reset();
    });

    private static final Effect tartarusLaunchFx = new Effect(36f, 100f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(orangeFlame, orangeFlameHot, e.fout());
        Fill.circle(e.x, e.y, 9f * e.fout());
        Angles.randLenVectors(e.id, 8, 5f + e.finpow() * 26f, e.rotation + 180f, 28f, (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 6f * e.fout()));
        Draw.blend();
        Draw.color(Color.gray, Color.darkGray, e.fin());
        Draw.alpha(0.5f * e.fout());
        Angles.randLenVectors(e.id + 7, 5, 3f + e.finpow() * 22f, (x, y) ->
            Fill.circle(e.x + x, e.y + y, 3f + e.fin() * 5f));
        Draw.reset();
    });

    private static final Effect chronosCannonShoot = new Effect(18f, 90f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(Color.white, muzzleGold, e.fin());
        Drawf.tri(e.x, e.y, 9f * e.fout(), 24f * e.fout(), e.rotation);
        Angles.randLenVectors(e.id, 5, 4f + e.finpow() * 18f, e.rotation, 24f, (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 4.5f * e.fout()));
        Draw.blend();
        Draw.reset();
    });

    private static final Effect chronosBlastHit = new Effect(26f, 120f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(muzzleGold, orangeFlame, e.fin());
        Lines.stroke(3f * e.fout());
        Lines.circle(e.x, e.y, 4f + e.finpow() * 34f);
        Fill.circle(e.x, e.y, 7f * e.fout());
        Angles.randLenVectors(e.id, 8, 5f + e.finpow() * 34f, (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 6f * e.fout()));
        Draw.blend();
        Draw.reset();
    });

    // -------------------------------------------------------------------------
    // Shared Builders
    // -------------------------------------------------------------------------

    private static PointDefenseWeapon createShipPd(String sprite, float wx, float wy, float wShootY,
                                                   boolean mirrored, float baseReload, float range, Color beamColor){
        return new PointDefenseWeapon(sprite){{
            x = wx;
            y = wy;
            shootY = wShootY;
            mirror = mirrored;
            alternate = false;
            useAttackRange = false;
            reload = baseReload; // doubled by UnitType.init() when mirror=true
            rotateSpeed = 12f;
            targetInterval = 5f;
            targetSwitchInterval = 8f;
            shootSound = Sounds.shootSegment;
            color = beamColor;
            bullet = new BulletType(){{
                shootEffect = Fx.sparkShoot;
                hitEffect = Fx.pointHit;
                maxRange = range;
                damage = 75f;
            }};
        }};
    }

    private static RailBulletType createShipRailBullet(float rangeLen, float dmg, float pierceRetention,
                                                       float buildingMult, float shakeAmt,
                                                       Effect chargeFx, Effect shootFx, Effect pointFx, Effect hitFx){
        return new RailBulletType(){{
            length = rangeLen;
            damage = dmg;
            pierceDamageFactor = pierceRetention;
            buildingDamageMultiplier = buildingMult;
            hitShake = shakeAmt;
            chargeEffect = chargeFx;
            shootEffect = shootFx;
            hitEffect = hitFx;
            pierceEffect = hitFx;
            smokeEffect = Fx.smokeCloud;
            pointEffect = pointFx;
            despawnEffect = hitFx;
            pointEffectSpace = 24f;
        }};
    }

    /** UnitSpawnAbility capped per carrier so idle carriers do not fill the global team unit cap. */
    private static class OFCappedSpawnAbility extends UnitSpawnAbility{
        final int maxPerCarrier;

        OFCappedSpawnAbility(UnitType unit, float spawnTime, float spawnX, float spawnY, int maxPerCarrier){
            super(unit, spawnTime, spawnX, spawnY);
            this.maxPerCarrier = maxPerCarrier;
        }

        @Override
        public void update(Unit unit){
            int carriers = Math.max(1, unit.team.data().countType(unit.type));
            int activeDrones = unit.team.data().countType(this.unit);
            int maxAllowed = Math.min(Math.max(maxPerCarrier, Vars.state.rules.unitCap / 2), carriers * maxPerCarrier);
            if(activeDrones >= maxAllowed){
                timer = Math.min(timer, spawnTime * 0.9f);
                return;
            }
            super.update(unit);
        }
    }

    public static void load(){
        loadTartarusDrone();
        loadAether();
        loadNemesis();
        loadTartarus();
        loadChronos();
    }

    private static void loadTartarusDrone(){
        OFUnitTypes.tartarusDrone = new UnitType("tartarus-drone"){{
            constructor = UnitEntity::create;
            flying = true;
            lowAltitude = true;
            hitSize = 15f;
            health = 2200f;
            armor = 7f;
            speed = 4.4f;
            rotateSpeed = 9f;
            accel = 0.14f;
            drag = 0.06f;
            fogRadius = 22f;
            drawCell = true;
            createScorch = false;

            engineSize = 3.4f;
            engineOffset = 6.3f;
            engineColor = orangeFlame;
            trailLength = 10;
            trailColor = orangeFlame;

            weapons.add(new Weapon(){{
                x = 2.4f;
                y = -0.8f;
                shootY = 1.8f;
                mirror = true;
                alternate = true;
                rotate = false;
                reload = 6f; // doubled to 12f on mirrored copy
                shootCone = 20f;
                shootSound = Sounds.shootLancer;
                bullet = new BasicBulletType(8.2f, 56f){{
                    lifetime = 28f;
                    width = 6f;
                    height = 11f;
                    homingPower = 0.06f;
                    homingRange = 110f;
                    frontColor = Color.white;
                    backColor = trailColor = hitColor = orangeFlame;
                    trailLength = 6;
                    trailWidth = 1.4f;
                    shootEffect = Fx.shootSmallColor;
                    hitEffect = Fx.hitBulletColor;
                    despawnEffect = Fx.hitBulletColor;
                }};
            }});
        }};
    }

    /** 3. Titanium Mothership (T10): 38-tile shield/support flagship with concentric plasma rings & EMP orb. */
    private static void loadAether(){
        Color[] plasmaBeamColors = {
            Color.valueOf("4bb8ff66"),
            coreCyan,
            Color.white
        };

        OFUnitTypes.aether = new OFShipUnitType("aether"){{
            constructor = UnitEntity::create;
            hitSize = 180f;
            health = 115000f;
            armor = 38f;
            speed = 1.15f;
            rotateSpeed = 1.25f;
            accel = 0.06f;
            drag = 0.048f;
            fogRadius = 72f;
            immunities.addAll(StatusEffects.electrified, StatusEffects.shocked);

            engineSize = 0f;
            trailLength = 34;
            trailColor = cyanFlame;
            heatGlowColor = cyanGlow;
            hasShieldNodes = true;
            shieldNodeX = 14.32f * S;
            shieldNodeY = 8.24f * S;
            shieldNodeColor = cyanGlow;

            for(float[] pos : new float[][]{
                {28.44f, -35.80f, 3.0f, 13f},
                {23.38f, -32.80f, 3.3f, 15f},
                {16.65f, -42.60f, 4.0f, 19f},
                {10.54f, -47.20f, 4.4f, 22f}
            }){
                thrusters.add(new ThrusterSpec(-pos[0] * S, pos[1] * S, pos[2] * S, pos[3] * S, cyanFlame));
                thrusters.add(new ThrusterSpec(pos[0] * S, pos[1] * S, pos[2] * S, pos[3] * S, cyanFlame));
            }

            parts.add(
                new HaloPart(){{
                    x = 0f;
                    y = 0.05f * S;
                    hollow = true;
                    shapes = 6;
                    sides = 4;
                    radius = 2.6f * S;
                    radiusTo = 3.2f * S;
                    stroke = 1.1f * S;
                    strokeTo = 1.8f * S;
                    haloRadius = 11.4f * S;
                    haloRadiusTo = 12.8f * S;
                    haloRotateSpeed = 0.7f;
                    shapeRotation = 45f;
                    color = cyanFlame;
                    colorTo = Color.white;
                    progress = PartProgress.warmup;
                    layerOffset = 0.03f;
                }},
                new HaloPart(){{
                    x = 0f;
                    y = 0.05f * S;
                    shapes = 8;
                    sides = 3;
                    radius = 1.7f * S;
                    triLength = 3.2f * S;
                    triLengthTo = 5.0f * S;
                    tri = true;
                    haloRadius = 7.4f * S;
                    haloRotateSpeed = -1.35f;
                    color = cyanGlow;
                    colorTo = Color.white;
                    progress = PartProgress.warmup;
                    layerOffset = 0.04f;
                }},
                new HaloPart(){{
                    x = 0f;
                    y = 0.05f * S;
                    hollow = true;
                    shapes = 4;
                    sides = 4;
                    radius = 1.9f * S;
                    stroke = 1.2f * S;
                    haloRadius = 4.2f * S;
                    haloRotateSpeed = 2.1f;
                    color = Color.white;
                    progress = PartProgress.time;
                    clampProgress = false;
                    layerOffset = 0.05f;
                }}
            );

            abilities.addAll(
                new ForceFieldAbility(280f, 8f, 15000f, 60f * 8f, 6, 0f),
                new RepairFieldAbility(220f, 90f, 280f),
                new StatusFieldAbility(StatusEffects.overclock, 60f * 4f, 60f * 5f, 280f){{
                    color = cyanGlow;
                }}
            );

            // 1. Forward Heavy Plasma / EMP Cannon (mirror=false, weapon[0])
            weapons.add(new Weapon(){{
                x = 0f;
                y = 34f * S;
                shootY = 6.35f * S;
                mirror = false;
                rotate = false;
                reload = 95f;
                shootCone = 14f;
                shake = 5f;
                shootSound = Sounds.shootMalign;
                bullet = new EmpBulletType(){{
                    speed = 5.6f;
                    lifetime = 115f; // ~644 range past 180 hitSize standoff
                    damage = 750f;
                    splashDamage = 520f;
                    splashDamageRadius = 110f;
                    radius = 125f;
                    timeDuration = 60f * 6f;
                    powerDamageScl = 2.2f;
                    powerSclDecrease = 0.2f;
                    status = StatusEffects.electrified;
                    statusDuration = 60f * 5f;
                    hitPowerEffect = Fx.hitEmpSpark;
                    chainEffect = Fx.chainEmp;
                    hitColor = backColor = trailColor = cyanFlame;
                    frontColor = Color.white;
                    width = 26f;
                    height = 26f;
                    sprite = "large-orb";
                    trailLength = 16;
                    trailWidth = 5f;
                    trailEffect = aetherOrbTrail;
                    trailInterval = 3f;
                    shootEffect = aetherOrbTrail;
                    hitEffect = aetherEmpHit;
                    despawnEffect = aetherEmpHit;
                }};
            }});

            // 2. Three pairs of mirrored wing laser turrets
            for(float[] wpos : new float[][]{
                {12.69f * S, 23.77f * S, 44f},
                {15.85f * S, 16.42f * S, 52f},
                {23.02f * S, -2.89f * S, 60f}
            }){
                weapons.add(new Weapon("orbital-rail-fortress-aether-turret"){{
                    x = wpos[0];
                    y = wpos[1];
                    shootY = 9f * S;
                    mirror = true;
                    alternate = false;
                    useAttackRange = false;
                    rotate = true;
                    rotateSpeed = 7.5f;
                    reload = wpos[2] * 0.5f;
                    recoil = 2.2f * S;
                    shake = 1.5f;
                    heatColor = cyanGlow;
                    shootSound = Sounds.shootLancer;
                    bullet = new LaserBulletType(195f){{
                        colors = plasmaBeamColors;
                        length = 600f;
                        width = 24f;
                        lifetime = 18f;
                        sideLength = 38f;
                        sideWidth = 0.75f;
                        status = StatusEffects.shocked;
                        statusDuration = 60f * 2f;
                        shootEffect = Fx.lancerLaserShoot;
                        hitEffect = Fx.hitLancer;
                        hitColor = cyanGlow;
                    }};
                }});
            }

            // 3. Wing PD turrets
            weapons.add(createShipPd("orbital-rail-fortress-aether-pd", 16.28f * S, 0.89f * S, 8f * S, true, 5f, 360f, cyanGlow));
            weapons.add(createShipPd("orbital-rail-fortress-aether-pd", 43.24f * S, -27.44f * S, 8f * S, true, 5f, 360f, cyanGlow));
        }};
    }

    /**
     * 4. Giant Railgun Sniper (Glass Cannon T10, 38 tiles long):
     * {@code singleTarget = true} + responsive {@code rotateSpeed = 1.45f} ensures AI locks and tracks
     * the exact same target with its hull and fixed spinal railgun without mismatching side PD targets.
     */
    private static void loadNemesis(){
        Color blueGlow = Color.valueOf("73dcff");
        Color radHeat = Color.valueOf("ff8c38");

        OFUnitTypes.nemesis = new OFShipUnitType("nemesis"){{
            constructor = UnitEntity::create;
            hitSize = 148f;
            health = 52000f;
            armor = 18f;
            speed = 1.15f;
            rotateSpeed = 1.45f; // brisk 180-deg turn in ~2s so fixed spinal railgun reliably tracks moving targets under AI
            accel = 0.06f;
            drag = 0.045f;
            fogRadius = 96f;
            faceTarget = true;
            singleTarget = true; // forces hull faceTarget() and fixed weapon[0] to lock the exact same target (PD ignores singleTarget)
            immunities.addAll(StatusEffects.electrified, StatusEffects.shocked);

            engineSize = 0f;
            trailLength = 28;
            trailColor = blueVernier;
            heatGlowColor = blueGlow;
            hasRailChargeChannel = true;
            railStartY = -12.96f * S;
            railEndY = 42.64f * S;
            railWidth = 3.8f;
            railSparkSpread = 6.5f;
            railChargeColor = blueGlow;
            ventX = 11.5f * S;
            ventY = -3.7f * S;

            thrusters.add(new ThrusterSpec(-8.15f * S, -47.82f * S, 4.6f * S, 24f * S, blueVernier));
            thrusters.add(new ThrusterSpec(8.15f * S, -47.82f * S, 4.6f * S, 24f * S, blueVernier));
            thrusters.add(new ThrusterSpec(0f, -43.19f * S, 3.4f * S, 16f * S, cyanFlame));
            thrusters.add(new ThrusterSpec(-16.06f * S, -43.19f * S, 1.9f * S, 10f * S, blueVernier, Color.white, -1));
            thrusters.add(new ThrusterSpec(-14.08f * S, -43.85f * S, 1.9f * S, 10f * S, blueVernier, Color.white, -1));
            thrusters.add(new ThrusterSpec(14.08f * S, -43.85f * S, 1.9f * S, 10f * S, blueVernier, Color.white, 1));
            thrusters.add(new ThrusterSpec(16.06f * S, -43.19f * S, 1.9f * S, 10f * S, blueVernier, Color.white, 1));

            parts.add(
                new RegionPart("-radiator"){{
                    x = -11.5f * S;
                    y = -3.7f * S;
                    mirror = true;
                    moveX = -2.6f * S;
                    progress = PartProgress.recoil;
                    heatProgress = PartProgress.heat;
                    heatColor = radHeat;
                    layerOffset = 0.01f;
                }},
                new ShapePart(){{
                    x = 0f;
                    y = 42.64f * S;
                    circle = true;
                    hollow = true;
                    radius = 12f * S;
                    radiusTo = 1.8f * S;
                    stroke = 0.0f;
                    strokeTo = 5.5f;
                    color = Color.clear;
                    colorTo = blueGlow;
                    progress = PartProgress.charge;
                    layerOffset = 0.05f;
                }}
            );

            abilities.add(new MoveEffectAbility(0f, -15f * S, blueGlow, Fx.sparkShoot, 18f));

            // 1. Primary Hyper-Velocity Orbital Railgun (weapon[0])
            weapons.add(new Weapon(){{
                x = 0f;
                y = 0f;
                shootY = 42.64f * S;
                mirror = false;
                rotate = false;
                reload = 60f * 7f;
                shoot = new ShootPattern(){{
                    firstShotDelay = 60f * 1.8f;
                }};
                shootCone = 9f; // forgiving enough for AI turns while keeping true fixed-bow aiming feel
                recoil = 8f * S;
                recoilPow = 2.2f;
                recoilTime = 90f;
                shake = 18f;
                heatColor = Color.white;
                chargeSound = OFSounds.charge;
                shootSound = Sounds.shootConquer;
                bullet = createShipRailBullet(1120f, 14500f, 0.85f, 0.85f, 14f,
                    nemesisChargeEffect, nemesisRailShoot, nemesisRailPoint, nemesisRailImpact);
            }});

            // 2. Wing twin PD turrets protecting against interceptors/missiles
            weapons.add(createShipPd("orbital-rail-fortress-nemesis-pd", 22.29f * S, -29.07f * S, 7.5f * S, true, 5f, 340f, blueGlow));
        }};
    }

    /** 2. Erekir Strike Carrier (T11, 40 tiles long): asymmetric starboard battery, twin bow railguns, runway spawning drones. */
    private static void loadTartarus(){
        Color heatOrange = Color.valueOf("ff6a00");

        OFUnitTypes.tartarus = new OFShipUnitType("tartarus"){{
            constructor = UnitEntity::create;
            hitSize = 172f;
            health = 165000f;
            armor = 48f;
            speed = 1.0f;
            rotateSpeed = 1.15f;
            accel = 0.06f;
            drag = 0.045f;
            fogRadius = 70f;
            immunities.addAll(StatusEffects.burning, StatusEffects.melting);

            engineSize = 0f;
            trailLength = 32;
            trailColor = orangeFlame;
            heatGlowColor = Color.valueOf("ff7a29");
            hasRadar = true;
            radarX = 13.98f * S;
            radarY = -24.86f * S;
            radarSpinSpeed = 2.6f;

            hasRunwayLights = true;
            runwayX = -14.86f * S;
            runwayHalfWidth = 2.5f * S;
            runwayYStart = -26.2f * S;
            runwayYEnd = 3.5f * S;
            runwayLightRadius = 2.6f;
            runwayLightCount = 8;

            thrusters.add(new ThrusterSpec(-14.34f * S, -46.25f * S, 3.8f * S, 18f * S, orangeFlame, orangeFlameHot, 0));
            thrusters.add(new ThrusterSpec(14.34f * S, -46.25f * S, 3.8f * S, 18f * S, orangeFlame, orangeFlameHot, 0));
            thrusters.add(new ThrusterSpec(-7.74f * S, -49.11f * S, 4.6f * S, 23f * S, orangeFlame, orangeFlameHot, 0));
            thrusters.add(new ThrusterSpec(7.74f * S, -49.11f * S, 4.6f * S, 23f * S, orangeFlame, orangeFlameHot, 0));

            parts.add(
                new RegionPart("-railplate"){{
                    x = -9.1f * S;
                    y = 33.5f * S;
                    mirror = true;
                    moveX = -2.2f * S;
                    moveY = -2.0f * S;
                    progress = PartProgress.recoil;
                    heatProgress = PartProgress.heat;
                    heatColor = heatOrange;
                    layerOffset = 0.02f;
                }},
                new ShapePart(){{
                    x = -6.79f * S;
                    y = 26f * S;
                    mirror = true;
                    circle = false;
                    sides = 4;
                    radius = 0.9f * S;
                    radiusTo = 2.0f * S;
                    moveY = 14f * S;
                    color = Color.clear;
                    colorTo = heatOrange;
                    progress = PartProgress.charge;
                    layerOffset = 0.04f;
                }}
            );

            abilities.add(new OFCappedSpawnAbility(OFUnitTypes.tartarusDrone, 60f * 10f, -14.86f * S, -1.93f * S, 4){{
                spawnEffect = tartarusLaunchFx;
            }});

            // 1. Twin Bow Railguns (weapon[0])
            weapons.add(new Weapon(){{
                x = 6.79f * S;
                y = 38f * S;
                shootY = 10.2f * S;
                mirror = true;
                alternate = false;
                rotate = false;
                reload = 110f;
                shoot = new ShootPattern(){{
                    firstShotDelay = 55f;
                }};
                shootCone = 10f;
                recoil = 4.2f * S;
                shake = 6f;
                heatColor = heatOrange;
                shootSound = Sounds.shootConquer;
                bullet = createShipRailBullet(840f, 2400f, 0.72f, 0.6f, 6f,
                    Fx.shootBigColor, nemesisRailShoot, tartarusRailPoint, tartarusRailImpact);
            }});

            // 2. Asymmetric starboard heavy turret
            weapons.add(new Weapon("orbital-rail-fortress-tartarus-turret"){{
                x = 11.1f * S;
                y = -16.26f * S;
                mirror = false;
                useAttackRange = false;
                rotate = true;
                rotateSpeed = 5.5f;
                reload = 28f;
                shootY = 9f * S;
                recoil = 2.4f * S;
                heatColor = heatOrange;
                shootSound = Sounds.shootArtillerySmall;
                bullet = new BasicBulletType(12.5f, 380f){{
                    lifetime = 62f;
                    width = 16f;
                    height = 24f;
                    pierce = true;
                    pierceCap = 3;
                    frontColor = Color.white;
                    backColor = trailColor = hitColor = orangeFlame;
                    trailLength = 11;
                    trailWidth = 3.2f;
                    shootEffect = chronosCannonShoot;
                    hitEffect = tartarusRailImpact;
                    despawnEffect = tartarusRailImpact;
                }};
            }});

            // 3. Asymmetric starboard & centerline PD/autocannon array
            for(float[] pos : new float[][]{
                {0.0f, 14.83f * S},
                {10.0f * S, 1.6f * S},
                {20.16f * S, 1.82f * S},
                {20.16f * S, -5.68f * S},
                {20.16f * S, -16.48f * S}
            }){
                weapons.add(new Weapon("orbital-rail-fortress-tartarus-pd"){{
                    x = pos[0];
                    y = pos[1];
                    mirror = false;
                    useAttackRange = false;
                    rotate = true;
                    rotateSpeed = 9f;
                    reload = 14f;
                    shootY = 7f * S;
                    recoil = 1.6f * S;
                    heatColor = heatOrange;
                    shootSound = Sounds.shootSpectre;
                    bullet = new BasicBulletType(13f, 95f){{
                        lifetime = 58f;
                        width = 9f;
                        height = 16f;
                        frontColor = Color.white;
                        backColor = trailColor = hitColor = orangeFlame;
                        trailLength = 6;
                        shootEffect = Fx.shootSmallColor;
                        hitEffect = Fx.hitBulletColor;
                    }};
                }});
            }

            weapons.add(createShipPd("orbital-rail-fortress-tartarus-pd", 24.14f * S, -34.56f * S, 7f * S, false, 6f, 350f, orangeFlame));
        }};
    }

    /** 1. Serpulo Dreadnought (T12, 40 tiles long): flagship with 2x3 bow torpedoes, 10 broadside cannons, cyan reactor, 7 thrusters. */
    private static void loadChronos(){
        OFUnitTypes.chronos = new OFShipUnitType("chronos"){{
            constructor = UnitEntity::create;
            hitSize = 195f;
            health = 240000f;
            armor = 70f;
            speed = 0.68f;
            rotateSpeed = 0.95f;
            accel = 0.045f;
            drag = 0.035f;
            fogRadius = 76f;
            immunities.addAll(StatusEffects.burning, StatusEffects.melting, StatusEffects.electrified);

            engineSize = 0f;
            trailLength = 34;
            trailColor = orangeFlame;
            heatGlowColor = coreCyan;
            heatPulseBase = 0.48f;
            heatPulseAmp = 0.34f;

            for(float[] tpos : new float[][]{
                {-18.46f, -45.63f, 3.6f, 16f},
                {-11.88f, -48.05f, 4.5f, 22f},
                {-7.25f, -45.41f, 3.6f, 16f},
                {0.0f, -42.55f, 4.0f, 18f},
                {7.25f, -45.41f, 3.6f, 16f},
                {11.88f, -48.05f, 4.5f, 22f},
                {18.46f, -45.63f, 3.6f, 16f}
            }){
                thrusters.add(new ThrusterSpec(tpos[0] * S, tpos[1] * S, tpos[2] * S, tpos[3] * S, orangeFlame, orangeFlameHot, 0));
            }

            deathExplosionEffect = new MultiEffect(
                Fx.reactorExplosion,
                new WaveEffect(){{
                    colorFrom = coreCyan;
                    colorTo = Color.white;
                    sizeFrom = 20f;
                    sizeTo = 360f;
                    strokeFrom = 14f;
                    strokeTo = 0f;
                    lifetime = 65f;
                }},
                new WaveEffect(){{
                    colorFrom = orangeFlame;
                    colorTo = Color.clear;
                    sizeFrom = 24f;
                    sizeTo = 260f;
                    strokeFrom = 9f;
                    strokeTo = 0f;
                    lifetime = 50f;
                }}
            );

            parts.add(
                new RegionPart("-core-glow"){{
                    x = 0f;
                    y = -12.43f * S;
                    blending = Blending.additive;
                    color = coreCyan.cpy().a(0.55f);
                    colorTo = Color.white.cpy().a(0.9f);
                    progress = PartProgress.time.sin(0.08f, 0.5f).add(0.5f);
                    clampProgress = true;
                    layerOffset = 0.02f;
                }},
                new HaloPart(){{
                    x = 0f;
                    y = -12.43f * S;
                    shapes = 6;
                    sides = 3;
                    tri = true;
                    radius = 2.0f * S;
                    triLength = 3.2f * S;
                    haloRadius = 7.6f * S;
                    haloRotateSpeed = 0.65f;
                    color = coreCyan;
                    progress = PartProgress.time;
                    clampProgress = false;
                    layerOffset = 0.03f;
                }},
                new HaloPart(){{
                    x = 0f;
                    y = -12.43f * S;
                    shapes = 4;
                    sides = 4;
                    radius = 1.6f * S;
                    haloRadius = 5.1f * S;
                    haloRotateSpeed = -1.1f;
                    color = Color.white;
                    progress = PartProgress.time;
                    clampProgress = false;
                    layerOffset = 0.04f;
                }}
            );
            for(float[] cellPos : new float[][]{
                {0f, -20.34f * S}, {-7.97f * S, -12.43f * S}, {7.97f * S, -12.43f * S}
            }){
                parts.add(new ShapePart(){{
                    x = cellPos[0];
                    y = cellPos[1];
                    circle = true;
                    hollow = false;
                    radius = 1.6f * S;
                    radiusTo = 2.5f * S;
                    color = coreCyan.cpy().a(0.28f);
                    colorTo = Color.white.cpy().a(0.7f);
                    progress = PartProgress.time.sin(0.09f, 0.5f).add(0.5f);
                    layerOffset = 0.02f;
                }});
            }

            abilities.addAll(
                new ArmorPlateAbility(){{
                    drawPlate = false;
                    drawShine = true;
                    shineSuffix = "";
                    healthMultiplier = 0.28f;
                    color = coreCyan;
                }},
                new ShieldRegenFieldAbility(420f, 22000f, 90f, 340f)
            );

            // 1. Primary 2x3 Bow Homing Torpedo Racks
            weapons.add(new MissilePodWeapon(){{
                x = 8.88f * S;
                y = 32.0f * S;
                shootY = 0f;
                mirror = true;
                alternate = false;
                rotate = false;
                shootCone = 360f;
                reload = 75f;
                inaccuracy = 16f;
                velocityRnd = 0.15f;
                shootSound = OFSounds.missile;
                shoot.shotDelay = 4f;
                cellRadius = 0.95f * S;
                cells = new float[]{
                    -2.0f * S, 0f,
                    0.0f, 0f,
                    2.0f * S, 0f
                };
                bullet = new GuidedMissileBulletType(4.9f, 115f){{
                    lifetime = 155f;
                    splashDamage = 95f;
                    splashDamageRadius = 34f;
                    homingPower = 0.09f;
                    homingRange = 360f;
                    weaveMag = 3.0f;
                    weaveScale = 6f;
                    width = 11f;
                    height = 19f;
                    trailLength = 12;
                    trailWidth = 2.8f;
                    trailEffect = Fx.missileTrail;
                    trailInterval = 2f;
                    backColor = trailColor = hitColor = orangeFlame;
                    frontColor = Color.white;
                    hitEffect = chronosBlastHit;
                    despawnEffect = chronosBlastHit;
                }};
            }});

            // 2. Five pairs of rotating broadside heavy twin cannons
            for(float[] tpos : new float[][]{
                {12.81f * S, 19.24f * S, 14f},
                {13.69f * S, 11.66f * S, 16f},
                {17.42f * S, 3.63f * S, 18f},
                {20.28f * S, -5.39f * S, 20f},
                {17.42f * S, -21.22f * S, 22f}
            }){
                weapons.add(new Weapon("orbital-rail-fortress-chronos-turret"){{
                    x = tpos[0];
                    y = tpos[1];
                    shootY = 7.5f * S;
                    mirror = true;
                    alternate = false;
                    useAttackRange = false;
                    rotate = true;
                    rotateSpeed = 5.2f;
                    reload = tpos[2] * 0.7f;
                    recoil = 2.8f * S;
                    shake = 1.5f;
                    heatColor = muzzleGold;
                    shootSound = Sounds.shootArtillery;
                    bullet = new BasicBulletType(12f, 145f){{
                        lifetime = 62f;
                        splashDamage = 135f;
                        splashDamageRadius = 38f;
                        width = 13f;
                        height = 22f;
                        frontColor = Color.white;
                        backColor = trailColor = hitColor = muzzleGold;
                        trailLength = 9;
                        trailWidth = 2.6f;
                        shootEffect = chronosCannonShoot;
                        hitEffect = chronosBlastHit;
                        despawnEffect = chronosBlastHit;
                    }};
                }});
            }

            // 3. Wingtip twin PD turrets
            weapons.add(createShipPd("orbital-rail-fortress-chronos-pd", 27.32f * S, -28.04f * S, 7.5f * S, true, 4.5f, 360f, coreCyan));
        }};
    }
}
