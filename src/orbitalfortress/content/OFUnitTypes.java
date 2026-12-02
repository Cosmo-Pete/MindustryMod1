package orbitalfortress.content;

import arc.graphics.*;
import arc.math.*;
import arc.math.geom.*;
import mindustry.content.*;
import mindustry.entities.bullet.*;
import mindustry.entities.part.*;
import mindustry.entities.part.DrawPart.*;
import mindustry.entities.pattern.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.type.unit.*;
import mindustry.world.blocks.units.*;
import mindustry.world.blocks.units.UnitAssembler.*;
import orbitalfortress.type.*;
import orbitalfortress.type.OFTankUnitType.*;

public class OFUnitTypes{
    public static UnitType solaris;
    public static SiegeTankUnitType hyperion;

    public static void load(){
        // T9 siege tank. Sprite: assets/sprites/units/solaris.png (300x159 px, front facing up).
        // For comparison, the vanilla T5 tank "conquer" has 22000 health and 26 armor.
        solaris = new RailTankUnitType("solaris"){{
            constructor = TankUnit::create;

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
            immunities.addAll(StatusEffects.burning, StatusEffects.melting);

            tankMoveSound = Sounds.tankMoveHeavy;

            drawCell = false;
            treadRects = new Rect[0];

            // Main rail cannon: fixed in the central slot of the hull, fires from the front end of the slot.
            // RailTankUnitType turns the hull to aim it.
            weapons.add(new Weapon(){{
                x = 0f;
                y = 0f;
                shootY = 18.6f;
                mirror = false;
                rotate = false;
                shootCone = 3f;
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

            // Flak turret on the left hardpoint (solaris-turret.png, pivot at its centre); shells leave its muzzle.
            weapons.add(new Weapon("orbital-rail-fortress-solaris-turret"){{
                x = -17f;
                y = -6.875f;
                mirror = false;
                rotate = true;
                rotateSpeed = 4f;
                reload = 11f;
                shootY = 9.5f;
                recoil = 1.2f;
                inaccuracy = 3f;
                shootSound = Sounds.shoot;

                bullet = new BasicBulletType(7f, 90f){{
                    width = 10f;
                    height = 16f;
                    lifetime = 40f;
                    splashDamage = 40f;
                    splashDamageRadius = 24f;
                    backColor = Color.valueOf("e0a83a");
                    frontColor = Color.valueOf("fff2c4");
                    hitEffect = Fx.flakExplosion;
                }};
            }});
        }};

        // T10 beam fortress. Sprites: hyperion.png (hull, 352x230 px), hyperion-leg.png (one anchor leg,
        // drawn 8 times), hyperion-battery.png (side turret). Anchoring logic lives in SiegeTankUnitType.
        hyperion = new SiegeTankUnitType("hyperion"){{
            constructor = TankUnit::create;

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
            immunities.addAll(StatusEffects.burning, StatusEffects.melting);

            tankMoveSound = Sounds.tankMoveHeavy;
            drawCell = false;
            treadRects = new Rect[0];

            // charge glow sits on the reactor dome: 17.5 units along the barrel from the turret pivot
            reactorY = 17.5f;

            // smoke from the rear exhaust stacks while driving
            exhausts = new Vec2[]{new Vec2(-12f, -27.5f), new Vec2(12f, -27.5f), new Vec2(0f, -28.5f)};

            treadAnims = new TreadAnim[]{
                new TreadAnim(-24.375f, 25.5f, 9),
                new TreadAnim(24.625f, 25.5f, 9),
                new TreadAnim(-23.25f, -25.5f, 5),
                new TreadAnim(23.5f, -25.5f, 5)
            };

            // 8 anchors (4 per side, mirrored). Leg sprite points 33.8 degrees from +x when unrotated,
            // its center is the hip joint. Stowed: retracted to zero size deep under the hull, so nothing shows
            // while driving. Deploying: they slide out of the hull, grow to full size and unfold.
            float legBaseAngle = 33.8f, stowedDir = -100f;
            float[][] hips = {{37.4f, -18f}, {42f, -7.8f}, {42.5f, 2.4f}, {39.9f, 12.6f}};
            float[] deployedDir = {8f, 24f, 38f, 52f};
            float legLength = 20f;
            anchorFeet = new Vec2[hips.length];

            for(int i = 0; i < hips.length; i++){
                float hx = hips[i][0], hy = hips[i][1], dir = deployedDir[i];
                anchorFeet[i] = new Vec2().trns(dir, legLength).add(hx, hy);

                parts.add(new RegionPart("-leg"){{
                    mirror = true;
                    under = true;
                    progress = PartProgress.warmup.curve(Interp.pow2Out);
                    growProgress = PartProgress.warmup.curve(Interp.pow3Out);
                    x = hx - 16f;
                    y = hy;
                    xScl = yScl = 0f;
                    growX = growY = 1f;
                    rotation = stowedDir - legBaseAngle;
                    moveX = 16f;
                    moveRot = dir - stowedDir;
                }});
            }

            // Main weapon: the Hyperion plasma projector, the golden reactor turret in the middle of the hull
            // (sprite hyperion-reactor.png, pivot at its centre). Only the turret traverses; the anchored hull stays put.
            // Anchor (warmup) -> 4 s charge -> 5 s continuous beam -> 8 s cooldown.
            weapons.add(new Weapon("orbital-rail-fortress-hyperion-reactor"){{
                x = 0f;
                y = -7.5f;
                shootY = 23.5f;
                mirror = false;
                rotate = true;
                rotateSpeed = 0.5f;
                shootCone = 6f;
                layerOffset = 0.01f;

                continuous = true;
                reload = 60f * 8f;
                shoot.firstShotDelay = 60f * 4f;
                minWarmup = 0.94f;
                shootWarmupSpeed = 0.025f;
                recoil = 0f;
                shake = 2f;
                // the gold ribs glow red hot while firing and cool down over the 8 s reload (hyperion-reactor-heat.png)
                heatColor = Color.valueOf("ff4a1f");
                cooldownTime = 60f * 8f;
                chargeSound = Sounds.chargeVela;
                shootSound = Sounds.beamMeltdown;

                bullet = new ContinuousLaserBulletType(125f){{
                    length = 320f;
                    width = 16f;
                    lifetime = 60f * 5f;
                    shake = 2f;
                    largeHit = true;
                    colors = new Color[]{
                        Color.valueOf("ffa82e").a(0.45f), Color.valueOf("ffc94d").a(0.7f),
                        Color.valueOf("ffe18f"), Color.white
                    };
                    lightColor = hitColor = Color.valueOf("ffd37f");
                    hitEffect = Fx.hitMeltdown;
                    chargeEffect = Fx.lancerLaserCharge;
                    status = StatusEffects.melting;
                    statusDuration = 60f * 2f;
                    incendChance = 0.4f;
                    incendAmount = 1;
                    incendSpread = 8f;
                }};
            }});

            // 2x triple-barrel plasma batteries on the side mounts.
            weapons.add(new Weapon("orbital-rail-fortress-hyperion-battery"){{
                x = 27.2f;
                y = -5.2f;
                mirror = true;
                alternate = true;
                rotate = true;
                rotateSpeed = 2.5f;
                reload = 40f;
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
                }};
            }});
        }};

        // Built in the vanilla Tank Assembler (Erekir), from 2 Conquers plus walls.
        ((UnitAssembler)Blocks.tankAssembler).plans.add(
            new AssemblerUnitPlan(solaris, 60f * 60f * 5f, PayloadStack.list(UnitTypes.conquer, 2, Blocks.carbideWallLarge, 30))
        );
    }
}
