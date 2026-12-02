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
 * an on-screen button (phones and PC) and a rebindable hotkey (default K on PC), showing live anchor deployment progress.
 * <p>
 * Multiplayer: a client sends its choice to the server ("of-anchor" packet, "unitId:0|1"); the server checks that
 * the unit is really that player's and forwards the new mode to other clients (and syncs existing anchored units on join).
 */
public class OFControls{
    public static final String packet = "of-anchor";
    public static KeyBind toggleBind;

    public static void init(){
        // server side (also runs when hosting a game)
        netServer.addPacketHandler(packet, (player, content) -> {
            Unit unit = parse(content);
            if(unit == null || player == null || player.unit() != unit) return;
            boolean anchored = content.endsWith(":1");
            ((SiegeTankUnitType)unit.type).setPlayerAnchor(unit, anchored);
            // forward to all other clients so the sender's newer local prediction is never overwritten
            Groups.player.each(other -> other != player && other.con != null,
                other -> Call.clientPacketReliable(other.con, packet, content));
        });

        Events.on(PlayerJoin.class, e -> {
            if(!net.server() || e.player == null || e.player.con == null) return;
            for(Unit u : anchoredUnitsSnapshot()){
                Call.clientPacketReliable(e.player.con, packet, u.id + ":1");
            }
        });

        if(headless) return;

        toggleBind = KeyBind.add("orbital-rail-fortress.anchor", KeyCode.k, "general");

        netClient.addPacketHandler(packet, content -> {
            Unit unit = parse(content);
            if(unit != null) ((SiegeTankUnitType)unit.type).setPlayerAnchor(unit, content.endsWith(":1"));
        });

        Events.on(ClientLoadEvent.class, e -> buildHud());

        Events.run(Trigger.update, () -> {
            if(state.isGame() && !state.isPaused() && !Core.scene.hasDialog()
                && Core.scene.getKeyboardFocus() == null && Core.input.keyTap(toggleBind) && controlled() != null){
                toggle();
            }
        });
    }

    private static arc.struct.Seq<Unit> anchoredUnitsSnapshot(){
        arc.struct.Seq<Unit> list = new arc.struct.Seq<>();
        Groups.unit.each(u -> u.type instanceof SiegeTankUnitType st && st.getPlayerAnchor(u), list::add);
        return list;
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

    public static @Nullable Unit parse(String content){
        if(content == null) return null;
        int split = content.indexOf(':');
        if(split <= 0) return null;
        int id = Strings.parseInt(content.substring(0, split), -1);
        Unit unit = Groups.unit.getByID(id);
        return unit != null && unit.type instanceof SiegeTankUnitType ? unit : null;
    }

    private static void buildHud(){
        ui.hudGroup.fill(t -> {
            t.name = "of-anchor-controls";
            t.left().bottom()
                .marginLeft(Core.scene.marginLeft + 10f)
                .marginBottom(Core.scene.marginBottom + (mobile ? 112f : 64f));
            t.visible(() -> state.isGame() && ui.hudfrag.shown && controlled() != null);

            final int[] lastState = {-1};
            TextButton button = t.button("", Styles.togglet, OFControls::toggle).minWidth(190f).height(54f).pad(6f).get();
            button.update(() -> {
                Unit unit = controlled();
                if(unit == null) return;
                SiegeTankUnitType type = (SiegeTankUnitType)unit.type;
                boolean anchored = type.getPlayerAnchor(unit);
                float deploy = type.getDeployProgress(unit);
                int pct = Math.round(deploy * 100f);
                int mode = anchored && deploy < 0.96f ? 1 : (!anchored && deploy > 0.04f ? 2 : (anchored ? 3 : 0));
                int keyHash = (mode << 8) | pct;
                if(keyHash == lastState[0]) return;
                lastState[0] = keyHash;

                String key = !mobile && toggleBind != null && toggleBind.value != null
                    ? " [lightgray][" + toggleBind.value.toString() + "][]" : "";
                String label = switch(mode){
                    case 1 -> Core.bundle.format("orbital-rail-fortress.anchoring", pct);
                    case 2 -> Core.bundle.format("orbital-rail-fortress.retracting", pct);
                    case 3 -> Core.bundle.get("orbital-rail-fortress.drive");
                    default -> Core.bundle.get("orbital-rail-fortress.anchor");
                };
                button.setText(label + key);
                button.setChecked(anchored);
            });
        });
    }
}
