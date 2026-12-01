package orbitalfortress.content;

import mindustry.type.*;

public class OFStatusEffects{
    /** Applied to a siege tank while its anchors are down: it cannot move. */
    public static StatusEffect anchored;

    public static void load(){
        anchored = new StatusEffect("anchored"){{
            speedMultiplier = 0f;
            show = false;
            permanent = false;
        }};
    }
}
