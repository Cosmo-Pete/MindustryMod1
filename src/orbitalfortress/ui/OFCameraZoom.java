package orbitalfortress.ui;

import arc.*;
import arc.scene.ui.layout.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import orbitalfortress.type.*;

import static mindustry.Vars.*;

/**
 * Expands Mindustry's camera zoom-out range while the player pilots large
 * Orbital Rail-Fortress siege tanks or 3x-scale orbital warships, and gently
 * zooms out on boarding so the whole craft and its firing arc fit on screen.
 */
public class OFCameraZoom{
    private static float defaultMinZoom = 1.5f;
    private static boolean initialized = false;
    private static int lastUnitId = -1;

    public static void init(){
        if(headless) return;
        Events.on(ClientLoadEvent.class, e -> {
            if(renderer != null){
                defaultMinZoom = renderer.minZoom;
                initialized = true;
            }
        });
        Events.on(ResetEvent.class, e -> restoreDefaultZoom());
        Events.run(Trigger.update, OFCameraZoom::update);
    }

    /** Returns the allowed minimum zoom (smaller = farther out) for a given unit hitSize. */
    public static float minZoomFor(float hitSize, float baseMinZoom){
        if(hitSize >= 130f) return Math.min(baseMinZoom, 0.40f);
        if(hitSize >= 85f) return Math.min(baseMinZoom, 0.62f);
        if(hitSize >= 44f) return Math.min(baseMinZoom, 0.85f);
        return baseMinZoom;
    }

    /** Returns a comfortable initial zoom level when boarding a large vehicle. */
    public static float preferredZoomFor(float hitSize, float baseMinZoom){
        if(hitSize >= 130f) return Math.min(baseMinZoom, 0.62f);
        if(hitSize >= 85f) return Math.min(baseMinZoom, 0.90f);
        if(hitSize >= 44f) return Math.min(baseMinZoom, 1.15f);
        return baseMinZoom;
    }

    private static boolean isLargeModVehicle(Unit unit){
        return unit != null && !unit.dead
            && (unit.type instanceof OFShipUnitType || unit.type instanceof OFTankUnitType)
            && unit.type.hitSize >= 44f;
    }

    private static void update(){
        if(!initialized || renderer == null || !state.isGame()){
            lastUnitId = -1;
            return;
        }
        Unit own = player != null ? player.unit() : null;
        if(!isLargeModVehicle(own)){
            if(lastUnitId != -1){
                restoreDefaultZoom();
            }
            return;
        }

        float targetMin = minZoomFor(own.type.hitSize, defaultMinZoom);
        renderer.minZoom = targetMin;
        float mult = Math.max(0.1f, Core.settings.getFloat("minzoomingamemultiplier", 1f));
        renderer.minZoomInGame = Math.min(renderer.minZoomInGame, targetMin / mult);

        // On boarding a new large vehicle, smoothly zoom out if the camera is closer than comfortable
        if(own.id != lastUnitId){
            lastUnitId = own.id;
            float prefScale = Scl.scl(preferredZoomFor(own.type.hitSize, defaultMinZoom));
            if(renderer.getScale() > prefScale){
                renderer.setScale(prefScale);
            }
        }
    }

    private static void restoreDefaultZoom(){
        lastUnitId = -1;
        if(!initialized || renderer == null) return;
        renderer.minZoom = defaultMinZoom;
        float mult = Math.max(0.1f, Core.settings.getFloat("minzoomingamemultiplier", 1f));
        renderer.minZoomInGame = defaultMinZoom / mult;
        renderer.clampScale();
    }
}
