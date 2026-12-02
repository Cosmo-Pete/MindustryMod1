package orbitalfortress.content;

import arc.graphics.*;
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

    /** Shared point-defense laser turret builder for orbital warships. */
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
                damage = 55f;
            }};
        }};
    }

    /** Shared railgun bullet builder for piercing orbital cannons. */
    private static RailBulletType createShipRailBullet(float rangeLen, float dmg, float pierceRetention,
                                                       float buildingMult, float shakeAmt, Effect chargeFx){
        return new RailBulletType(){{
            length = rangeLen;
            damage = dmg;
            pierceDamageFactor = pierceRetention;
            buildingDamageMultiplier = buildingMult;
            hitShake = shakeAmt;
            chargeEffect = chargeFx;
            shootEffect = Fx.instShoot;
            hitEffect = Fx.instHit;
            pierceEffect = Fx.railHit;
            smokeEffect = Fx.smokeCloud;
            pointEffect = Fx.instTrail;
            despawnEffect = Fx.instBomb;
            pointEffectSpace = 18f;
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

            engineSize = 2.4f;
            engineOffset = 4.2f;
            engineColor = orangeFlame;
            trailLength = 8;
            trailColor = orangeFlame;

            weapons.add(new Weapon(){{
                x = 1.6f;
                y = -0.5f;
                shootY = 1.2f;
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

    /** 3. Titanium Mothership (T10): wide shield/support flagship with concentric plasma rings & EMP orb. */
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
            health = 115000f;
            armor = 38f;
            speed = 1.15f;
            rotateSpeed = 1.15f;
            accel = 0.06f;
            drag = 0.048f;
            fogRadius = 54f;
            immunities.addAll(StatusEffects.electrified, StatusEffects.shocked);

            engineSize = 0f;
            trailLength = 26;
            trailColor = cyanFlame;
            heatGlowColor = cyanGlow;
            hasShieldNodes = true;
            shieldNodeX = 14.32f;
            shieldNodeY = 8.24f;
            shieldNodeColor = cyanGlow;

            // 8 rear delta-wing cyan plasma thrusters aligned directly with wing trailing nozzles
            for(float[] pos : new float[][]{
                {28.44f, -35.80f, 3.0f, 13f},
                {23.38f, -32.80f, 3.3f, 15f},
                {16.65f, -42.60f, 4.0f, 19f},
                {10.54f, -47.20f, 4.4f, 22f}
            }){
                thrusters.add(new ThrusterSpec(-pos[0], pos[1], pos[2], pos[3], cyanFlame));
                thrusters.add(new ThrusterSpec(pos[0], pos[1], pos[2], pos[3], cyanFlame));
            }

            // Counter-rotating concentric plasma core rings centered on (0, 0.05) with hollow rings for high contrast
            parts.add(
                new HaloPart(){{
                    x = 0f;
                    y = 0.05f;
                    hollow = true;
                    shapes = 6;
                    sides = 4;
                    radius = 2.6f;
                    radiusTo = 3.2f;
                    stroke = 1.1f;
                    strokeTo = 1.8f;
                    haloRadius = 11.4f;
                    haloRadiusTo = 12.8f;
                    haloRotateSpeed = 0.7f;
                    shapeRotation = 45f;
                    color = cyanFlame;
                    colorTo = Color.white;
                    progress = PartProgress.warmup;
                    layerOffset = 0.03f;
                }},
                new HaloPart(){{
                    x = 0f;
                    y = 0.05f;
                    shapes = 8;
                    sides = 3;
                    radius = 1.7f;
                    triLength = 3.2f;
                    triLengthTo = 5.0f;
                    tri = true;
                    haloRadius = 7.4f;
                    haloRotateSpeed = -1.35f;
                    color = cyanGlow;
                    colorTo = Color.white;
                    progress = PartProgress.warmup;
                    layerOffset = 0.04f;
                }},
                new HaloPart(){{
                    x = 0f;
                    y = 0.05f;
                    hollow = true;
                    shapes = 4;
                    sides = 4;
                    radius = 1.9f;
                    stroke = 1.2f;
                    haloRadius = 4.2f;
                    haloRotateSpeed = 2.1f;
                    color = Color.white;
                    progress = PartProgress.time;
                    clampProgress = false;
                    layerOffset = 0.05f;
                }}
            );

            abilities.addAll(
                new ForceFieldAbility(180f, 8f, 15000f, 60f * 8f, 6, 0f),
                new RepairFieldAbility(220f, 90f, 175f),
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
                    damage = 750f;
                    splashDamage = 520f;
                    splashDamageRadius = 85f;
                    radius = 95f;
                    timeDuration = 60f * 6f;
                    powerDamageScl = 2.2f;
                    powerSclDecrease = 0.2f;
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

            // 2. Three pairs of mirrored wing laser turrets (independent fire, extended length so all 6 engage at AI standoff)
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
                    alternate = false; // prevent single-side lockup when one wing acquires out-of-range edges
                    useAttackRange = false;
                    rotate = true;
                    rotateSpeed = 7.5f;
                    reload = wpos[2] * 0.5f; // doubled to wpos[2] per turret on init
                    recoil = 2.2f;
                    shake = 1.5f;
                    heatColor = cyanGlow;
                    shootSound = Sounds.shootLancer;
                    bullet = new LaserBulletType(195f){{
                        colors = plasmaBeamColors;
                        length = 390f;
                        width = 13f;
                        lifetime = 16f;
                        sideLength = 22f;
                        sideWidth = 0.7f;
                        status = StatusEffects.shocked;
                        statusDuration = 60f * 2f;
                        shootEffect = Fx.hitLancer;
                        hitColor = cyanGlow;
                    }};
                }});
            }

            // 3. Two pairs of mirrored point-defense turrets on inner/outer wings
            weapons.add(createShipPd("orbital-rail-fortress-aether-pd", 16.28f, 0.89f, 8f, true, 5f, 200f, cyanGlow));
            weapons.add(createShipPd("orbital-rail-fortress-aether-pd", 43.24f, -27.44f, 8f, true, 5f, 200f, cyanGlow));
        }};
    }

    /** 4. Giant Railgun Sniper (Glass Cannon T10): extreme range, 2.0s progressive barrel charge & cooling radiator vents. */
    private static void loadNemesis(){
        Color blueGlow = Color.valueOf("73dcff");
        Color radHeat = Color.valueOf("ff8c38");

        OFUnitTypes.nemesis = new OFShipUnitType("nemesis"){{
            constructor = UnitEntity::create;
            hitSize = 58f;
            health = 52000f;
            armor = 18f;
            speed = 1.0f;
            rotateSpeed = 0.85f;
            accel = 0.055f;
            drag = 0.042f;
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
            railWidth = 1.45f;
            railChargeColor = blueGlow;
            ventX = 11.5f;
            ventY = -3.7f;

            // 2 massive rear main drives + center boost + 4 turning verniers (exact symmetric X)
            thrusters.add(new ThrusterSpec(-8.15f, -47.82f, 4.6f, 24f, blueVernier));
            thrusters.add(new ThrusterSpec(8.15f, -47.82f, 4.6f, 24f, blueVernier));
            thrusters.add(new ThrusterSpec(0f, -43.19f, 3.4f, 16f, cyanFlame));
            thrusters.add(new ThrusterSpec(-16.06f, -43.19f, 1.9f, 10f, blueVernier, Color.white, -1));
            thrusters.add(new ThrusterSpec(-14.08f, -43.85f, 1.9f, 10f, blueVernier, Color.white, -1));
            thrusters.add(new ThrusterSpec(14.08f, -43.85f, 1.9f, 10f, blueVernier, Color.white, 1));
            thrusters.add(new ThrusterSpec(16.06f, -43.19f, 1.9f, 10f, blueVernier, Color.white, 1));

            // Ribbed radiators slide cleanly along recessed bay; idle muzzle ring starts invisible (Color.clear)
            parts.add(
                new RegionPart("-radiator"){{
                    x = -11.5f;
                    y = -3.7f;
                    mirror = true;
                    moveX = -2.6f;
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
                    radius = 12f;
                    radiusTo = 1.6f;
                    stroke = 0.0f;
                    strokeTo = 2.2f;
                    color = Color.clear;
                    colorTo = blueGlow;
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
                reload = 60f * 7f; // 7 s reload -> ~2,071 sniper burst DPS able to threaten shields
                shoot = new ShootPattern(){{
                    firstShotDelay = 60f * 2.0f; // 2.0 s progressive barrel charge
                }};
                shootCone = 6f;
                recoil = 8f;
                recoilPow = 2.2f;
                recoilTime = 90f;
                shake = 16f;
                heatColor = Color.white;
                chargeSound = OFSounds.charge;
                shootSound = Sounds.shootConquer;
                bullet = createShipRailBullet(720f, 14500f, 0.85f, 0.85f, 12f, Fx.lancerLaserCharge);
            }});

            // 2. Wing twin PD turrets protecting the glass cannon against interceptors/missiles
            weapons.add(createShipPd("orbital-rail-fortress-nemesis-pd", 22.29f, -29.07f, 7.5f, true, 5f, 185f, blueGlow));
        }};
    }

    /** 2. Erekir Strike Carrier (T11): asymmetric starboard gun battery, twin bow railguns, left landing runway spawning drones. */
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
            runwayHalfWidth = 2.5f; // matches runway deck curbs
            runwayYStart = -26.2f;
            runwayYEnd = 3.5f;
            runwayLightCount = 8;

            // 4 rear Erekir thrusters (exact symmetric X)
            thrusters.add(new ThrusterSpec(-14.34f, -46.25f, 3.8f, 18f, orangeFlame, orangeFlameHot, 0));
            thrusters.add(new ThrusterSpec(14.34f, -46.25f, 3.8f, 18f, orangeFlame, orangeFlameHot, 0));
            thrusters.add(new ThrusterSpec(-7.74f, -49.11f, 4.6f, 23f, orangeFlame, orangeFlameHot, 0));
            thrusters.add(new ThrusterSpec(7.74f, -49.11f, 4.6f, 23f, orangeFlame, orangeFlameHot, 0));

            // Bow railgun sliding cooling plates (with -heat sprite) & glowing orange charge coils (linked to weapon[0])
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

            // Left landing runway launches capped strike drones without starving team factories
            abilities.add(new OFCappedSpawnAbility(OFUnitTypes.tartarusDrone, 60f * 10f, -14.86f, -1.93f, 4){{
                spawnEffect = new MultiEffect(Fx.spawn, Fx.smokeCloud);
            }});

            // 1. Twin Bow Railguns (weapon[0], mirror=true -> 220f actual reload = 3.67s)
            weapons.add(new Weapon(){{
                x = 6.79f;
                y = 38f;
                shootY = 10.2f;
                mirror = true;
                alternate = false;
                rotate = false;
                reload = 110f;
                shoot = new ShootPattern(){{
                    firstShotDelay = 55f;
                }};
                shootCone = 6f;
                recoil = 4.2f;
                shake = 5f;
                heatColor = heatOrange;
                shootSound = Sounds.shootConquer;
                bullet = createShipRailBullet(540f, 2400f, 0.72f, 0.6f, 5f, Fx.shootBigColor);
            }});

            // 2. Asymmetric starboard heavy turret (mirror=false, range 484u > 429u AI standoff)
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
                bullet = new BasicBulletType(11f, 380f){{
                    lifetime = 44f; // 484 range covers 429 AI standoff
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

            // 3. Asymmetric starboard & centerline PD/autocannon array (mirror=false, range 456u > 429u standoff)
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
                    bullet = new BasicBulletType(12f, 95f){{
                        lifetime = 38f; // 456 range covers 429 AI standoff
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
            weapons.add(createShipPd("orbital-rail-fortress-tartarus-pd", 24.14f, -34.56f, 7f, false, 6f, 185f, orangeFlame));
        }};
    }

    /** 1. Serpulo Dreadnought (T12): massive flagship with 2x3 bow torpedo racks, 5 broadside turret pairs, cyan reactor, 7 thrusters. */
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

            // 7 rear orange thrusters (exact symmetric X)
            for(float[] tpos : new float[][]{
                {-18.46f, -45.63f, 3.6f, 16f},
                {-11.88f, -48.05f, 4.5f, 22f},
                {-7.25f, -45.41f, 3.6f, 16f},
                {0.0f, -42.55f, 4.0f, 18f},
                {7.25f, -45.41f, 3.6f, 16f},
                {11.88f, -48.05f, 4.5f, 22f},
                {18.46f, -45.63f, 3.6f, 16f}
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

            // Rotating HaloPart rings & pulsing core lens around (0, -12.43) + 3 actual cyan side cell nodes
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
                {0f, -20.34f}, {-7.97f, -12.43f}, {7.97f, -12.43f}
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
                new ShieldRegenFieldAbility(420f, 22000f, 90f, 180f)
            );

            // 1. Primary 2x3 Bow Homing Torpedo Racks (6 warheads matching chronos.png bays, shootY=0)
            weapons.add(new MissilePodWeapon(){{
                x = 8.88f;
                y = 32.0f;
                shootY = 0f;
                mirror = true;
                alternate = false;
                rotate = false;
                shootCone = 360f;
                reload = 75f; // 2.5 s actual after mirroring
                inaccuracy = 16f;
                velocityRnd = 0.15f;
                shootSound = OFSounds.missile;
                shoot.shotDelay = 4f;
                cellRadius = 0.95f;
                cells = new float[]{
                    -2.0f, 0f,
                    0.0f, 0f,
                    2.0f, 0f
                };
                bullet = new GuidedMissileBulletType(4.1f, 115f){{
                    lifetime = 115f; // ~470 range
                    splashDamage = 95f;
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

            // 2. Five pairs of rotating broadside heavy twin cannons (independent fire, full direct + splash impact)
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
                    alternate = false; // prevent single-side lockup on wide dreadnought hull
                    useAttackRange = false;
                    rotate = true;
                    rotateSpeed = 5.2f;
                    reload = tpos[2] * 0.7f; // doubled on init -> ~20-31t independent fire per side
                    recoil = 2.8f;
                    shake = 1.5f;
                    heatColor = muzzleGold;
                    shootSound = Sounds.shootArtillery;
                    bullet = new BasicBulletType(11f, 145f){{
                        lifetime = 42f; // 462 range so even rear pairs reach past 374 AI standoff
                        splashDamage = 135f;
                        splashDamageRadius = 30f;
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
            weapons.add(createShipPd("orbital-rail-fortress-chronos-pd", 27.32f, -28.04f, 7.5f, true, 4.5f, 200f, coreCyan));
        }};
    }
}
