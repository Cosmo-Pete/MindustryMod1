package orbitalfortress.ui;

import arc.*;
import arc.scene.ui.*;
import arc.scene.ui.layout.*;
import arc.math.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.ui.*;
import orbitalfortress.content.*;

import static mindustry.Vars.*;

/**
 * Collapsible on-screen test/spawn panel shown only in Sandbox mode (infiniteResources, singleplayer/host).
 * Allows spawning any of the 5 siege tanks for either the player's team or the enemy wave team, plus quick
 * heal and cleanup actions for combat testing.
 */
public class OFSandboxMenu{
    private static boolean expanded = false;
    private static boolean spawnEnemy = false;

    public static void init(){
        if(headless) return;
        Events.on(ClientLoadEvent.class, e -> buildHud());
    }

    private static boolean available(){
        return state.isGame() && ui.hudfrag.shown && state.rules.infiniteResources && !net.client();
    }

    private static void buildHud(){
        ui.hudGroup.fill(root -> {
            root.name = "of-sandbox-menu";
            root.left().bottom().marginLeft(10f).marginBottom(10f);
            root.visible(OFSandboxMenu::available);

            root.table(Tex.buttonEdge3, panel -> {
                panel.defaults().pad(2f);
                panel.button("", Styles.togglet, () -> {
                    expanded = !expanded;
                    rebuildContent(panel);
                }).height(38f).minWidth(138f).update(b -> {
                    b.setText(Core.bundle.get(expanded ? "orbital-rail-fortress.sandbox.hide" : "orbital-rail-fortress.sandbox.open"));
                    b.setChecked(expanded);
                }).row();
                panel.table(body -> {}).name("body");
            });
        });
    }

    private static void rebuildContent(Table panel){
        Table body = panel.find("body");
        if(body == null) return;
        body.clearChildren();
        if(!expanded) return;

        body.defaults().growX().pad(2f);

        // Team selector: player team vs wave enemy team
        body.button("", Styles.togglet, () -> spawnEnemy = !spawnEnemy).height(34f).update(b -> {
            Team t = targetTeam();
            b.setText((spawnEnemy ? "[scarlet]" : "[accent]") + Core.bundle.format("orbital-rail-fortress.sandbox.team", t.localized()));
            b.setChecked(spawnEnemy);
        }).row();

        // Spawn button for each of the 5 siege tanks
        UnitType[] tanks = {
            OFUnitTypes.solaris,
            OFUnitTypes.hyperion,
            OFUnitTypes.seraphim,
            OFUnitTypes.valkyrie,
            OFUnitTypes.aurelius
        };
        for(UnitType type : tanks){
            body.button(b -> {
                b.left();
                b.image(type.uiIcon).size(24f).padRight(6f);
                b.add(type.localizedName).left().growX();
            }, Styles.defaultt, () -> spawnTank(type)).height(36f).minWidth(210f).row();
        }

        body.table(actions -> {
            actions.defaults().growX().height(32f).pad(2f);
            actions.button(Core.bundle.get("orbital-rail-fortress.sandbox.heal"), Styles.defaultt, OFSandboxMenu::healPlayerUnits);
            actions.button(Core.bundle.get("orbital-rail-fortress.sandbox.clear"), Styles.defaultt, OFSandboxMenu::clearEnemyUnits);
        }).growX().row();
    }

    private static Team targetTeam(){
        Team playerTeam = player != null ? player.team() : state.rules.defaultTeam;
        if(!spawnEnemy) return playerTeam;
        return state.rules.waveTeam != playerTeam ? state.rules.waveTeam : Team.crux;
    }

    private static void spawnTank(UnitType type){
        if(!available()) return;
        float sx = player != null ? player.x : Core.camera.position.x;
        float sy = player != null ? player.y : Core.camera.position.y;
        float ox = Mathf.range(24f), oy = Mathf.range(24f);
        Unit u = type.spawn(targetTeam(), sx + ox, sy + oy);
        if(u != null){
            u.rotation = player != null && player.unit() != null ? player.unit().rotation : 90f;
        }
    }

    private static void healPlayerUnits(){
        if(!available() || player == null) return;
        Team team = player.team();
        Groups.unit.each(u -> u.team == team, u -> {
            u.health = u.maxHealth;
            u.shield = Math.max(u.shield, 0f);
        });
    }

    private static void clearEnemyUnits(){
        if(!available()) return;
        Team playerTeam = player != null ? player.team() : state.rules.defaultTeam;
        Groups.unit.each(u -> u.team != playerTeam, Unit::kill);
    }
}
