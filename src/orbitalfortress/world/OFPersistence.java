package orbitalfortress.world;

import arc.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import mindustry.ctype.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.io.*;
import mindustry.type.*;
import orbitalfortress.entities.*;
import orbitalfortress.type.*;

import java.io.*;

import static mindustry.Vars.*;

/**
 * Keeps the mod's in-flight state across save/load:
 * <ul>
 *     <li>which player-driven siege tanks were anchored (they re-plant their legs after loading),</li>
 *     <li>orbital strikes that were called in but have not landed yet.</li>
 * </ul>
 * Strikes are timed here (game ticks, paused with the game) rather than with {@code Time.run}, so they are saved,
 * and are dropped when the world resets instead of landing on the next map.
 */
public class OFPersistence{
    public static final String chunkName = "orbital-rail-fortress";
    /** Bump when the chunk layout changes; v1 saves remain readable. */
    static final int chunkVersion = 2;
    /** How far (world units) a loaded unit may be from its saved position and still be matched. */
    static final float matchDistance = 4f;

    public static class PendingStrike{
        public OrbitalStrikeBulletType type;
        public Team team;
        public float x, y, timeLeft;

        public PendingStrike(OrbitalStrikeBulletType type, Team team, float x, float y, float timeLeft){
            this.type = type;
            this.team = team;
            this.x = x;
            this.y = y;
            this.timeLeft = timeLeft;
        }
    }

    static final Seq<PendingStrike> strikes = new Seq<>();
    private static boolean initialized;

    public static void init(){
        if(initialized) return;
        initialized = true;

        Events.on(ResetEvent.class, e -> strikes.clear());
        Events.run(Trigger.update, OFPersistence::update);

        SaveVersion.addCustomChunk(chunkName, new SaveFileReader.CustomChunk(){
            @Override
            public void write(DataOutput stream) throws IOException{
                writeState(stream);
            }

            @Override
            public void read(DataInput stream) throws IOException{
                readState(stream);
            }

            @Override
            public boolean writeNet(){
                // clients joining a server also get anchored tanks and incoming strikes
                return true;
            }
        });
    }

    /** Calls in an orbital strike that lands after {@code delay} ticks of game time. */
    public static void scheduleStrike(OrbitalStrikeBulletType type, Team team, float x, float y, float delay){
        strikes.add(new PendingStrike(type, team, x, y, delay));
    }

    /** Strikes still waiting to land (read-only view for tests and drawing). */
    public static Seq<PendingStrike> pendingStrikes(){
        return strikes;
    }

    static void update(){
        if(strikes.isEmpty()) return;
        if(state.isMenu()){
            // back in the menu: the world these strikes belonged to is gone
            strikes.clear();
            return;
        }
        if(!state.isGame() || state.isPaused()) return;
        tick(Time.delta);
    }

    /** Advances all pending strikes by {@code delta} ticks and fires those that are due. */
    static void tick(float delta){
        for(int i = 0; i < strikes.size; i++){
            PendingStrike s = strikes.get(i);
            s.timeLeft -= delta;
            if(s.timeLeft <= 0f){
                strikes.remove(i--);
                s.type.strike(s.team, s.x, s.y);
            }
        }
    }

    static void writeState(DataOutput stream) throws IOException{
        stream.writeInt(chunkVersion);

        Seq<Unit> anchored = new Seq<>();
        Groups.unit.each(u -> u.type instanceof SiegeTankUnitType st && st.getPlayerAnchor(u), anchored::add);
        stream.writeInt(anchored.size);
        for(Unit u : anchored){
            stream.writeUTF(u.type.name);
            stream.writeFloat(u.x);
            stream.writeFloat(u.y);
        }

        stream.writeInt(strikes.size);
        for(PendingStrike s : strikes){
            stream.writeShort(s.type.id);
            stream.writeByte(s.team.id);
            stream.writeFloat(s.x);
            stream.writeFloat(s.y);
            stream.writeFloat(s.timeLeft);
        }
    }

    static void readState(DataInput stream) throws IOException{
        strikes.clear();
        int version = stream.readInt();
        if(version != 1 && version != chunkVersion){
            Log.warn("[Orbital Rail-Fortress] Unknown save data version @, skipped.", version);
            return;
        }

        int anchoredCount = stream.readInt(), restored = 0;
        for(int i = 0; i < anchoredCount; i++){
            UnitType loadedType = version == 1
                ? content.getByID(ContentType.unit, stream.readShort())
                : content.unit(stream.readUTF());
            float x = stream.readFloat(), y = stream.readFloat();
            if(loadedType instanceof SiegeTankUnitType type){
                Unit unit = closestOfType(type, x, y);
                if(unit != null){
                    type.setPlayerAnchor(unit, true);
                    restored++;
                }
            }
        }

        int strikeCount = stream.readInt();
        for(int i = 0; i < strikeCount; i++){
            short typeId = stream.readShort();
            int team = stream.readByte() & 0xff;
            float x = stream.readFloat(), y = stream.readFloat(), timeLeft = stream.readFloat();
            if(content.getByID(ContentType.bullet, typeId) instanceof OrbitalStrikeBulletType type){
                strikes.add(new PendingStrike(type, Team.get(team), x, y, Math.max(timeLeft, 1f)));
            }
        }
        Log.info("[Orbital Rail-Fortress] Restored @/@ anchored tanks and @ incoming orbital strikes.", restored, anchoredCount, strikes.size);
    }

    private static @Nullable Unit closestOfType(UnitType type, float x, float y){
        Unit best = null;
        float bestDst = matchDistance;
        for(Unit u : Groups.unit){
            if(u.type != type) continue;
            float dst = Mathf.dst(u.x, u.y, x, y);
            if(dst <= bestDst){
                best = u;
                bestDst = dst;
            }
        }
        return best;
    }
}
