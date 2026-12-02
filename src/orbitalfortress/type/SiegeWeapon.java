package orbitalfortress.type;

import arc.*;
import arc.math.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import mindustry.entities.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.type.*;
import orbitalfortress.entities.*;

import static mindustry.Vars.*;

/**
 * Main weapon of a {@link SiegeTankUnitType}.
 * <ul>
 *     <li>If the tank has {@code lockMainForward}, the turret is held pointing straight ahead until the tank anchors.</li>
 *     <li>While charging, the heat sprite ({@code <name>-heat}) lights up with the charge (glowing rings / coils).</li>
 *     <li>Salvos and single projectiles are reported to the tank (shockwave after a salvo, steam per barrel).</li>
 * </ul>
 */
public class SiegeWeapon extends Weapon{
    /** While anchored, keep the heat sprite softly pulsing (e.g. gold coils glowing while the guns are unlocked). */
    public boolean pulseHeatWhenAnchored = false;

    public SiegeWeapon(String name){
        super(name);
    }

    public SiegeWeapon(){
        super();
    }

    /** True if this mount is the tank's main weapon (index 0); only the main weapon anchors, locks and reports. */
    protected static boolean isMain(Unit unit, WeaponMount mount){
        return unit.mounts.length > 0 && unit.mounts[0] == mount;
    }

    @Override
    public void addStats(UnitType u, Table t){
        super.addStats(u, t);
        if(shoot.firstShotDelay > 0f){
            t.row();
            t.add("[lightgray]" + Core.bundle.format("orbital-rail-fortress.stat.rail-charge",
                Strings.autoFixed(shoot.firstShotDelay / 60f, 1)));
        }
        if(bullet instanceof OrbitalStrikeBulletType strike){
            t.row();
            t.add("[lightgray]" + Core.bundle.format("orbital-rail-fortress.stat.orbital-strike",
                (int)strike.strikeDamage, Strings.autoFixed(strike.strikeRadius / tilesize, 1), Strings.autoFixed(strike.strikeDelay / 60f, 1)));
        }
    }

    @Override
    public void update(Unit unit, WeaponMount mount){
        if(isMain(unit, mount) && unit.type instanceof SiegeTankUnitType type && type.lockMainForward && !type.isAnchored(unit)){
            // turret locked for travel: aim at a point straight ahead of the hull
            mount.aimX = unit.x + Angles.trnsx(unit.rotation, 200f);
            mount.aimY = unit.y + Angles.trnsy(unit.rotation, 200f);
        }
        super.update(unit, mount);
        if(mount.charging){
            mount.heat = Math.max(mount.heat, mount.charge);
        }
        if(pulseHeatWhenAnchored && unit.type instanceof SiegeTankUnitType type && type.isAnchored(unit)){
            mount.heat = Math.max(mount.heat, mount.warmup * (0.35f + Mathf.absin(arc.util.Time.time, 12f, 0.25f)));
        }
    }

    @Override
    protected void shoot(Unit unit, WeaponMount mount, float shootX, float shootY, float rotation){
        super.shoot(unit, mount, shootX, shootY, rotation);
        if(isMain(unit, mount) && unit.type instanceof SiegeTankUnitType type){
            type.onMainSalvo(unit, mount);
        }
    }

    @Override
    protected void bullet(Unit unit, WeaponMount mount, float xOffset, float yOffset, float angleOffset, Mover mover){
        super.bullet(unit, mount, xOffset, yOffset, angleOffset, mover);
        if(unit.isAdded() && isMain(unit, mount) && unit.type instanceof SiegeTankUnitType type){
            type.onMainBullet(unit, mount);
        }
    }
}
