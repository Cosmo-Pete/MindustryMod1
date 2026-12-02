package orbitalfortress.ui;

import arc.*;
import arc.input.*;
import arc.scene.ui.*;
import arc.util.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.ui.*;
import orbitalfortress.type.*;

import static mindustry.Vars.*;

/**
 * Lets the player switch any {@link SiegeTankUnitType} between driving and anchored mode:
 * an on-screen button (phones and PC) and the K key (PC), showing live anchor deployment progress.
 * <p>
 * Multiplayer: a client sends its choice to the server ("of-anchor" packet, "unitId:0|1"); the server checks that
 * the unit is really that player's and forwards the new mode to every client.
 */
public class OFControls{
    public static final String packet = "of-anchor";
    public static KeyCode toggleKey = KeyCode.k;

    public static void init(){
        // server side (also runs when hosting a game)
        netServer.addPacketHandler(packet, (player, content) -> {
            Unit unit = parse(content);
            if(unit == null || player == null || player.unit() != unit) return;
            boolean anchored = content.endsWith(":1");
            ((SiegeTankUnitType)unit.type).setPlayerAnchor(unit, anchored);
            Call.clientPacketReliable(packet, content);
        });

        if(headless) return;

        netClient.addPacketHandler(packet, content -> {
            Unit unit = parse(content);
            if(unit != null) ((SiegeTankUnitType)unit.type).setPlayerAnchor(unit, content.endsWith(":1"));
        });

        Events.on(ClientLoadEvent.class, e -> buildHud());

        Events.run(Trigger.update, () -> {
            if(state.isGame() && Core.scene.getKeyboardFocus() == null && Core.input.keyTap(toggleKey) && controlled() != null){
                toggle();
            }
        });
    }

    /** The siege tank the local player is driving, or null. */
    public static Unit controlled(){
        Unit unit = player == null ? null : player.unit();
        return unit != null && unit.isValid() && unit.type instanceof SiegeTankUnitType ? unit : null;
    }

    public static void toggle(){
        Unit unit = controlled();
        if(unit == null) return;
        SiegeTankUnitType type = (SiegeTankUnitType)unit.type;
        boolean anchored = !type.getPlayerAnchor(unit);
        type.setPlayerAnchor(unit, anchored); // predict locally
        String content = unit.id + ":" + (anchored ? 1 : 0);
        if(net.client()){
            Call.serverPacketReliable(packet, content);
        }else if(net.server()){
            Call.clientPacketReliable(packet, content);
        }
    }

    private static @Nullable Unit parse(String content){
        int split = content.indexOf(':');
        if(split <= 0) return null;
        int id = Strings.parseInt(content.substring(0, split), -1);
        Unit unit = Groups.unit.getByID(id);
        return unit != null && unit.type instanceof SiegeTankUnitType ? unit : null;
    }

    private static void buildHud(){
        ui.hudGroup.fill(t -> {
            t.name = "of-anchor-controls";
            t.right().bottom().marginRight(10f).marginBottom(Core.app.isMobile() ? 230f : 150f);
            t.visible(() -> state.isGame() && ui.hudfrag.shown && controlled() != null);

            TextButton button = t.button("", Styles.togglet, OFControls::toggle).size(220f, 58f).get();
            button.update(() -> {
                Unit unit = controlled();
                if(unit == null) return;
                SiegeTankUnitType type = (SiegeTankUnitType)unit.type;
                boolean anchored = type.getPlayerAnchor(unit);
                float deploy = type.getDeployProgress(unit);
                String key = Core.app.isDesktop() ? " [lightgray][" + toggleKey.toString() + "][]" : "";
                String label;
                if(anchored && deploy < 0.96f){
                    label = Core.bundle.format("orbital-rail-fortress.anchoring", Math.round(deploy * 100f));
                }else if(!anchored && deploy > 0.04f){
                    label = Core.bundle.format("orbital-rail-fortress.retracting", Math.round(deploy * 100f));
                }else{
                    label = Core.bundle.get(anchored ? "orbital-rail-fortress.drive" : "orbital-rail-fortress.anchor");
                }
                button.setText(label + key);
                button.setChecked(anchored);
            });
        });
    }
}
