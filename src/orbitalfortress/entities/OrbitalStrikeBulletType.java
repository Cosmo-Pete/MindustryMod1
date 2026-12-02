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

import static mindustry.Vars.*;

/**
 * Glowing marker shell: it arcs to the target like artillery and, where it lands, paints a targeting reticle.
 * After {@link #strikeDelay} an orbital beam comes down there: area damage, burning ground, screen shake.
 */
public class OrbitalStrikeBulletType extends ArtilleryBulletType{
    public float strikeDelay = 120f, strikeRadius = 38f, strikeDamage = 1600f;
    public float strikeFireChance = 0.6f;
    public Color strikeColor = Color.valueOf("ffd37f");
    public Sound strikeSound = Sounds.none;

    public Effect markerEffect = new Effect(120f, 200f, e -> {
        float r = e.rotation;
        float pulse = Mathf.absin(e.time, 4f, 1f);
        Draw.color(Color.valueOf("ff5a3a"), Color.valueOf("ffd37f"), e.fin());
        Lines.stroke(1.5f + pulse);
        Lines.circle(e.x, e.y, r * (1.2f - e.fin() * 0.4f));
        Lines.stroke(1f);
        for(int i = 0; i < 4; i++){
            float a = i * 90f + e.time * 1.5f;
            Lines.lineAngle(e.x + Angles.trnsx(a, r * 0.35f), e.y + Angles.trnsy(a, r * 0.35f), a, r * 0.5f);
        }
        Draw.alpha(0.15f + 0.15f * pulse);
        Fill.circle(e.x, e.y, r * e.fin());
        Draw.reset();
        Drawf.light(e.x, e.y, r * 1.5f, Color.valueOf("ff7a3a"), 0.5f + 0.4f * pulse);
    });

    public Effect strikeEffect = new Effect(50f, 400f, e -> {
        float r = e.rotation;
        Draw.blend(Blending.additive);
        // the beam itself: bright core collapsing as it fades
        Draw.color(Color.valueOf("ffd37f"), e.fout());
        Fill.circle(e.x, e.y, r * (0.9f + e.fin() * 0.3f));
        Draw.color(Color.white, e.fout());
        Fill.circle(e.x, e.y, r * 0.55f * e.fout());
        Draw.blend();
        // shock ring and debris rays
        Draw.color(Color.valueOf("ffd37f"), Color.valueOf("ff6a2a"), e.fin());
        Lines.stroke(6f * e.fout());
        Lines.circle(e.x, e.y, r * (1f + e.finpow() * 1.4f));
        Angles.randLenVectors(e.id, 14, r * (0.4f + e.finpow() * 1.6f), (x, y) ->
            Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 6f * e.fout()));
        Draw.reset();
        Drawf.light(e.x, e.y, r * 3f, Color.valueOf("ffd37f"), e.fout());
    });

    public OrbitalStrikeBulletType(float speed, float damage){
        super(speed, damage);
        collidesAir = false;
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
    public void despawned(Bullet b){
        super.despawned(b);
        callStrike(b.team, b.x, b.y);
    }

    public void callStrike(Team team, float x, float y){
        markerEffect.at(x, y, strikeRadius);
        Time.run(strikeDelay, () -> {
            strikeEffect.at(x, y, strikeRadius);
            Effect.shake(9f, 40f, x, y);
            strikeSound.at(x, y, Mathf.random(0.9f, 1.1f), 1.2f);
            Damage.damage(team, x, y, strikeRadius, strikeDamage);
            Fx.massiveExplosion.at(x, y);
            if(!net.client()){
                for(int i = 0; i < 6; i++){
                    if(!Mathf.chance(strikeFireChance)) continue;
                    var tile = world.tileWorld(x + Mathf.range(strikeRadius * 0.8f), y + Mathf.range(strikeRadius * 0.8f));
                    if(tile != null) Fires.create(tile);
                }
            }
        });
    }
}
