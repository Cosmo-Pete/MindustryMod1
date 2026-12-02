package orbitalfortress.type;

import arc.*;
import arc.audio.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import mindustry.entities.*;
import mindustry.entities.pattern.*;
import mindustry.entities.units.*;
import mindustry.gen.*;
import mindustry.type.*;

/**
 * Missile launcher built into a hull: every missile leaves from its own cell.
 * <ul>
 *     <li>Loaded cells glow; a cell goes dark the moment its missile launches (flash + smoke puff).</li>
 *     <li>During the reload the cells light up again one by one.</li>
 * </ul>
 * {@link #cells} are cell positions (world units) relative to the weapon mount, x right / y forward, for the
 * unflipped side; mirrored weapons flip them via {@link #flip()}. Every cell holds one missile: a salvo fires
 * one missile per cell ({@code shoot.shots} is set to the cell count), so the lit cells always show how many
 * missiles are left.
 */
public class MissilePodWeapon extends SiegeWeapon{
    private static final Color launchFlameColor = Color.valueOf("ffb33f");

    /** Cell positions as x, y pairs. */
    public float[] cells = {};
    public float cellRadius = 1.1f;
    /**
     * Launch every missile from its cell straight toward the aim point (the spread comes from {@code inaccuracy}),
     * instead of along the hull; the guided missiles then follow the aim point in flight.
     */
    public boolean launchTowardAim = true;
    /** Play launch sound every Nth missile so large swarms do not saturate audio channels. */
    public int soundStep = 3;
    private Sound podSound = Sounds.none;
    public Color cellColor = Color.valueOf("ffc44d"), emptyColor = Color.valueOf("1e1e26");
    public Effect launchEffect = new Effect(24f, e -> {
        Draw.blend(Blending.additive);
        Draw.color(Color.white, launchFlameColor, e.fin());
        Fill.circle(e.x, e.y, 2.6f * e.fout());
        Angles.randLenVectors(e.id + 13, 3, 2f + e.finpow() * 6f, (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 2.5f * e.fout()));
        Draw.blend();
        Draw.color(Color.lightGray, Color.gray, e.fin());
        Draw.alpha(0.6f * e.fout());
        Angles.randLenVectors(e.id, 4, 2f + e.finpow() * 9f, (x, y) -> Fill.circle(e.x + x, e.y + y, 0.7f + e.fin() * 2.4f));
        Draw.reset();
    });

    public MissilePodWeapon(String name){
        super(name);
    }

    public MissilePodWeapon(){
        super();
    }

    @Override
    public void flip(){
        super.flip();
        if(cells.length > 0){
            float[] flipped = new float[cells.length];
            for(int i = 0; i < cells.length / 2; i++){
                flipped[i * 2] = -cells[i * 2];
                flipped[i * 2 + 1] = cells[i * 2 + 1];
            }
            cells = flipped;
        }
    }

    @Override
    public void init(){
        // missiles leave from the cells, in order: one missile per cell per salvo.
        float[] cellBarrels = new float[cells.length / 2 * 3];
        for(int i = 0; i < cells.length / 2; i++){
            cellBarrels[i * 3] = cells[i * 2];
            cellBarrels[i * 3 + 1] = cells[i * 2 + 1];
            cellBarrels[i * 3 + 2] = 0f;
        }
        int cellCount = cells.length / 2;
        float cellDelay = shoot.shotDelay;
        ShootBarrel pattern = new ShootBarrel();
        pattern.barrels = cellBarrels;
        pattern.shots = cellCount;
        pattern.shotDelay = cellDelay;
        shoot = pattern;
        if(shootSound != Sounds.none){
            podSound = shootSound;
            shootSound = Sounds.none;
        }
        super.init();
    }

    @Override
    public void addStats(UnitType u, Table t){
        super.addStats(u, t);
        if(cells.length > 0){
            t.row();
            t.add("[lightgray]" + Core.bundle.format("orbital-rail-fortress.stat.missile-cells", cells.length / 2));
        }
    }

    /**
     * Whether cell {@code i} holds a missile right now. Cells fire in index order (one missile per cell, a salvo
     * empties every cell), then reload in the same order over the rest of the reload time.
     */
    protected float cellFill(WeaponMount mount, int i){
        int n = cells.length / 2;
        if(mount.totalShots == 0 || reload <= 0f || mount.reload <= 0f) return 1f;
        float salvo = shoot.shots * shoot.shotDelay;
        float since = reload - mount.reload; // ticks since the salvo started
        if(since < salvo){
            int fired = Math.min(n, (int)(since / Math.max(shoot.shotDelay, 0.001f)) + 1);
            return i < fired ? 0f : 1f;
        }
        float refilled = n * Mathf.clamp((since - salvo) / Math.max(reload - salvo, 1f));
        return Mathf.clamp(refilled - i);
    }

    @Override
    public void draw(Unit unit, WeaponMount mount){
        super.draw(unit, mount);
        int n = cells.length / 2;
        if(n == 0) return;
        float wx = unit.x + Angles.trnsx(unit.rotation - 90f, x, y), wy = unit.y + Angles.trnsy(unit.rotation - 90f, x, y);
        float z = Draw.z();
        Draw.z(z + 0.01f);
        for(int i = 0; i < n; i++){
            Tmp.v1.set(cells[i * 2], cells[i * 2 + 1]).rotate(unit.rotation - 90f).add(wx, wy);
            // the partly refilled cell fades in
            float fill = cellFill(mount, i);
            Draw.color(emptyColor);
            Fill.circle(Tmp.v1.x, Tmp.v1.y, cellRadius);
            if(fill > 0.01f){
                Draw.blend(Blending.additive);
                boolean justArmed = fill >= 0.92f && fill < 0.999f;
                Draw.color(justArmed ? Color.white : cellColor, fill * (0.75f + Mathf.absin(Time.time + i * 9f, 6f, 0.25f)));
                Fill.circle(Tmp.v1.x, Tmp.v1.y, cellRadius * (justArmed ? 1.15f : 0.85f));
                Draw.blend();
            }
        }
        Draw.color();
        Draw.z(z);
    }

    @Override
    protected float bulletRotation(Unit unit, WeaponMount mount, float bulletX, float bulletY){
        if(!launchTowardAim || rotate) return super.bulletRotation(unit, mount, bulletX, bulletY);
        return Angles.angle(bulletX, bulletY, mount.aimX, mount.aimY);
    }

    @Override
    protected void bullet(Unit unit, WeaponMount mount, float xOffset, float yOffset, float angleOffset, Mover mover){
        super.bullet(unit, mount, xOffset, yOffset, angleOffset, mover);
        if(!unit.isAdded()) return;
        // launch flash and smoke at the cell the missile left from
        float wx = unit.x + Angles.trnsx(unit.rotation - 90f, x, y), wy = unit.y + Angles.trnsy(unit.rotation - 90f, x, y);
        Tmp.v1.set(xOffset, yOffset).rotate(unit.rotation - 90f).add(wx, wy);
        launchEffect.at(Tmp.v1.x, Tmp.v1.y);
        if(podSound != Sounds.none && !mindustry.Vars.headless && mount.totalShots % Math.max(1, soundStep) == 0){
            podSound.at(Tmp.v1.x, Tmp.v1.y, Mathf.random(soundPitchMin, soundPitchMax), shootSoundVolume);
        }
    }
}
