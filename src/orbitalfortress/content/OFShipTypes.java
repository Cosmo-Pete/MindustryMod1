package orbitalfortress.content;

import arc.graphics.*;
import arc.math.*;
import arc.util.*;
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
 * Defines the four orbital flagship classes (Aether, Nemesis, Tartarus, Chronos)
 * plus Tartarus's autonomous strike drone. Loaded from {@link OFUnitTypes#load()}.
 */
public class OFShipTypes{
    private static final Color orangeFlame = Color.valueOf("ff8b38");
    private static final Color orangeFlameHot = Color.valueOf("ffe39e");
    private static final Color cyanFlame = Color.valueOf("57dcff");
    private static final Color blueVernier = Color.valueOf("4bb8ff");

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
            hitSize = 10f;
            health = 1600f;
            armor = 6f;
            speed = 4.2f;
            rotateSpeed = 9f;
            accel = 0.14f;
            drag = 0.06f;
            fogRadius = 18f;
            drawCell = true;
            createScorch = false;

            engineSize = 2.6f;
            engineOffset = 6.5f;
            engineColor = orangeFlame;
            trailLength = 8;
            trailColor = orangeFlame;

            weapons.add(new Weapon(){{
                x = 2.8f;
                y = 1.5f;
                mirror = true;
                alternate = true;
                rotate = false;
                reload = 6f; // doubled to 12f on mirrored copy
                shootCone = 20f;
                shootSound = Sounds.shootLancer;
                bullet = new BasicBulletType(7.5f, 48f){{
                    lifetime = 26f;
                    width = 5f;
                    height = 9f;
                    homingPower = 0.06f;
                    homingRange = 90f;
                    frontColor = Color.white;
                    backColor = trailColor = hitColor = orangeFlame;
                    trailLength = 5;
                    trailWidth = 1.2f;
                    shootEffect = Fx.shootSmallColor;
                    hitEffect = Fx.hitBulletColor;
                    despawnEffect = Fx.hitBulletColor;
                }};
            }});
        }};
    }

    /** 3. Titanium Mothership: wide shield/support flagship with concentric counter-rotating plasma rings & EMP orb. */
    private static void loadAether(){
        Color cyanGlow = Color.valueOf("73f2ff");
        Color[] plasmaBeamColors = {
            Color.valueOf("4bb8ff66"),
            Color.valueOf("66ecff"),
            Color.white
        };

        OFUnitTypes.aether = new OFShipUnitType("aether"){{
            constructor = UnitEntity::create;
            hitSize = 74f;
            health = 140000f;
            armor = 42f;
            speed = 1.25f;
            rotateSpeed = 1.2f;
            accel = 0.065f;
            drag = 0.048f;
            fogRadius = 56f;
            immunities.addAll(StatusEffects.electrified, StatusEffects.shocked);

            engineSize = 0f;
            trailLength = 26;
            trailColor = cyanFlame;
            heatGlowColor = cyanGlow;
            hasShieldNodes = true;
            shieldNodeX = 14.32f;
            shieldNodeY = 8.24f;
            shieldNodeColor = cyanGlow;

            // 8 rear delta-wing cyan plasma thrusters
            for(float[] pos : new float[][]{
                {28.44f, -33.74f, 3.0f, 13f},
                {23.38f, -36.47f, 3.3f, 15f},
                {16.65f, -42.35f, 4.0f, 19f},
                {10.54f, -44.03f, 4.4f, 22f}
            }){
                thrusters.add(new ThrusterSpec(-pos[0], pos[1], pos[2], pos[3], cyanFlame));
                thrusters.add(new ThrusterSpec(pos[0], pos[1], pos[2], pos[3], cyanFlame));
            }

            // Counter-rotating concentric plasma core rings centered on (0, 0.05)
            parts.add(
                new HaloPart(){{
                    x = 0f;
                    y = 0.05f;
                    shapes = 6;
                    sides = 4;
                    radius = 2.6f;
                    radiusTo = 3.2f;
                    haloRadius = 11.2f;
                    haloRadiusTo = 12.6f;
                    haloRotateSpeed = 0.7f;
                    shapeRotation = 45f;
                    color = cyanFlame;
                    colorTo = Color.white;
                    progress = PartProgress.warmup;
                    layerOffset = 0.02f;
                }},
                new HaloPart(){{
                    x = 0f;
                    y = 0.05f;
                    shapes = 8;
                    sides = 3;
                    radius = 1.8f;
                    triLength = 3.5f;
                    triLengthTo = 5.4f;
                    tri = true;
                    haloRadius = 7.4f;
                    haloRotateSpeed = -1.35f;
                    color = Color.white;
                    colorTo = cyanGlow;
                    progress = PartProgress.warmup;
                    layerOffset = 0.03f;
                }},
                new HaloPart(){{
                    x = 0f;
                    y = 0.05f;
                    shapes = 4;
                    sides = 4;
                    radius = 2.0f;
                    haloRadius = 4.2f;
                    haloRotateSpeed = 2.1f;
                    color = cyanGlow;
                    progress = PartProgress.time;
                    clampProgress = false;
                    layerOffset = 0.04f;
                }}
            );

            abilities.addAll(
                new ForceFieldAbility(180f, 22f, 28000f, 60f * 8f, 6, 0f),
                new RepairFieldAbility(350f, 90f, 175f),
                new StatusFieldAbility(StatusEffects.overclock, 60f * 4f, 60f * 5f, 175f){{
                    color = cyanGlow;
                }}
            );

            // 1. Forward Heavy Plasma / EMP Cannon (mirror=false, weapon[0])
            weapons.add(new Weapon(){{
                x = 0f;
                y = 34f;
                shootY = 6.35f;
                mirror = false;
                rotate = false;
                reload = 95f;
                shootCone = 12f;
                shake = 4f;
                shootSound = Sounds.shootMalign;
                bullet = new EmpBulletType(){{
                    speed = 4.8f;
                    lifetime = 92f; // ~440 range
                    damage = 900f;
                    splashDamage = 650f;
                    splashDamageRadius = 85f;
                    radius = 95f;
                    timeDuration = 60f * 6f;
                    powerDamageScl = 1.6f;
                    powerSclDecrease = 0.3f;
                    status = StatusEffects.electrified;
                    statusDuration = 60f * 5f;
                    hitPowerEffect = Fx.hitEmpSpark;
                    chainEffect = Fx.chainEmp;
                    hitColor = backColor = trailColor = cyanFlame;
                    frontColor = Color.white;
                    width = 16f;
                    height = 16f;
                    sprite = "large-orb";
                    trailLength = 12;
                    trailWidth = 3.2f;
                    shootEffect = Fx.hitEmpSpark;
                    hitEffect = Fx.instHit;
                    despawnEffect = Fx.hitEmpSpark;
                }};
            }});

            // 2. Three pairs of mirrored wing laser turrets
            for(float[] wpos : new float[][]{
                {12.69f, 23.77f, 44f},
                {15.85f, 16.42f, 52f},
                {23.02f, -2.89f, 60f}
            }){
                weapons.add(new Weapon("orbital-rail-fortress-aether-turret"){{
                    x = wpos[0];
                    y = wpos[1];
                    shootY = 9f;
                    mirror = true;
                    alternate = true;
                    useAttackRange = false;
                    rotate = true;
                    rotateSpeed = 7.5f;
                    reload = wpos[2] * 0.5f; // mirrored doubles reload
                    recoil = 2.2f;
                    shake = 1.5f;
                    heatColor = cyanGlow;
                    shootSound = Sounds.shootLancer;
                    bullet = new LaserBulletType(360f){{
                        colors = plasmaBeamColors;
                        length = 290f;
                        width = 14f;
                        lifetime = 16f;
                        sideLength = 24f;
                        sideWidth = 0.7f;
                        status = StatusEffects.shocked;
                        statusDuration = 60f * 2f;
                        shootEffect = Fx.hitLancer;
                        hitColor = cyanGlow;
                    }};
                }});
            }

            // 3. Two pairs of mirrored point-defense turrets on inner/outer wings
            for(float[] pdpos : new float[][]{
                {16.28f, 0.89f},
                {43.24f, -27.44f}
            }){
                weapons.add(new PointDefenseWeapon("orbital-rail-fortress-aether-pd"){{
                    x = pdpos[0];
                    y = pdpos[1];
                    shootY = 8f;
                    mirror = true;
                    alternate = false;
                    useAttackRange = false;
                    reload = 5f;
                    rotateSpeed = 12f;
                    targetInterval = 5f;
                    targetSwitchInterval = 8f;
                    shootSound = Sounds.shootSegment;
                    color = cyanGlow;
                    bullet = new BulletType(){{
                        shootEffect = Fx.sparkShoot;
                        hitEffect = Fx.pointHit;
                        maxRange = 200f;
                        damage = 55f;
                    }};
                }});
            }
        }};
    }

    /** 4. Giant Railgun Sniper (Glass Cannon): extreme range, 2.4s barrel charge & cooling radiator vents. */
    private static void loadNemesis(){
        Color blueGlow = Color.valueOf("73dcff");
        Color radHeat = Color.valueOf("ff8c38");

        OFUnitTypes.nemesis = new OFShipUnitType("nemesis"){{
            constructor = UnitEntity::create;
            hitSize = 58f;
            health = 48000f;
            armor = 18f;
            speed = 1.0f;
            rotateSpeed = 0.48f; // slow hull traverse forces careful positioning
            accel = 0.05f;
            drag = 0.04f;
            fogRadius = 72f;
            faceTarget = true;
            immunities.addAll(StatusEffects.electrified, StatusEffects.shocked);

            engineSize = 0f;
            trailLength = 20;
            trailColor = blueVernier;
            heatGlowColor = blueGlow;
            hasRailChargeChannel = true;
            railStartY = -12.96f;
            railEndY = 42.64f;
            railWidth = 2.4f;
            railChargeColor = blueGlow;
            ventX = 11.83f;
            ventY = -3.7f;

            // 2 massive rear main drives + center boost + 4 turning verniers
            thrusters.add(new ThrusterSpec(-8.15f, -47.82f, 4.6f, 24f, blueVernier));
            thrusters.add(new ThrusterSpec(8.15f, -47.82f, 4.6f, 24f, blueVernier));
            thrusters.add(new ThrusterSpec(0f, -43.19f, 3.4f, 16f, cyanFlame));
            thrusters.add(new ThrusterSpec(-16.01f, -43.19f, 1.9f, 10f, blueVernier, Color.white, -1));
            thrusters.add(new ThrusterSpec(-14.03f, -43.85f, 1.9f, 10f, blueVernier, Color.white, -1));
            thrusters.add(new ThrusterSpec(14.14f, -43.85f, 1.9f, 10f, blueVernier, Color.white, 1));
            thrusters.add(new ThrusterSpec(16.12f, -43.19f, 1.9f, 10f, blueVernier, Color.white, 1));

            // Ribbed radiators slide outward & glow hot during recoil (weapon[0]) + contracting muzzle ring on charge
            parts.add(
                new RegionPart("-radiator"){{
                    x = -11.83f;
                    y = -3.7f;
                    mirror = true;
                    moveX = -4.2f;
                    progress = PartProgress.recoil;
                    heatProgress = PartProgress.heat;
                    heatColor = radHeat;
                    layerOffset = 0.01f;
                }},
                new ShapePart(){{
                    x = 0f;
                    y = 42.64f;
                    circle = true;
                    hollow = true;
                    radius = 13f;
                    radiusTo = 1.6f;
                    stroke = 0.35f;
                    strokeTo = 2.2f;
                    color = blueVernier;
                    colorTo = Color.white;
                    progress = PartProgress.charge;
                    layerOffset = 0.05f;
                }}
            );

            // Glass cannon: subtle ambient electrical slipstream instead of protective shield
            abilities.add(new MoveEffectAbility(0f, -15f, blueGlow, Fx.sparkShoot, 18f));

            // 1. Primary Hyper-Velocity Orbital Railgun (weapon[0])
            weapons.add(new Weapon(){{
                x = 0f;
                y = 0f;
                shootY = 42.64f;
                mirror = false;
                rotate = false;
                reload = 60f * 9f; // 9 s reload
                shoot = new ShootPattern(){{
                    firstShotDelay = 60f * 2.4f; // 2.4 s progressive barrel charge
                }};
                shootCone = 2.5f;
                recoil = 8f;
                recoilPow = 2.2f;
                recoilTime = 90f;
                shake = 16f;
                heatColor = Color.white;
                chargeSound = Sounds.chargeVela;
                shootSound = Sounds.shootConquer;
                bullet = new RailBulletType(){{
                    length = 720f; // 90 tiles range across the map
                    damage = 9500f;
                    pierceDamageFactor = 0.85f;
                    buildingDamageMultiplier = 0.7f;
                    hitShake = 12f;
                    chargeEffect = Fx.lancerLaserCharge;
                    shootEffect = Fx.instShoot;
                    hitEffect = Fx.instHit;
                    pierceEffect = Fx.railHit;
                    smokeEffect = Fx.smokeCloud;
                    pointEffect = Fx.instTrail;
                    despawnEffect = Fx.instBomb;
                    pointEffectSpace = 18f;
                }};
            }});

            // 2. Wing twin PD turrets protecting the glass cannon against interceptors/missiles
            weapons.add(new PointDefenseWeapon("orbital-rail-fortress-nemesis-pd"){{
                x = 22.29f;
                y = -29.07f;
                shootY = 7.5f;
                mirror = true;
                alternate = false;
                useAttackRange = false;
                reload = 5f;
                rotateSpeed = 11f;
                targetInterval = 5f;
                targetSwitchInterval = 8f;
                shootSound = Sounds.shootSegment;
                color = blueGlow;
                bullet = new BulletType(){{
                    shootEffect = Fx.sparkShoot;
                    hitEffect = Fx.pointHit;
                    maxRange = 175f;
                    damage = 45f;
                }};
            }});
        }};
    }

    /** 2. Erekir Strike Carrier: asymmetric starboard gun battery, twin bow railguns, left landing runway spawning drones. */
    private static void loadTartarus(){
        Color heatOrange = Color.valueOf("ff6a00");

        OFUnitTypes.tartarus = new OFShipUnitType("tartarus"){{
            constructor = UnitEntity::create;
            hitSize = 68f;
            health = 165000f;
            armor = 48f;
            speed = 1.05f;
            rotateSpeed = 1.05f;
            accel = 0.06f;
            drag = 0.045f;
            fogRadius = 52f;
            immunities.addAll(StatusEffects.burning, StatusEffects.melting);

            engineSize = 0f;
            trailLength = 24;
            trailColor = orangeFlame;
            heatGlowColor = Color.valueOf("ff7a29");
            hasRadar = true;
            radarX = 13.98f;
            radarY = -24.86f;
            radarSpinSpeed = 2.6f;

            hasRunwayLights = true;
            runwayX = -14.86f;
            runwayHalfWidth = 3.8f;
            runwayYStart = -26.2f;
            runwayYEnd = 3.5f;
            runwayLightCount = 8;

            // 4 rear Erekir thrusters
            thrusters.add(new ThrusterSpec(-14.31f, -46.25f, 3.8f, 18f, orangeFlame, orangeFlameHot, 0));
            thrusters.add(new ThrusterSpec(14.36f, -46.25f, 3.8f, 18f, orangeFlame, orangeFlameHot, 0));
            thrusters.add(new ThrusterSpec(-7.68f, -49.11f, 4.6f, 23f, orangeFlame, orangeFlameHot, 0));
            thrusters.add(new ThrusterSpec(7.79f, -49.11f, 4.6f, 23f, orangeFlame, orangeFlameHot, 0));

            // Bow railgun sliding cooling plates & glowing orange charge coils (linked to weapon[0] = twin railguns)
            parts.add(
                new RegionPart("-railplate"){{
                    x = -9.1f;
                    y = 33.5f;
                    mirror = true;
                    moveX = -2.2f;
                    moveY = -2.0f;
                    progress = PartProgress.recoil;
                    heatProgress = PartProgress.heat;
                    heatColor = heatOrange;
                    layerOffset = 0.02f;
                }},
                new ShapePart(){{
                    x = -6.79f;
                    y = 26f;
                    mirror = true;
                    circle = false;
                    sides = 4;
                    radius = 0.9f;
                    radiusTo = 2.0f;
                    moveY = 14f;
                    color = Color.clear;
                    colorTo = heatOrange;
                    progress = PartProgress.charge;
                    layerOffset = 0.04f;
                }}
            );

            // Left landing runway periodically launches custom strike drones
            abilities.add(new UnitSpawnAbility(OFUnitTypes.tartarusDrone, 60f * 10f, -14.86f, -1.93f){{
                spawnEffect = new MultiEffect(Fx.spawn, Fx.smokeCloud);
            }});

            // 1. Twin Bow Railguns (weapon[0], mirror=true -> halved reload base so actual is 3.7s)
            weapons.add(new Weapon(){{
                x = 6.79f;
                y = 38f;
                shootY = 10.2f;
                mirror = true;
                alternate = false;
                rotate = false;
                reload = 110f; // 220f actual after UnitType.init mirroring
                shoot = new ShootPattern(){{
                    firstShotDelay = 55f;
                }};
                shootCone = 6f;
                recoil = 4.2f;
                shake = 5f;
                heatColor = heatOrange;
                shootSound = Sounds.shootConquer;
                bullet = new RailBulletType(){{
                    length = 540f;
                    damage = 2400f;
                    pierceDamageFactor = 0.72f;
                    buildingDamageMultiplier = 0.6f;
                    hitShake = 5f;
                    chargeEffect = Fx.shootBigColor;
                    shootEffect = Fx.instShoot;
                    hitEffect = Fx.instHit;
                    pierceEffect = Fx.railHit;
                    pointEffect = Fx.instTrail;
                    despawnEffect = Fx.instBomb;
                    pointEffectSpace = 20f;
                }};
            }});

            // 2. Asymmetric starboard heavy turret (mirror=false, rotate=true)
            weapons.add(new Weapon("orbital-rail-fortress-tartarus-turret"){{
                x = 11.1f;
                y = -16.26f;
                mirror = false;
                useAttackRange = false;
                rotate = true;
                rotateSpeed = 5.5f;
                reload = 28f;
                shootY = 9f;
                recoil = 2.4f;
                heatColor = heatOrange;
                shootSound = Sounds.shootArtillerySmall;
                bullet = new BasicBulletType(10f, 380f){{
                    lifetime = 38f;
                    width = 10f;
                    height = 16f;
                    pierce = true;
                    pierceCap = 3;
                    frontColor = Color.white;
                    backColor = trailColor = hitColor = orangeFlame;
                    trailLength = 7;
                    trailWidth = 2f;
                    shootEffect = Fx.shootBigColor;
                    hitEffect = Fx.blastExplosion;
                }};
            }});

            // 3. Asymmetric starboard & centerline PD/autocannon array (mirror=false)
            for(float[] pos : new float[][]{
                {0.0f, 14.83f},
                {10.0f, 1.6f},
                {20.16f, 1.82f},
                {20.16f, -5.68f},
                {20.16f, -16.48f}
            }){
                weapons.add(new Weapon("orbital-rail-fortress-tartarus-pd"){{
                    x = pos[0];
                    y = pos[1];
                    mirror = false;
                    useAttackRange = false;
                    rotate = true;
                    rotateSpeed = 9f;
                    reload = 14f;
                    shootY = 7f;
                    recoil = 1.6f;
                    heatColor = heatOrange;
                    shootSound = Sounds.shootSpectre;
                    bullet = new BasicBulletType(11f, 95f){{
                        lifetime = 30f;
                        width = 6f;
                        height = 11f;
                        frontColor = Color.white;
                        backColor = trailColor = hitColor = orangeFlame;
                        trailLength = 4;
                        shootEffect = Fx.shootSmallColor;
                        hitEffect = Fx.hitBulletColor;
                    }};
                }});
            }

            // Starboard rear point-defense turret
            weapons.add(new PointDefenseWeapon("orbital-rail-fortress-tartarus-pd"){{
                x = 24.14f;
                y = -34.56f;
                mirror = false;
                useAttackRange = false;
                rotate = true;
                rotateSpeed = 12f;
                reload = 6f;
                shootY = 7f;
                targetInterval = 5f;
                targetSwitchInterval = 8f;
                shootSound = Sounds.shootSegment;
                color = orangeFlame;
                bullet = new BulletType(){{
                    shootEffect = Fx.sparkShoot;
                    hitEffect = Fx.pointHit;
                    maxRange = 180f;
                    damage = 50f;
                }};
            }});
        }};
    }

    /** 1. Serpulo Dreadnought (T12): massive slow heavy fortress with bow missile pods, 5 broadside turret pairs, cyan reactor, 7 thrusters. */
    private static void loadChronos(){
        Color coreCyan = Color.valueOf("66e8ff");
        Color muzzleGold = Color.valueOf("ffbf40");

        OFUnitTypes.chronos = new OFShipUnitType("chronos"){{
            constructor = UnitEntity::create;
            hitSize = 76f;
            health = 240000f;
            armor = 70f;
            speed = 0.62f;
            rotateSpeed = 0.65f;
            accel = 0.045f;
            drag = 0.035f;
            fogRadius = 56f;
            immunities.addAll(StatusEffects.burning, StatusEffects.melting, StatusEffects.electrified);

            engineSize = 0f;
            trailLength = 22;
            trailColor = orangeFlame;
            heatGlowColor = coreCyan;
            heatPulseBase = 0.48f;
            heatPulseAmp = 0.34f;

            // 7 rear orange thrusters measured directly from chronos.png
            for(float[] tpos : new float[][]{
                {-18.41f, -45.63f, 3.6f, 16f},
                {-11.82f, -48.05f, 4.5f, 22f},
                {-7.20f, -45.41f, 3.6f, 16f},
                {0.0f, -42.55f, 4.0f, 18f},
                {7.31f, -45.41f, 3.6f, 16f},
                {11.93f, -48.05f, 4.5f, 22f},
                {18.52f, -45.63f, 3.6f, 16f}
            }){
                thrusters.add(new ThrusterSpec(tpos[0], tpos[1], tpos[2], tpos[3], orangeFlame, orangeFlameHot, 0));
            }

            // Massive shockwave explosion on death
            deathExplosionEffect = new MultiEffect(
                Fx.reactorExplosion,
                new WaveEffect(){{
                    colorFrom = coreCyan;
                    colorTo = Color.white;
                    sizeFrom = 8f;
                    sizeTo = 175f;
                    strokeFrom = 8f;
                    strokeTo = 0f;
                    lifetime = 55f;
                }},
                new WaveEffect(){{
                    colorFrom = orangeFlame;
                    colorTo = Color.clear;
                    sizeFrom = 12f;
                    sizeTo = 120f;
                    strokeFrom = 5f;
                    strokeTo = 0f;
                    lifetime = 40f;
                }}
            );

            // Rotating HaloPart rings & pulsing core lens around (0, -12.43) + 4 side cell pulse nodes
            parts.add(
                new RegionPart("-core-glow"){{
                    x = 0f;
                    y = -12.43f;
                    blending = Blending.additive;
                    color = coreCyan.cpy().a(0.55f);
                    colorTo = Color.white.cpy().a(0.9f);
                    progress = PartProgress.time.sin(0.08f, 0.5f).add(0.5f);
                    clampProgress = true;
                    layerOffset = 0.02f;
                }},
                new HaloPart(){{
                    x = 0f;
                    y = -12.43f;
                    shapes = 6;
                    sides = 3;
                    tri = true;
                    radius = 2.0f;
                    triLength = 3.2f;
                    haloRadius = 7.6f;
                    haloRotateSpeed = 0.65f;
                    color = coreCyan;
                    progress = PartProgress.time;
                    clampProgress = false;
                    layerOffset = 0.03f;
                }},
                new HaloPart(){{
                    x = 0f;
                    y = -12.43f;
                    shapes = 4;
                    sides = 4;
                    radius = 1.6f;
                    haloRadius = 5.1f;
                    haloRotateSpeed = -1.1f;
                    color = Color.white;
                    progress = PartProgress.time;
                    clampProgress = false;
                    layerOffset = 0.04f;
                }}
            );
            for(float[] cellPos : new float[][]{
                {0f, -4.51f}, {0f, -20.34f}, {-7.97f, -12.43f}, {7.97f, -12.43f}
            }){
                parts.add(new ShapePart(){{
                    x = cellPos[0];
                    y = cellPos[1];
                    circle = true;
                    hollow = false;
                    radius = 1.6f;
                    radiusTo = 2.5f;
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
                new ShieldRegenFieldAbility(420f, 22000f, 90f, 120f)
            );

            // 1. Primary 2x4 Bow Homing Missile Racks (exact 8 warhead coordinates)
            weapons.add(new MissilePodWeapon(){{
                x = 8.08f;
                y = 32.44f;
                mirror = true;
                alternate = false;
                rotate = false;
                shootCone = 360f;
                reload = 90f; // 3 s actual after mirroring
                inaccuracy = 16f;
                velocityRnd = 0.15f;
                shootSound = OFSounds.missile;
                shoot.shotDelay = 4f;
                cellRadius = 0.9f;
                cells = new float[]{
                    -2.64f, 0f,
                    -0.88f, 0f,
                    0.88f, 0f,
                    2.64f, 0f
                };
                bullet = new GuidedMissileBulletType(4.1f, 95f){{
                    lifetime = 115f; // ~470 range
                    splashDamage = 85f;
                    splashDamageRadius = 26f;
                    homingPower = 0.09f;
                    homingRange = 280f;
                    weaveMag = 2.4f;
                    weaveScale = 5f;
                    width = 7f;
                    height = 12f;
                    trailLength = 8;
                    trailWidth = 1.6f;
                    trailEffect = Fx.missileTrail;
                    trailInterval = 2.5f;
                    backColor = trailColor = hitColor = orangeFlame;
                    frontColor = Color.white;
                    hitEffect = Fx.blastExplosion;
                    despawnEffect = Fx.blastExplosion;
                }};
            }});

            // 2. Five pairs of rotating broadside heavy twin cannons (mirror=true, rotate=true)
            for(float[] tpos : new float[][]{
                {12.81f, 19.24f, 14f},
                {13.69f, 11.66f, 16f},
                {17.42f, 3.63f, 18f},
                {20.28f, -5.39f, 20f},
                {17.42f, -21.22f, 22f}
            }){
                weapons.add(new Weapon("orbital-rail-fortress-chronos-turret"){{
                    x = tpos[0];
                    y = tpos[1];
                    shootY = 7.5f;
                    mirror = true;
                    alternate = true;
                    useAttackRange = false;
                    rotate = true;
                    rotateSpeed = 5.2f;
                    reload = tpos[2]; // 28-44 ticks actual
                    recoil = 2.8f;
                    shake = 1.5f;
                    heatColor = muzzleGold;
                    shootSound = Sounds.shootArtillery;
                    bullet = new FlakBulletType(8.5f, 140f){{
                        lifetime = 44f; // ~374 range
                        splashDamage = 135f;
                        splashDamageRadius = 30f;
                        explodeRange = 24f;
                        collidesGround = true;
                        width = 8f;
                        height = 14f;
                        frontColor = Color.white;
                        backColor = trailColor = hitColor = muzzleGold;
                        trailLength = 6;
                        shootEffect = Fx.shootBig2;
                        hitEffect = Fx.flakExplosionBig;
                        despawnEffect = Fx.flakExplosionBig;
                    }};
                }});
            }

            // 3. Wingtip twin PD turrets
            weapons.add(new PointDefenseWeapon("orbital-rail-fortress-chronos-pd"){{
                x = 27.32f;
                y = -28.04f;
                shootY = 7.5f;
                mirror = true;
                alternate = false;
                useAttackRange = false;
                reload = 4.5f;
                rotateSpeed = 12f;
                targetInterval = 5f;
                targetSwitchInterval = 8f;
                shootSound = Sounds.shootSegment;
                color = coreCyan;
                bullet = new BulletType(){{
                    shootEffect = Fx.sparkShoot;
                    hitEffect = Fx.pointHit;
                    maxRange = 200f;
                    damage = 55f;
                }};
            }});
        }};
    }
}
