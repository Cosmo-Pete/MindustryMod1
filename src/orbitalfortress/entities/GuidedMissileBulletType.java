package orbitalfortress.entities;

import arc.math.*;
import arc.util.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.gen.*;

/**
 * Missile that a player steers with the aim point.
 * <ul>
 *     <li>Player-controlled shooter: the missile turns toward the shooter's current aim point (mouse cursor on PC,
 *     the tapped target on phones) for its whole flight. An enemy close to the aim point is locked on and chased;
 *     with no enemy there, the missile detonates when it reaches the aim point instead of circling it.</li>
 *     <li>AI shooter: normal homing on the nearest enemy around the AI's target.</li>
 * </ul>
 */
public class GuidedMissileBulletType extends MissileBulletType{
    /** Turn rate (degrees/tick) while steering toward the aim point. */
    public float guideSpeed = 4.5f;
    /** Enemies within this distance of the aim point are locked on (world units). */
    public float lockRadius = 6f * 8f;
    /** The missile detonates once this close to an empty aim point (world units). */
    public float arriveRadius = 10f;

    public GuidedMissileBulletType(float speed, float damage){
        super(speed, damage);
    }

    /** The unit a player is steering this missile with, or null when the shooter is AI-controlled. */
    protected static @Nullable Unit pilot(Bullet b){
        return b.shooter instanceof Unit u && u.isValid() && u.isPlayer() ? u : null;
    }

    @Override
    public void updateHoming(Bullet b){
        Unit pilot = pilot(b);
        if(pilot == null){
            super.updateHoming(b);
            return;
        }
        if(b.time < homingDelay) return;

        float ax = pilot.aimX, ay = pilot.aimY;
        Teamc target = Units.closestTarget(b.team, ax, ay, lockRadius,
            e -> e != null && e.checkTarget(collidesAir, collidesGround) && !b.hasCollided(e.id),
            t -> t != null && collidesGround && !b.hasCollided(t.id));

        if(target != null){
            b.vel.setAngle(Angles.moveToward(b.rotation(), b.angleTo(target), guideSpeed * Time.delta));
        }else if(b.within(ax, ay, arriveRadius)){
            // reached an empty aim point: blow up there (splash damage + hit effect) instead of orbiting it
            b.remove();
        }else{
            b.vel.setAngle(Angles.moveToward(b.rotation(), b.angleTo(ax, ay), guideSpeed * Time.delta));
        }
    }
}
