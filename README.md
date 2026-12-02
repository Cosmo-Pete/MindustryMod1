# Orbital Rail-Fortress

A Mindustry (v160+) Java mod that adds a faction of white-gold super-heavy siege tanks that anchor themselves into the ground to fire, plus two animated factories that build them. Works on desktop and Android.

## Units

| Unit | Tier | Highlights |
|---|---|---|
| **Solaris Rail-Siege** | T9 | 4 light struts, anchors in 1.5 s; the legs turn the hull to aim a rail cannon fixed in it. Point-defense laser turret, radar dish with a huge sight radius shared with the team. |
| **Hyperion Beam Fortress** | T10 | 8 anchor legs that arc lightning while firing. The golden reactor turret charges for 4 s (its rings light up), then fires a 5 s melting plasma beam; a shockwave follows. Two triple-barrel plasma batteries that slow enemies. |
| **Seraphim Orbital Cannon** | T10 | 6 struts and an energy shield while anchored. The 360° turret fires its three barrels in sequence (each recoils, vents steam); every shell marks a spot for an orbital strike 2 s later. Twin front guns. |
| **Valkyrie Missile Citadel** | T10 | 8 legs; missile hatches slide open when anchored and 48 cells launch a swarm of 48 homing missiles, one per cell (cells go dark as they fire and relight while reloading). Piercing centre cannon that also fires while driving. Twin front guns. |
| **Aurelius Land-Dreadnought** | T11 | 10 outriggers, 4 s to anchor and almost as long to pack up. Quad artillery locked forward while driving, 4-shell salvos with a heat shockwave once anchored. Twin railguns, missile blocks, point defense, repair drones, force field while anchored. |

## Blocks

- **Orbital Foundry** (11×11): builds Solaris, Hyperion, Seraphim and Valkyrie. Units are printed layer by layer while a gantry crane and four robot arms weld along the build front; blast doors open to let the finished unit out.
- **Dreadnought Dock** (13×13): builds the Aurelius.

Both are researched after the Tetrative Reconstructor (Serpulo). Solaris can also be built in the Erekir Tank Assembler.

## Controls

When you drive one of the siege tanks yourself, an **Anchor / Drive** button appears on screen (desktop: also the **K** key), showing anchoring/packing progress. Driving locks the main weapon; anchored, the tank cannot move but the main weapon fires when you shoot. When driving the **Seraphim**, a targeting reticle previews the orbital strike impact radius. Works in multiplayer.

In **Sandbox** mode, a collapsible **OF Sandbox** button in the bottom-left corner lets you spawn any of the five tanks (ally or enemy team), heal your units, or clear enemies for testing. You can also play the bundled **Orbital Proving Grounds** map (`Custom Game`) with pre-built factories and ready-to-drive tanks.

## Installing

Download the jar from the latest GitHub Actions run (or a release) and import it in Mindustry: **Mods → Import mod → Import from file**.

## Building

Requires JDK 17.

- Desktop only: `./gradlew jar` → `build/libs/<name>Desktop.jar`
- Desktop + Android: install the Android SDK (platform 30 or newer, build-tools 34), set `ANDROID_HOME`, put the build-tools folder on `PATH`, then `./gradlew deploy` → `build/libs/<name>.jar`

GitHub Actions builds the combined jar on every push.

## Credits

Sprites are cut from the faction concept art; sounds are synthesized for this mod. Based on Anuke's Mindustry Java mod template.
