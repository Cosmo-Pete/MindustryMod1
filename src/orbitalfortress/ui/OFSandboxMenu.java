package orbitalfortress.ui;

import arc.*;
import arc.math.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.ui.*;
import mindustry.world.blocks.units.UnitFactory.*;
import orbitalfortress.content.*;
import orbitalfortress.world.*;

import static mindustry.Vars.*;

/**
 * Collapsible on-screen test/spawn panel shown only in Sandbox mode (infiniteResources, singleplayer/host).
 * Displays a compact two-column spawn grid for all siege tanks and orbital warships on either team,
 * plus quick heal, cleanup, and Orbital Foundry/Dock/Shipyard factory fill actions.
 */
public class OFSandboxMenu{
    private static boolean expanded = false;
    private static boolean spawnEnemy = false;

    public static void init(){
        if(headless) return;
        Events.on(ClientLoadEvent.class, e -> buildHud());
        Events.on(ResetEvent.class, e -> {
            expanded = false;
            spawnEnemy = false;
        });
    }

    private static boolean available(){
        return state.isGame() && ui.hudfrag.shown && state.rules.infiniteResources && !net.client();
    }

    private static void buildHud(){
        ui.hudGroup.fill(root -> {
            root.name = "of-sandbox-menu";
            root.left().bottom()
                .marginLeft(Core.scene.marginLeft + 10f)
                .marginBottom(Core.scene.marginBottom + 10f);
            root.visible(OFSandboxMenu::available);

            root.table(Tex.buttonEdge3, panel -> {
                panel.defaults().pad(2f);
                final boolean[] lastExpanded = {!expanded};
                panel.button("", Styles.togglet, () -> {
                    expanded = !expanded;
                    rebuildContent(panel);
                }).height(38f).minWidth(180f).update(b -> {
                    if(lastExpanded[0] == expanded) return;
                    b.getLabel().setWrap(false);
                    lastExpanded[0] = expanded;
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
        final int[] lastTeamKey = {-1};
        body.button("", Styles.togglet, () -> spawnEnemy = !spawnEnemy).height(34f).update(b -> {
            Team t = targetTeam();
            int key = (spawnEnemy ? 1 : 0) | (t.id << 1);
            if(lastTeamKey[0] == key) return;
            lastTeamKey[0] = key;
            b.setText((spawnEnemy ? "[scarlet]" : "[accent]") + Core.bundle.format("orbital-rail-fortress.sandbox.team", t.localized()));
            b.setChecked(spawnEnemy);
        }).row();

        // Compact two-column grid inside a bounded ScrollPane so 720p / high UI scales never overflow
        UnitType[] units = {
            OFUnitTypes.solaris,
            OFUnitTypes.aether,
            OFUnitTypes.hyperion,
            OFUnitTypes.nemesis,
            OFUnitTypes.seraphim,
            OFUnitTypes.tartarus,
            OFUnitTypes.valkyrie,
            OFUnitTypes.chronos,
            OFUnitTypes.aurelius,
            OFUnitTypes.tartarusDrone
        };
        float maxGridH = Core.graphics != null ? Math.max(180f, Math.min(340f, Core.graphics.getHeight() * 0.42f)) : 280f;
        body.pane(list -> {
            list.defaults().pad(2f).height(34f).minWidth(175f).growX();
            for(int i = 0; i < units.length; i++){
                UnitType type = units[i];
                var cell = list.button(b -> {
                    b.left();
                    b.image(type.uiIcon).scaling(Scaling.fit).size(24f).padRight(5f);
                    b.add(type.localizedName).left().growX().get().setWrap(false);
                }, Styles.defaultt, () -> spawnUnit(type));
                if(i % 2 == 1) cell.row();
            }
        }).maxHeight(maxGridH).growX().row();

        body.table(actions -> {
            actions.defaults().growX().height(32f).pad(2f);
            actions.button(Core.bundle.get("orbital-rail-fortress.sandbox.heal"), Styles.defaultt, OFSandboxMenu::healPlayerUnits);
            actions.button(Core.bundle.get("orbital-rail-fortress.sandbox.clear"), Styles.defaultt, OFSandboxMenu::clearEnemyUnits);
        }).growX().row();
        body.button(Core.bundle.get("orbital-rail-fortress.sandbox.fill"), Styles.defaultt, OFSandboxMenu::fillFactories).height(32f).row();
    }

    private static Team targetTeam(){
        Team playerTeam = player != null ? player.team() : state.rules.defaultTeam;
        if(!spawnEnemy) return playerTeam;
        if(state.rules.waveTeam != playerTeam) return state.rules.waveTeam;
        return playerTeam != Team.crux ? Team.crux : Team.sharded;
    }

    private static void spawnUnit(UnitType type){
        if(!available()) return;
        Unit own = player != null && player.unit() != null && !player.unit().dead ? player.unit() : null;
        float sx = own != null ? own.x : Core.camera.position.x;
        float sy = own != null ? own.y : Core.camera.position.y;
        float facing = own != null ? own.rotation : 90f;
        float ownSize = own != null ? own.hitSize : 0f;
        Tmp.v1.set(spawnOffset(ownSize, type.hitSize, spawnEnemy), 0f).rotate(facing);
        float x = Mathf.clamp(sx + Tmp.v1.x + Mathf.range(12f), 0f, world.unitWidth());
        float y = Mathf.clamp(sy + Tmp.v1.y + Mathf.range(12f), 0f, world.unitHeight());
        Unit u = type.spawn(targetTeam(), x, y);
        if(u != null){
            // allies face the same way as the player; enemies face the player
            u.rotation = spawnEnemy ? facing + 180f : facing;
        }
    }

    /**
     * How far in front of the player (world units) a tank is spawned so it never lands on top of the player's unit:
     * allies just clear of it, enemies about 40 tiles away so they do not open fire point-blank.
     */
    public static float spawnOffset(float ownHitSize, float spawnHitSize, boolean enemy){
        float clear = ownHitSize / 2f + spawnHitSize / 2f + 16f;
        return enemy ? Math.max(clear, 40f * 8f) : clear;
    }

    /** Loads every Orbital Foundry / Dreadnought Dock / Orbital Shipyard of the player's team with items for its active plan. */
    private static void fillFactories(){
        if(!available() || player == null) return;
        Team team = player.team();
        Groups.build.each(b -> b.team == team && b.block instanceof OrbitalFoundry && b instanceof UnitFactoryBuild, b -> {
            OrbitalFoundry block = (OrbitalFoundry)b.block;
            UnitFactoryBuild build = (UnitFactoryBuild)b;
            if(block.plans.isEmpty()) return;
            if(build.currentPlan < 0 || build.currentPlan >= block.plans.size){
                build.configure(0);
            }
            int plan = Math.max(0, build.currentPlan);
            for(ItemStack stack : block.plans.get(plan).requirements){
                b.items.set(stack.item, Math.min(block.itemCapacity, Math.max(b.items.get(stack.item), stack.amount)));
            }
        });
    }

    private static void healPlayerUnits(){
        if(!available() || player == null) return;
        Team team = player.team();
        Groups.unit.each(u -> u.team == team, u -> {
            u.health = u.maxHealth;
            u.clearStatuses();
        });
    }

    private static void clearEnemyUnits(){
        if(!available()) return;
        Team playerTeam = player != null ? player.team() : state.rules.defaultTeam;
        Groups.unit.each(u -> u.team != playerTeam, u -> {
            mindustry.content.Fx.unitDespawn.at(u.x, u.y, 0f, u);
            u.remove();
        });
    }
}
