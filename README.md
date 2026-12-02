# Orbital Rail-Fortress

A Mindustry (v160+) Java mod that adds super-heavy anchoring siege tanks, flying orbital warships, and three animated assembly complexes. Works on desktop and Android.

## Siege Tanks

| Unit | Tier | Highlights |
|---|---|---|
| **Solaris Rail-Siege** | T9 | 4 light struts, anchors in 1.5 s; the legs turn the hull to aim a rail cannon fixed in it. Point-defense laser turret, radar dish with a huge sight radius shared with the team. |
| **Hyperion Rail Fortress** | T10 | 8 anchor legs that arc lightning while charging. The golden rail driver charges for 2.5 s (its rings light up), then fires one giant piercing slug; a shockwave follows. Two triple-barrel plasma batteries that slow enemies. |
| **Seraphim Orbital Cannon** | T10 | 6 struts and an energy shield while anchored. The 360° turret fires its three barrels in sequence (each recoils, vents steam); every shell marks a spot for an orbital strike 2 s later. Twin front guns. |
| **Valkyrie Missile Citadel** | T10 | 8 legs; missile hatches slide open when anchored and 72 cells launch a swarm of 72 missiles, one per cell (cells go dark as they fire and relight while reloading); player-driven missiles follow the aim point. Traversing piercing centre cannon that also fires while driving. Twin front guns. |
| **Aurelius Land-Dreadnought** | T11 | 10 outriggers, ~3.6 s to anchor and pack up. Quad artillery locked forward while driving, 4-shell salvos with a heat shockwave once anchored. Twin railguns, missile blocks (62 cells), point defense, repair drones, force field while anchored. |

## Orbital Warships

| Unit | Tier | Highlights |
|---|---|---|
| **Aether Mothership** | T10 | Titanium-steel shield flagship with counter-rotating plasma core rings, hexagonal force field, repair & overclock aura, forward EMP plasma cannon, six rotating wing lasers, and four point-defense lasers. |
| **Nemesis Rail-Cruiser** | T10 | Long-range artillery glass cannon. Aligns its entire hull using turning wing verniers, charges its progressive plasma railgun over 2.0 s across 90 tiles, and vents heat through sliding ribbed radiators while twin wing PD defends the flanks. |
| **Tartarus Strike Carrier** | T11 | Asymmetric graphite-and-orange siege carrier. Launches capped **Tartarus Strike Drones** from a sequentially lit port runway, fires twin bow rail cannons with sliding cooling plates, and sweeps enemies with an asymmetric starboard turret array and rotating radar. |
| **Chronos Orbital Dreadnought** | T12 | Flying juggernaut armed with dual 3-cell bow homing torpedo racks, ten rotating broadside heavy cannons, twin wingtip PD, armor plates, shield regeneration, seven orange thrusters, and a massive shockwave detonation. |

## Blocks

- **Orbital Foundry** (11×11): builds Solaris, Hyperion, Seraphim and Valkyrie layer by layer with a gantry crane and IK welding arms.
- **Dreadnought Dock** (13×13): builds the Aurelius Land-Dreadnought.
- **Orbital Shipyard** (13×13): cyan-stabilized aerospace drydock that constructs Aether, Nemesis, Tartarus, Chronos, and Tartarus Strike Drones.

Researched from the Tetrative Reconstructor (Serpulo).

## Controls

When you drive one of the siege tanks yourself, an **Anchor / Drive** button appears on screen (desktop: also the **K** key), showing anchoring/packing progress. Driving locks the main weapon; anchored, the tank cannot move but the main weapon fires when you shoot. When driving the **Seraphim**, a targeting reticle previews the orbital strike impact radius. Works in multiplayer.

In **Sandbox** mode, a collapsible **OF Sandbox** button in the bottom-left corner opens a compact two-column spawn panel for all tanks and orbital warships (ally or enemy team), plus **Heal Team**, **Clear Enemies**, and **Fill Factories**. You can also play the bundled **Orbital Proving Grounds** map (`Custom Game`).

## Installing

Download `MindustryMod1Desktop.jar` (desktop) or `MindustryMod1.jar` (desktop + Android) from Releases / GitHub Actions and import it in Mindustry: **Mods → Import mod → Import from file**.

## Building

Requires JDK 17+.

- Desktop only: `./gradlew jar` → `build/libs/MindustryMod1Desktop.jar`
- Desktop + Android: install the Android SDK (platform 30 or newer, build-tools 34), set `ANDROID_HOME`, put the build-tools folder on `PATH`, then `./gradlew deploy` → `build/libs/MindustryMod1.jar`

GitHub Actions builds the combined jar on every push.

## Credits

Sprites are cut from the faction concept art; sounds are synthesized for this mod. Based on Anuke's Mindustry Java mod template.

The four orbital warships (Aether, Nemesis, Tartarus with its strike drones, Chronos) and the Orbital Shipyard were made with Gemini (Google), co-author of that work.
