package orbitalfortress.content;

import arc.graphics.*;
import arc.math.geom.*;
import mindustry.content.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.type.unit.*;
import mindustry.world.blocks.units.*;
import mindustry.world.blocks.units.UnitAssembler.*;

public class OFUnitTypes{
    public static UnitType solaris;

    public static void load(){
        // T9 siege tank. Sprite: assets/sprites/units/solaris.png (300x159 px, front facing up).
        // For comparison, the vanilla T5 tank "conquer" has 22000 health and 26 armor.
        solaris = new TankUnitType("solaris"){{
            constructor = TankUnit::create;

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

            // Variant 1: one baked sprite. No team-color cell layer and no animated treads yet.
            drawCell = false;
            treadRects = new Rect[0];

            // Main rail cannon fired from the central slot of the hull.
            // It aims on its own (the AI turns the hull toward where it drives, not at the target).
            weapons.add(new Weapon(){{
                x = 0f;
                y = 0f;
                shootY = 20f;
                mirror = false;
                rotate = true;
                rotateSpeed = 1.5f;
                shootCone = 4f;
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

            // Twin flak guns on the side hardpoints, mirrored left and right.
            weapons.add(new Weapon(){{
                x = 22f;
                y = -10f;
                mirror = true;
                alternate = true;
                rotate = true;
                rotateSpeed = 4f;
                reload = 18f;
                shootY = 6f;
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

        // Built in the vanilla Tank Assembler (Erekir), from 2 Conquers plus walls.
        ((UnitAssembler)Blocks.tankAssembler).plans.add(
            new AssemblerUnitPlan(solaris, 60f * 60f * 5f, PayloadStack.list(UnitTypes.conquer, 2, Blocks.carbideWallLarge, 30))
        );
    }
}
