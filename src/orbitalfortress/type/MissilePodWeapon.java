package orbitalfortress.type;

import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.entities.*;
import mindustry.entities.pattern.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.graphics.*;

/**
 * Missile launcher built into a hull: every missile leaves from its own cell.
 * <ul>
 *     <li>Loaded cells glow; a cell goes dark the moment its missile launches (flash + smoke puff).</li>
 *     <li>During the reload the cells light up again one by one.</li>
 * </ul>
 * {@link #cells} are cell positions (world units) relative to the weapon mount, x right / y forward, for the
 * unflipped side; mirrored weapons flip them. One salvo fires {@code shoot.shots} missiles cycling through the cells.
 */
public class MissilePodWeapon extends SiegeWeapon{
    /** Cell positions as x, y pairs. */
    public float[] cells = {};
    public float cellRadius = 1.1f;
    public Color cellColor = Color.valueOf("ffc44d"), emptyColor = Color.valueOf("1e1e26");
    public Effect launchEffect = new Effect(22f, e -> {
        Draw.color(Color.white, Color.valueOf("ffb33f"), e.fin());
        Fill.circle(e.x, e.y, 2.4f * e.fout());
        Draw.color(Color.lightGray, Color.gray, e.fin());
        Draw.alpha(0.6f * e.fout());
        Angles.randLenVectors(e.id, 4, 2f + e.finpow() * 8f, (x, y) -> Fill.circle(e.x + x, e.y + y, 0.6f + e.fin() * 2.2f));
        Draw.reset();
    });

    public MissilePodWeapon(String name){
        super(name);
    }

    public MissilePodWeapon(){
        super();
    }

    @Override
    public void init(){
        // missiles leave from the cells, in order
        float[] barrels = new float[cells.length / 2 * 3];
        for(int i = 0; i < cells.length / 2; i++){
            barrels[i * 3] = cells[i * 2];
            barrels[i * 3 + 1] = cells[i * 2 + 1];
            barrels[i * 3 + 2] = 0f;
        }
        int shots = shoot.shots;
        float delay = shoot.shotDelay;
        shoot = new ShootBarrel(){{
            this.barrels = barrels;
            this.shots = shots;
            this.shotDelay = delay;
        }};
        super.init();
    }

    /** Number of cells currently loaded, from the reload state. */
    protected float loaded(WeaponMount mount){
        int n = cells.length / 2;
        if(mount.totalShots == 0 || reload <= 0f) return n;
        float salvo = shoot.shots * shoot.shotDelay;
        float since = reload - mount.reload; // ticks since the salvo started
        if(mount.reload <= 0f) return n;
        if(since < salvo){
            int fired = Math.min(shoot.shots, (int)(since / Math.max(shoot.shotDelay, 0.001f)) + 1);
            return Math.max(0, n - fired * n / Math.max(shoot.shots, 1));
        }
        return n * Mathf.clamp((since - salvo) / Math.max(reload - salvo, 1f));
    }

    @Override
    public void draw(Unit unit, WeaponMount mount){
        super.draw(unit, mount);
        int n = cells.length / 2;
        if(n == 0) return;
        float sign = mount.weapon.flipSprite ? -1f : 1f;
        float load = loaded(mount);
        float wx = unit.x + Angles.trnsx(unit.rotation - 90f, x, y), wy = unit.y + Angles.trnsy(unit.rotation - 90f, x, y);
        float z = Draw.z();
        Draw.z(z + 0.01f);
        for(int i = 0; i < n; i++){
            Tmp.v1.set(cells[i * 2] * sign, cells[i * 2 + 1]).rotate(unit.rotation - 90f).add(wx, wy);
            // cells refill in order; the partly refilled one fades in
            float fill = Mathf.clamp(load - i);
            Draw.color(emptyColor);
            Fill.circle(Tmp.v1.x, Tmp.v1.y, cellRadius);
            if(fill > 0.01f){
                Draw.blend(Blending.additive);
                Draw.color(cellColor, fill * (0.75f + Mathf.absin(Time.time + i * 9f, 6f, 0.25f)));
                Fill.circle(Tmp.v1.x, Tmp.v1.y, cellRadius * 0.85f);
                Draw.blend();
            }
        }
        Draw.color();
        Draw.z(z);
    }

    @Override
    protected void bullet(Unit unit, WeaponMount mount, float xOffset, float yOffset, float angleOffset, Mover mover){
        super.bullet(unit, mount, xOffset, yOffset, angleOffset, mover);
        if(!unit.isAdded()) return;
        // launch flash and smoke at the cell the missile left from
        float wx = unit.x + Angles.trnsx(unit.rotation - 90f, x, y), wy = unit.y + Angles.trnsy(unit.rotation - 90f, x, y);
        Tmp.v1.set(xOffset, yOffset).rotate(unit.rotation - 90f).add(wx, wy);
        launchEffect.at(Tmp.v1.x, Tmp.v1.y);
    }
}
