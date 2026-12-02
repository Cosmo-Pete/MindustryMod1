package orbitalfortress.entities;

import arc.audio.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import orbitalfortress.world.*;

import static mindustry.Vars.*;

/**
 * Glowing marker shell: it arcs to the target like artillery and, where it lands, paints a targeting reticle.
 * After {@link #strikeDelay} an orbital beam comes down there: area damage, burning ground, screen shake.
 */
public class OrbitalStrikeBulletType extends ArtilleryBulletType{
    private static final Color
        laserShaftColor = Color.valueOf("ff8a3a"),
        reticleRed = Color.valueOf("ff5a3a"),
        reticleGold = Color.valueOf("ffd37f"),
        reticleLight = Color.valueOf("ff7a3a"),
        beamOuter = Color.valueOf("ff8a2e"),
        beamHot = Color.valueOf("ff6a2a");

    public float strikeDelay = 120f, strikeRadius = 38f, strikeDamage = 1600f;
    public float strikeFireChance = 0.6f;
    public Color strikeColor = Color.valueOf("ffd37f");
    public Sound strikeSound = Sounds.none;

    public Effect markerEffect = new Effect(120f, 700f, e -> {
        float r = e.rotation;
        float pulse = Mathf.absin(e.time, 4f, 1f);
        // faint orbital lock-on laser shaft tightening from wide to pinpoint over the 2 s delay
        Draw.z(Layer.effect);
        Draw.blend(Blending.additive);
        Draw.color(laserShaftColor, 0.14f + 0.35f * e.finpow());
        Lines.stroke(Mathf.lerp(r * 0.32f, 1.4f, e.fin()));
        Lines.line(e.x, e.y, e.x, e.y + 620f);
        Draw.blend();

        Draw.color(reticleRed, reticleGold, e.fin());
        Lines.stroke(1.5f + pulse);
        Lines.circle(e.x, e.y, r * (1.25f - e.fin() * 0.45f));
        Lines.stroke(1.1f);
        Lines.circle(e.x, e.y, Math.max(2f, r * (1f - e.fin())));
        for(int i = 0; i < 4; i++){
            float a = i * 90f + e.time * (1.5f + 2f * e.fin());
            Lines.lineAngle(e.x + Angles.trnsx(a, r * 0.35f), e.y + Angles.trnsy(a, r * 0.35f), a, r * 0.5f);
        }
        Draw.alpha(0.15f + 0.18f * pulse);
        Fill.circle(e.x, e.y, r * e.fin());
        Draw.reset();
        Drawf.light(e.x, e.y, r * 1.6f, reticleLight, 0.5f + 0.4f * pulse);
    });

    public Effect strikeEffect = new Effect(55f, 700f, e -> {
        float r = e.rotation;
        float beamW = r * (0.65f * e.fout());
        // scorched impact crater fade
        Draw.z(Layer.debris - 0.2f);
        Draw.color(Color.black, 0.35f * e.fout());
        Fill.circle(e.x, e.y, r * 0.95f);

        // descending vertical orbital beam from sky
        Draw.z(Layer.effect + 1f);
        Draw.blend(Blending.additive);
        float skyY = e.y + 620f;
        Draw.color(beamOuter, 0.55f * e.fout());
        Lines.stroke(beamW * 1.45f);
        Lines.line(e.x, e.y, e.x, skyY);
        Draw.color(strikeColor, 0.85f * e.fout());
        Lines.stroke(beamW * 0.85f);
        Lines.line(e.x, e.y, e.x, skyY);
        Draw.color(Color.white, e.fout());
        Lines.stroke(beamW * 0.36f);
        Lines.line(e.x, e.y, e.x, skyY);

        // impact core flare
        Draw.color(strikeColor, e.fout());
        Fill.circle(e.x, e.y, r * (0.9f + e.fin() * 0.3f));
        Draw.color(Color.white, e.fout());
        Fill.circle(e.x, e.y, r * 0.55f * e.fout());
        Draw.blend();

        // shock ring and debris rays
        Draw.color(strikeColor, beamHot, e.fin());
        Lines.stroke(6f * e.fout());
        Lines.circle(e.x, e.y, r * (1f + e.finpow() * 1.4f));
        Angles.randLenVectors(e.id, 16, r * (0.4f + e.finpow() * 1.7f), (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 7f * e.fout()));
        Draw.reset();
        Drawf.light(e.x, e.y, r * 3.2f, strikeColor, e.fout());
    });

    public OrbitalStrikeBulletType(float speed, float damage){
        super(speed, damage);
        collidesAir = false;
        hittable = false;
        frontColor = Color.white;
        backColor = Color.valueOf("ffb33f");
        trailColor = Color.valueOf("ffd37f");
        trailLength = 12;
        trailWidth = 2.5f;
        hitEffect = Fx.none;
        despawnEffect = Fx.none;
        width = 14f;
        height = 18f;
        lightColor = Color.valueOf("ffd37f");
    }

    @Override
    public float estimateDPS(){
        return super.estimateDPS() + strikeDamage * 0.75f;
    }

    @Override
    public void despawned(Bullet b){
        super.despawned(b);
        callStrike(b.team, b.x, b.y);
    }

    public void callStrike(Team team, float x, float y){
        markerEffect.at(x, y, strikeRadius);
        if(!headless) Sounds.shootEnergyField.at(x, y, 1.4f, 0.3f);
        // timed by OFPersistence (game time, saved with the map, dropped when the world resets)
        OFPersistence.scheduleStrike(this, team, x, y, strikeDelay);
    }

    /** The beam comes down: area damage, burning ground, screen shake. */
    public void strike(Team team, float x, float y){
        if(!state.isGame()) return;
        strikeEffect.at(x, y, strikeRadius);
        Effect.shake(9f, 40f, x, y);
        strikeSound.at(x, y, Mathf.random(0.9f, 1.1f), 1.2f);
        Fx.massiveExplosion.at(x, y);
        if(!net.client()){
            Damage.damage(team, x, y, strikeRadius, strikeDamage);
            for(int i = 0; i < 6; i++){
                if(!Mathf.chance(strikeFireChance)) continue;
                var tile = world.tileWorld(x + Mathf.range(strikeRadius * 0.8f), y + Mathf.range(strikeRadius * 0.8f));
                if(tile != null) Fires.create(tile);
            }
        }
    }
}
