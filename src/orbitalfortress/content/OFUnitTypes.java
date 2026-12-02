package orbitalfortress.content;

import arc.graphics.*;
import arc.math.*;
import arc.math.geom.*;
import mindustry.content.*;
import mindustry.entities.bullet.*;
import mindustry.entities.part.*;
import mindustry.entities.part.DrawPart.*;
import mindustry.entities.abilities.*;
import mindustry.entities.pattern.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.type.weapons.*;
import orbitalfortress.entities.*;
import orbitalfortress.type.*;
import orbitalfortress.type.OFTankUnitType.*;

public class OFUnitTypes{
    public static UnitType solaris, tartarusDrone;
    public static SiegeTankUnitType hyperion, seraphim, valkyrie, aurelius;
    public static OFShipUnitType aether, nemesis, tartarus, chronos;

    /** Shared front twin-gun turret factory for Seraphim and Valkyrie. */
    static Weapon createFrontGun(String spriteName, float wx, float wy, float wShootY, float wReload,
                                 float bulletSpeed, float bulletDamage, float bulletLifetime, boolean hitsAir){
        return new Weapon(spriteName){{
            x = wx;
            y = wy;
            mirror = true;
            alternate = true;
            useAttackRange = false;
            rotate = true;
            rotateSpeed = 6f;
            reload = wReload;
            shootY = wShootY;
            recoil = 1.5f;
            inaccuracy = 2f;
            shootSound = Sounds.shoot;
            shoot = new ShootAlternate(3.5f);

            bullet = new BasicBulletType(bulletSpeed, bulletDamage){{
                width = 7f;
                height = 14f;
                lifetime = bulletLifetime;
                collidesAir = hitsAir;
                backColor = hitColor = Color.valueOf("ffb33f");
                frontColor = Color.white;
                hitEffect = Fx.hitBulletColor;
            }};
        }};
    }

    /**
     * Adds mirrored anchor legs that are invisible (zero size, tucked under the hull) while driving and slide out,
     * grow and unfold with the main weapon's warmup. The leg sprite ({@code <unit><suffix>}) has its hip at the
     * centre and points {@code baseAngle} degrees when unrotated. Hips are right-side positions (world units).
     */
    static void addAnchorLegs(SiegeTankUnitType type, String suffix, float baseAngle, float legLength, float inset, float[][] hips, float[] dirs){
        Vec2[] feet = new Vec2[hips.length];
        for(int i = 0; i < hips.length; i++){
            float hx = hips[i][0], hy = hips[i][1], dir = dirs[i];
            float d = hips.length <= 1 ? 0f : 0.28f * i / (hips.length - 1);
            feet[i] = new Vec2().trns(dir, legLength).add(hx, hy);
            type.parts.add(new RegionPart(suffix){{
                mirror = true;
                under = true;
                progress = PartProgress.warmup.compress(d, 0.72f + d).curve(Interp.pow2Out);
                growProgress = PartProgress.warmup.compress(d, 0.60f + d).curve(Interp.pow3Out);
                x = hx - inset;
                y = hy;
                xScl = yScl = 0f;
                growX = growY = 1f;
                rotation = -100f - baseAngle;
                moveX = inset;
                moveRot = dir + 100f;
            }});
        }
        Vec2[] all = new Vec2[type.anchorFeet.length + feet.length];
        System.arraycopy(type.anchorFeet, 0, all, 0, type.anchorFeet.length);
        System.arraycopy(feet, 0, all, type.anchorFeet.length, feet.length);
        type.anchorFeet = all;
    }

    public static void load(){
        // T9 siege tank. Sprite: assets/sprites/units/solaris.png (300x159 px, front facing up).
        // For comparison, the vanilla T5 tank "conquer" has 22000 health and 26 armor.
        solaris = new RailTankUnitType("solaris"){{
            constructor = TankUnit::create;
            trackPoints = new Vec2[]{new Vec2(16.5f, -16f)};
            trackWidth = 7f;

            // animated treads (frames in assets/sprites/units/treads) and rail slot glow
            treadAnims = new TreadAnim[]{
                new TreadAnim(-16.5f, 11.625f, 8),
                new TreadAnim(16.5f, 11.625f, 8)
            };
            railStart = -16.4f;
            railEnd = 18.6f;

            // radar dish (solaris-radar.png) spins on its mount; smoke from the three rear exhausts while driving
            spinners = new Spinner[]{new Spinner("radar", 19.5f, -11.125f, 1.6f)};
            exhausts = new Vec2[]{new Vec2(-6.25f, -17.1f), new Vec2(0f, -17.6f), new Vec2(6.25f, -17.1f)};

            hitSize = 60f;
            health = 60000f;
            armor = 38f;
            speed = 0.4f;
            rotateSpeed = 0.6f;
            crushDamage = 8f;
            crushFragile = true;
            floorMultiplier = 0.3f;
            faceTarget = true;
            // the satellite dish gives a huge sight radius, shared with the whole team (tiles)
            fogRadius = 70f;

            // 4 light corner struts (solaris-leg.png, hip at its centre, points 40.9 deg): the fastest anchoring
            // of the faction, about 1.5 s, so it can relocate after every shot
            deploySpeed = 1f / 90f;
            addAnchorLegs(this, "-leg", 40.9f, 17.2f, 10f,
                new float[][]{{25f, -8.9f}, {24.25f, 8.6f}},
                new float[]{23.6f, 40.9f});
            immunities.addAll(StatusEffects.burning, StatusEffects.melting);

            tankMoveSound = Sounds.tankMoveHeavy;

            drawCell = true; // <name>-cell.png: gold trim takes the team colour (and darkens/flickers when damaged)
            anchorSound = OFSounds.anchor;
            treadRects = new Rect[0];

            // Main rail cannon: fixed in the central slot of the hull, fires from the front end of the slot,
            // only while anchored. RailTankUnitType turns the anchored hull to aim it.
            weapons.add(new SiegeWeapon(){{
                x = 0f;
                y = 0f;
                shootY = 18.6f;
                mirror = false;
                rotate = false;
                shootCone = 3f;
                minWarmup = 0.95f;
                linearWarmup = true;
                shootWarmupSpeed = 1f / 90f;
                reload = 240f;
                recoil = 0f;
                shake = 6f;
                shootSound = Sounds.shootConquer;

                bullet = new RailBulletType(){{
                    length = 420f;
                    damage = 2600f;
                    buildingDamageMultiplier = 0.3f;
                    pierceDamageFactor = 0.6f;
                    hitShake = 6f;
                    shootEffect = Fx.instShoot;
                    hitEffect = Fx.instHit;
                    pierceEffect = Fx.railHit;
                    smokeEffect = Fx.smokeCloud;
                    pointEffect = Fx.instTrail;
                    despawnEffect = Fx.instBomb;
                    pointEffectSpace = 20f;
                }};
            }});

            // Point-defense laser turret on the left hardpoint (solaris-turret.png, pivot at its centre):
            // shoots down incoming missiles, shells and bullets.
            weapons.add(new PointDefenseWeapon("orbital-rail-fortress-solaris-turret"){{
                x = -17f;
                y = -6.875f;
                mirror = false;
                useAttackRange = false;
                shootY = 9.5f;
                reload = 7f;
                rotateSpeed = 8f;
                targetInterval = 6f;
                targetSwitchInterval = 10f;
                shootSound = Sounds.shootSegment;
                color = Color.valueOf("8fd8ff");

                bullet = new BulletType(){{
                    shootEffect = Fx.sparkShoot;
                    hitEffect = Fx.pointHit;
                    maxRange = 170f;
                    damage = 45f;
                }};
            }});
        }};

        // T10 beam fortress. Sprites: hyperion.png (hull, 352x230 px), hyperion-leg.png (one anchor leg,
        // drawn 8 times), hyperion-battery.png (side turret). Anchoring logic lives in SiegeTankUnitType.
        hyperion = new SiegeTankUnitType("hyperion"){{
            constructor = TankUnit::create;
            trackPoints = new Vec2[]{new Vec2(24f, -28f)};
            trackWidth = 10f;

            hitSize = 72f;
            health = 120000f;
            armor = 50f;
            speed = 0.35f;
            rotateSpeed = 0.5f;
            crushDamage = 12f;
            crushFragile = true;
            floorMultiplier = 0.3f;
            // the hull never turns toward targets; only the reactor turret does
            faceTarget = false;
            anchoredTurnSpeed = 0f;
            fogRadius = 44f;
            immunities.addAll(StatusEffects.burning, StatusEffects.melting);

            tankMoveSound = Sounds.tankMoveHeavy;
            drawCell = true; // <name>-cell.png: gold trim takes the team colour (and darkens/flickers when damaged)
            anchorSound = OFSounds.anchor;
            treadRects = new Rect[0];

            // charge glow sits on the reactor dome: 17.5 units along the barrel from the turret pivot
            reactorY = 17.5f;
            // the rail slug leaves a shockwave around the anchors (no beam any more)
            shockwaveOnBeamEnd = false;
            shockwaveOnSalvo = true;
            salvoShockwaveDelay = 4f;

            // smoke from the rear exhaust stacks while driving
            exhausts = new Vec2[]{new Vec2(-12f, -27.5f), new Vec2(12f, -27.5f), new Vec2(0f, -28.5f)};

            treadAnims = new TreadAnim[]{
                new TreadAnim(-24.375f, 25.5f, 9),
                new TreadAnim(24.625f, 25.5f, 9),
                new TreadAnim(-23.25f, -25.5f, 5),
                new TreadAnim(23.5f, -25.5f, 5)
            };

            // 8 anchors (4 per side, mirrored).
            deploySpeed = 1f / 40f;
            addAnchorLegs(this, "-leg", 33.8f, 20f, 16f,
                new float[][]{{37.4f, -18f}, {42f, -7.8f}, {42.5f, 2.4f}, {39.9f, 12.6f}},
                new float[]{8f, 24f, 38f, 52f});

            // Main weapon: the Hyperion rail driver, the golden reactor turret with twin rails in the middle of the hull
            // (sprite hyperion-reactor.png, pivot at its centre). Only the turret traverses; the anchored hull stays put.
            // Anchor (warmup) -> 2.5 s charge (anchors arc lightning) -> one giant piercing slug -> shockwave -> 6 s reload.
            weapons.add(new SiegeWeapon("orbital-rail-fortress-hyperion-reactor"){{
                x = 0f;
                y = -7.5f;
                // the slug leaves between the two rails at their muzzle (hyperion-reactor.png: rails on the reactor)
                shootY = 45f;
                mirror = false;
                rotate = true;
                rotateSpeed = 0.5f;
                shootCone = 3f;
                layerOffset = 0.01f;

                reload = 60f * 6f;
                shoot.firstShotDelay = 60f * 2.5f;
                minWarmup = 0.94f;
                linearWarmup = true;
                shootWarmupSpeed = 0.025f;
                recoil = 4f;
                recoilTime = 60f;
                shake = 8f;
                // the gold ribs glow red hot after the shot and cool down over the reload (hyperion-reactor-heat.png)
                heatColor = Color.valueOf("ff4a1f");
                cooldownTime = 60f * 6f;
                chargeSound = OFSounds.charge;
                shootSound = Sounds.shootForeshadow;

                bullet = new BasicBulletType(11f, 3800f){{
                    lifetime = 32f; // ~350 units (44 tiles)
                    width = 22f;
                    height = 46f;
                    pierce = true;
                    pierceBuilding = true;
                    pierceCap = 6;
                    pierceDamageFactor = 0.2f;
                    buildingDamageMultiplier = 0.5f;
                    splashDamage = 900f;
                    splashDamageRadius = 44f;
                    knockback = 6f;
                    status = StatusEffects.melting;
                    statusDuration = 60f * 3f;
                    backColor = trailColor = hitColor = lightColor = Color.valueOf("ffb33f");
                    frontColor = Color.white;
                    trailLength = 18;
                    trailWidth = 5f;
                    trailEffect = Fx.railTrail;
                    trailInterval = 2f;
                    chargeEffect = Fx.lancerLaserCharge;
                    shootEffect = Fx.instShoot;
                    smokeEffect = Fx.shootSmokeTitan;
                    hitEffect = Fx.hitBulletBig;
                    despawnEffect = Fx.massiveExplosion;
                    hitShake = despawnShake = 8f;
                    hitSound = Sounds.explosionArtilleryShockBig;
                }};
            }});

            // 2x triple-barrel plasma batteries on the side mounts.
            weapons.add(new Weapon("orbital-rail-fortress-hyperion-battery"){{
                x = 27.2f;
                y = -5.2f;
                mirror = true;
                alternate = false;
                useAttackRange = false;
                rotate = true;
                rotateSpeed = 2.5f;
                reload = 30f; // doubled to 60f on mirror; independent side fire prevents lockups
                recoil = 2f;
                shootY = 0f;
                heatColor = Color.valueOf("ff4a1f");
                cooldownTime = 45f;
                shootSound = Sounds.shootLaser;

                shoot = new ShootBarrel(){{
                    barrels = new float[]{-3f, 15.5f, 0f, 0f, 15.5f, 0f, 3f, 15.5f, 0f};
                    shots = 3;
                    shotDelay = 4f;
                }};

                bullet = new LaserBoltBulletType(7.5f, 80f){{
                    lifetime = 36f;
                    width = 3f;
                    height = 12f;
                    backColor = hitColor = lightColor = Color.valueOf("ffb33f");
                    frontColor = Color.white;
                    hitEffect = Fx.hitLaserColor;
                    despawnEffect = Fx.hitLaserColor;
                    // plasma bolts slow what they hit, covering the flanks while the beam works
                    status = StatusEffects.slow;
                    statusDuration = 60f * 2f;
                }};
            }});
        }};

        // T10 orbital cannon. Sprites: seraphim.png (hull 323x210 px), seraphim-leg.png, seraphim-cannon.png (breech,
        // pivot at its centre), seraphim-cannon-barrel.png (one barrel, used 3x with its own recoil), seraphim-gun.png.
        seraphim = new SiegeTankUnitType("seraphim"){{
            constructor = TankUnit::create;
            trackPoints = new Vec2[]{new Vec2(30f, -25f)};
            trackWidth = 10f;

            hitSize = 66f;
            health = 110000f;
            armor = 46f;
            speed = 0.38f;
            rotateSpeed = 0.55f;
            crushDamage = 11f;
            crushFragile = true;
            floorMultiplier = 0.3f;
            faceTarget = false;
            fogRadius = 52f;
            immunities.addAll(StatusEffects.burning, StatusEffects.melting);
            tankMoveSound = Sounds.tankMoveHeavy;
            drawCell = true; // <name>-cell.png: gold trim takes the team colour (and darkens/flickers when damaged)
            anchorSound = OFSounds.anchor;
            treadRects = new Rect[0];

            reactorGlow = false;
            shockwaveOnBeamEnd = false;
            anchoredTurnSpeed = 0f;
            deploySpeed = 1f / 120f;
            // steam from the gold vents beside the turret well after every barrel fires
            shotVents = new Vec2[]{new Vec2(14.6f, -9.5f)};
            exhausts = new Vec2[]{new Vec2(-10f, -25f), new Vec2(10f, -25f)};
            // animated treads (frames in assets/sprites/units/treads, generated from the hull sprite)
            treadAnims = new TreadAnim[]{
                new TreadAnim(-27.75f, 23.25f, 10),
                new TreadAnim(27.75f, 23.25f, 10),
                new TreadAnim(-18.75f, 23.25f, 10),
                new TreadAnim(18.75f, 23.25f, 10),
                new TreadAnim(-25.25f, -20.125f, 7),
                new TreadAnim(25.25f, -20.125f, 7),
                new TreadAnim(-15.875f, -20.125f, 7),
                new TreadAnim(15.875f, -20.125f, 7)
            };

            // 6 massive struts: 4 corners + 2 mid-side
            addAnchorLegs(this, "-leg", 31.7f, 16.75f, 14f,
                new float[][]{{35.6f, -13.7f}, {40.35f, -0.7f}, {38.7f, 14.05f}},
                new float[]{18.6f, 31.7f, 44.4f});

            // once anchored, the hull hardens behind an energy shield
            abilities.add(new AnchoredForceFieldAbility(72f, 1.6f, 6000f, 60f * 6f, 6, 0f));

            // Main turret: 360 deg, three barrels fire in sequence 1-2-3, each recoiling on its own;
            // every shell is an orbital strike marker.
            weapons.add(new SiegeWeapon("orbital-rail-fortress-seraphim-cannon"){{
                x = 0f;
                y = -3.1f;
                mirror = false;
                rotate = true;
                rotateSpeed = 0.8f;
                shootCone = 8f;
                reload = 60f * 6f;
                minWarmup = 0.95f;
                linearWarmup = true;
                shootWarmupSpeed = 1f / 120f;
                layerOffset = 0.01f;
                shake = 3f;
                recoil = 0f;
                recoils = 3;
                recoilTime = 40f;
                heatColor = Color.valueOf("ff4a1f");
                cooldownTime = 60f * 3f;
                shootSound = Sounds.shootConquer;

                shoot = new ShootBarrel(){{
                    barrels = new float[]{-8f, 20.2f, 0f, 0f, 20.2f, 0f, 8f, 20.2f, 0f};
                    shots = 3;
                    shotDelay = 18f;
                }};

                for(int i = 0; i < 3; i++){
                    int index = i;
                    parts.add(new RegionPart("-barrel"){{
                        x = (index - 1) * 8f;
                        y = 8.8f;
                        under = true;
                        mirror = false;
                        progress = PartProgress.recoil;
                        recoilIndex = index;
                        moveY = -3.5f;
                    }});
                }

                bullet = new OrbitalStrikeBulletType(4.2f, 120f){{
                    lifetime = 95f;
                    strikeDelay = 120f;
                    strikeRadius = 38f;
                    strikeDamage = 1600f;
                    shootEffect = Fx.shootBig2;
                    smokeEffect = Fx.shootSmokeTitan;
                    strikeSound = OFSounds.strike;
                }};
            }});

            // Two twin guns at the front cover the blind spot under the artillery: fast shells, also hit aircraft.
            weapons.add(createFrontGun("orbital-rail-fortress-seraphim-gun", 23.6f, 9.3f, 8.2f, 14f, 9f, 75f, 30f, true));
        }};

        // T10 missile citadel. Sprites: valkyrie.png (hull 328x230 px), valkyrie-leg.png, valkyrie-cover.png (armoured
        // hatch over each 2x2 missile block), valkyrie-gun.png. The long centre cannon is part of the hull.
        valkyrie = new SiegeTankUnitType("valkyrie"){{
            constructor = TankUnit::create;
            trackPoints = new Vec2[]{new Vec2(27f, -28f)};
            trackWidth = 10f;

            hitSize = 68f;
            health = 115000f;
            armor = 46f;
            speed = 0.37f;
            rotateSpeed = 0.55f;
            crushDamage = 11f;
            crushFragile = true;
            floorMultiplier = 0.3f;
            faceTarget = true;
            fogRadius = 46f;
            immunities.addAll(StatusEffects.burning, StatusEffects.melting);
            tankMoveSound = Sounds.tankMoveHeavy;
            drawCell = true; // <name>-cell.png: gold trim takes the team colour (and darkens/flickers when damaged)
            anchorSound = OFSounds.anchor;
            treadRects = new Rect[0];

            reactorGlow = false;
            shockwaveOnBeamEnd = false;
            anchoredTurnSpeed = 0f;
            deploySpeed = 1f / 100f;
            exhausts = new Vec2[]{new Vec2(-8f, -27f), new Vec2(8f, -27f)};
            // animated treads (frames in assets/sprites/units/treads, generated from the hull sprite)
            treadAnims = new TreadAnim[]{
                new TreadAnim(-23.25f, 24.5f, 10),
                new TreadAnim(23.25f, 24.5f, 10),
                new TreadAnim(-23.25f, -23.25f, 7),
                new TreadAnim(23.25f, -23.25f, 7)
            };

            // 8 legs around the hull damp the vibration of mass launches
            addAnchorLegs(this, "-leg", 36.3f, 17.7f, 14f,
                new float[][]{{36.4f, -18.3f}, {40f, -7.7f}, {40.5f, 2.9f}, {37.8f, 13.4f}},
                new float[]{22f, 31f, 38f, 45f});

            // missile block hatches: closed while driving, slide cleanly to the side armor rim when anchoring
            parts.add(new RegionPart("-cover"){{
                mirror = true;
                x = 25.5f;
                y = -9.6f;
                progress = PartProgress.warmup.compress(0.15f, 0.9f).curve(Interp.smooth);
                moveX = 8.5f;
                growX = -0.92f;
                growY = -0.08f;
            }});

            // Main weapon: swarm of 72 homing micro-missiles out of the 8 missile blocks (8 x 3x3 = 72 cells), only anchored.
            // Each missile leaves its own cell (flash + smoke); cells go dark and relight one by one while reloading.
            weapons.add(new MissilePodWeapon(){{
                x = 0f;
                y = 0f;
                shootY = 0f;
                mirror = false;
                rotate = false;
                shootCone = 360f;
                reload = 60f * 7f;
                minWarmup = 0.95f;
                linearWarmup = true;
                shootWarmupSpeed = 1f / 100f;
                inaccuracy = 30f;
                velocityRnd = 0.25f;
                shake = 1f;
                shootSound = OFSounds.missile;
                shoot.shotDelay = 1.8f; // one missile per cell

                // 8 blocks x 9 cells (3x3 skewed grid matching valkyrie.png) = 72 cells
                float[][] pods = {{22.58f, -5.83f}, {30.72f, -3.50f}, {22.58f, -14.78f}, {30.55f, -12.33f}};
                float[] c = new float[pods.length * 2 * 9 * 2];
                int k = 0;
                for(int row = -1; row <= 1; row++){
                    for(int col = -1; col <= 1; col++){
                        for(float[] pod : pods){
                            float cx = pod[0] + col * 1.88f - row * 0.02f;
                            float cy = pod[1] + col * 0.52f - row * 2.02f;
                            for(int side : new int[]{1, -1}){
                                c[k++] = side * cx;
                                c[k++] = cy;
                            }
                        }
                    }
                }
                cells = c;
                cellRadius = 0.85f;

                bullet = new GuidedMissileBulletType(3.7f, 38f){{
                    lifetime = 172f; // ~635 units (79 tiles)
                    splashDamage = 32f;
                    splashDamageRadius = 22f;
                    homingPower = 0.09f;
                    homingRange = 300f;
                    weaveMag = 3f;
                    weaveScale = 6f;
                    width = 7f;
                    height = 11f;
                    trailLength = 8;
                    trailWidth = 1.6f;
                    trailEffect = Fx.missileTrail;
                    trailInterval = 3f;
                    backColor = trailColor = hitColor = Color.valueOf("ffb33f");
                    frontColor = Color.white;
                    hitEffect = Fx.blastExplosion;
                    despawnEffect = Fx.blastExplosion;
                }};
            }});

            // Long centre cannon (valkyrie-cannon.png, pivot at the hull centre): traverses +-24 deg in its hull channel,
            // piercing shells against heavy targets, fires while driving too.
            weapons.add(new Weapon("orbital-rail-fortress-valkyrie-cannon"){{
                x = 0f;
                y = 0f;
                shootY = 26f;
                layerOffset = 0.001f;
                mirror = false;
                useAttackRange = false;
                rotate = true;
                rotateSpeed = 2f;
                rotationLimit = 24f;
                shootCone = 4f;
                reload = 75f;
                recoil = 2f;
                shake = 2.5f;
                shootSound = Sounds.shootScepter;

                bullet = new BasicBulletType(10f, 520f){{
                    lifetime = 34f;
                    width = 14f;
                    height = 24f;
                    pierce = true;
                    pierceBuilding = true;
                    pierceCap = 4;
                    backColor = trailColor = hitColor = Color.valueOf("ffb33f");
                    frontColor = Color.white;
                    trailLength = 7;
                    trailWidth = 2.4f;
                    shootEffect = Fx.shootBig;
                    smokeEffect = Fx.shootBigSmoke;
                    hitEffect = Fx.hitBulletBig;
                }};
            }});

            // Two front guns cover the bow.
            weapons.add(createFrontGun("orbital-rail-fortress-valkyrie-gun", 22.1f, 8.2f, 8.4f, 16f, 8.5f, 70f, 32f, false));
        }};

        // T11 land-dreadnought, a slow mobile base. Sprites: aurelius.png (hull 413x458 px, front up), aurelius-cannon.png
        // (quad turret, pivot at its centre), aurelius-railgun.png, aurelius-defense.png, aurelius-leg-diag/-side.png.
        aurelius = new SiegeTankUnitType("aurelius"){{
            constructor = TankUnit::create;
            trackPoints = new Vec2[]{new Vec2(44f, -55f), new Vec2(14f, -55f)};
            trackWidth = 11f;

            hitSize = 96f;
            health = 250000f;
            armor = 65f;
            speed = 0.35f;
            rotateSpeed = 0.4f;
            crushDamage = 16f;
            crushFragile = true;
            floorMultiplier = 0.25f;
            faceTarget = false;
            fogRadius = 58f;
            immunities.addAll(StatusEffects.burning, StatusEffects.melting, StatusEffects.slow);
            tankMoveSound = Sounds.tankMoveHeavy;
            drawCell = true; // <name>-cell.png: gold trim takes the team colour (and darkens/flickers when damaged)
            anchorSound = OFSounds.anchor;
            treadRects = new Rect[0];

            reactorGlow = false;
            shockwaveOnBeamEnd = false;
            shockwaveOnSalvo = true;
            salvoShockwaveDelay = 40f;
            shockwaveRadius = 20f * 8f;
            shockwaveDamage = 500f;
            anchoredTurnSpeed = 0f;
            lockMainForward = true;
            // 4 s to anchor (legs out, coolers, turret unlocked, shield up); about the same to pack up again
            deploySpeed = 1f / 215f;
            shotVents = new Vec2[]{new Vec2(17.5f, -35f)};
            exhausts = new Vec2[]{new Vec2(-14f, -44f), new Vec2(14f, -44f)};
            // animated treads (frames in assets/sprites/units/treads, generated from the hull sprite)
            treadAnims = new TreadAnim[]{
                new TreadAnim(-32.875f, 51.625f, 11),
                new TreadAnim(32.875f, 51.625f, 11),
                new TreadAnim(-33.125f, -53f, 11),
                new TreadAnim(33.125f, -53f, 11)
            };

            // 10 hydraulic outriggers: 4 corner struts + 6 side stabilisers
            addAnchorLegs(this, "-leg-diag", 53.8f, 21.8f, 18f,
                new float[][]{{51.8f, 36f}, {51.8f, -36.3f}},
                new float[]{53.8f, -54.2f});
            addAnchorLegs(this, "-leg-side", -12.2f, 20.8f, 18f,
                new float[][]{{51.8f, 14f}, {51.8f, 0f}, {51.8f, -14f}},
                new float[]{10f, -2f, -14f});

            // force field over the whole platform, only while anchored
            abilities.add(new AnchoredForceFieldAbility(100f, 3f, 20000f, 60f * 8f, 8, 22.5f));
            // rear hangar: repair drones that heal the dreadnought and nearby units
            abilities.add(new UnitSpawnAbility(UnitTypes.mega, 60f * 40f, 0f, -34.2f));

            // 1. Main orbital battery: quad turret, locked forward while driving; anchored, it fires 4 huge shells
            //    in quick succession; plasma blast on impact sets the area on fire. A heat shockwave follows each salvo.
            weapons.add(new SiegeWeapon("orbital-rail-fortress-aurelius-cannon"){{
                x = 0f;
                y = -3.2f;
                mirror = false;
                rotate = true;
                rotateSpeed = 0.6f;
                shootCone = 6f;
                reload = 60f * 5f;
                minWarmup = 0.97f;
                linearWarmup = true;
                shootWarmupSpeed = 1f / 215f;
                pulseHeatWhenAnchored = true;
                layerOffset = 0.01f;
                recoil = 3f;
                shake = 6f;
                heatColor = Color.valueOf("ff4a1f");
                cooldownTime = 60f * 3f;
                shootSound = Sounds.shootArtillerySapBig;

                shoot = new ShootBarrel(){{
                    barrels = new float[]{-11.6f, 66.4f, 0f, -4f, 66.4f, 0f, 4.4f, 66.4f, 0f, 12f, 66.4f, 0f};
                    shots = 4;
                    shotDelay = 8f;
                }};

                bullet = new ArtilleryBulletType(3.2f, 0f){{
                    lifetime = 165f;
                    width = 20f;
                    height = 22f;
                    splashDamage = 950f;
                    splashDamageRadius = 58f;
                    incendAmount = 6;
                    incendSpread = 22f;
                    incendChance = 0.9f;
                    status = StatusEffects.burning;
                    statusDuration = 60f * 6f;
                    collidesAir = false;
                    backColor = trailColor = hitColor = lightColor = Color.valueOf("ffb33f");
                    frontColor = Color.white;
                    trailLength = 14;
                    trailWidth = 3f;
                    trailEffect = Fx.artilleryTrail;
                    trailInterval = 3f;
                    hitShake = 8f;
                    hitEffect = Fx.massiveExplosion;
                    despawnEffect = Fx.massiveExplosion;
                    shootEffect = Fx.shootBig2;
                    smokeEffect = Fx.shootSmokeTitan;
                    hitSound = Sounds.explosionArtilleryShockBig;
                }};
            }});

            // 2. Heavy twin railguns on the front corners: piercing rails against T4-T5 units and thick walls.
            weapons.add(new Weapon("orbital-rail-fortress-aurelius-railgun"){{
                x = 34.1f;
                y = 38.8f;
                mirror = true;
                alternate = false;
                useAttackRange = false;
                rotate = true;
                rotateSpeed = 3f;
                reload = 45f; // doubled to 90f per side; independent targeting prevents wide-beam lockups
                shootY = 7.4f;
                recoil = 2f;
                shake = 2f;
                shootSound = Sounds.shootLancer;
                shoot = new ShootAlternate(2.4f){{
                    shots = 2;
                    shotDelay = 6f;
                }};

                bullet = new RailBulletType(){{
                    length = 300f;
                    damage = 700f;
                    pierceDamageFactor = 0.5f;
                    buildingDamageMultiplier = 1f;
                    shootEffect = Fx.instShoot;
                    hitEffect = Fx.instHit;
                    pierceEffect = Fx.railHit;
                    pointEffect = Fx.instTrail;
                    despawnEffect = Fx.instBomb;
                    pointEffectSpace = 18f;
                }};
            }});

            // 3. Missile blocks built into the side armour: 2x front (3x5 = 15 cells each) + 2x rear diamond
            //    (4x4 = 16 cells each) = 62 cells total, aligned to aurelius.png warheads. Fires while driving too.
            for(int podIdx = 0; podIdx < 2; podIdx++){
                boolean isRear = podIdx == 1;
                weapons.add(new MissilePodWeapon(){{
                    x = isRear ? 31.0f : 35.3f;
                    y = isRear ? -19.3f : 1.3f;
                    shootY = 0f;
                    mirror = true;
                    alternate = false;
                    useAttackRange = false;
                    rotate = false;
                    shootCone = 360f;
                    reload = 60f * 1.5f; // UnitType.init() doubles reload for mirrored weapons -> 3 s actual reload
                    inaccuracy = 25f;
                    velocityRnd = 0.2f;
                    shootSound = OFSounds.missile;
                    shoot.shotDelay = 3f;
                    cellRadius = 0.95f;

                    if(!isRear){
                        // 3 columns x 5 rows = 15 cells centered around (35.3, 1.3)
                        float[] c = new float[15 * 2];
                        int idx = 0;
                        for(int r = 0; r < 5; r++){
                            for(int col = 0; col < 3; col++){
                                c[idx++] = (col - 1) * 2.70f;
                                c[idx++] = (2 - r) * 2.57f;
                            }
                        }
                        cells = c;
                    }else{
                        // 4x4 diamond grid = 16 cells relative to (31.0, -19.3)
                        float[] c = new float[16 * 2];
                        int idx = 0;
                        for(int r = 0; r < 4; r++){
                            for(int col = 0; col < 4; col++){
                                c[idx++] = (30.42f + col * 2.07f - r * 1.70f) - 31.0f;
                                c[idx++] = (-13.62f - col * 1.85f - r * 1.94f) - (-19.3f);
                            }
                        }
                        cells = c;
                    }

                    bullet = new GuidedMissileBulletType(3.4f, 40f){{
                        lifetime = 153f; // ~520 units (65 tiles)
                        splashDamage = 35f;
                        splashDamageRadius = 20f;
                        homingPower = 0.08f;
                        homingRange = 260f;
                        weaveMag = 2f;
                        weaveScale = 5f;
                        width = 6f;
                        height = 10f;
                        trailLength = 7;
                        trailWidth = 1.4f;
                        trailEffect = Fx.missileTrail;
                        trailInterval = 3f;
                        backColor = trailColor = hitColor = Color.valueOf("ffb33f");
                        frontColor = Color.white;
                        hitEffect = Fx.blastExplosion;
                        despawnEffect = Fx.blastExplosion;
                    }};
                }});
            }

            // 4. Point defense: the two rear turrets shoot down incoming missiles and mortar shells (2 lasers each).
            for(int i = 0; i < 2; i++){
                float sx = i == 0 ? -1.5f : 1.5f;
                float pdReload = 4f + i * 0.75f;
                weapons.add(new PointDefenseWeapon("orbital-rail-fortress-aurelius-defense"){{
                    x = 33.7f;
                    y = -38.6f;
                    shootX = sx;
                    mirror = true;
                    alternate = false;
                    useAttackRange = false;
                    shootY = 6.4f;
                    reload = pdReload; // UnitType.init() doubles reload for mirrored weapons
                    targetInterval = 6f;
                    targetSwitchInterval = 10f;
                    shootSound = Sounds.shootSegment;
                    color = Color.valueOf("8fd8ff");
                    bullet = new BulletType(){{
                        shootEffect = Fx.sparkShoot;
                        hitEffect = Fx.pointHit;
                        maxRange = 160f;
                        damage = 40f;
                    }};
                }});
            }
        }};

        OFShipTypes.load();
    }
}
