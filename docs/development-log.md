# Orbital Rail-Fortress — development log

Summary of the conversation in which this mod was built (Dec 1–2, 2026). Requests were written in Czech; this log is in English.

## Setup
- Researched Mindustry modding: Java mod based on `Anuken/MindustryJavaModTemplate`, Mindustry **v160**, JDK 17, Gradle.
- Cloud environment `mindustry-mod1` created with access to JitPack, GitHub, Gradle and Google (Android SDK).
- Template copied in; fixed `minGameVersion` (160.3 → 160, otherwise the mod never ran) and added the missing Gradle wrapper (CI failed without it).
- Android build: Android SDK platform 30 + **build-tools 34** (30.0.3's d8 cannot read Java 17 classes). Build with JDK 17: `./gradlew deploy` → combined desktop+Android jar. GitHub Actions builds it on every push.
- Testing: Mindustry v160 headless server (`server-release.jar`) with JS console for logic tests; desktop client under Xvfb (Mesa llvmpipe) with a test-only capture mod for screenshots/GIFs.

## Content (all sprites cut from the user's concept art)
- **Solaris Rail-Siege (T9)** — 4 corner struts, anchors in 1.5 s, legs turn the hull to aim a fixed rail cannon (rail slot glows while charging), point-defense laser turret, spinning radar dish (fogRadius 70), animated treads, exhaust smoke.
- **Hyperion Beam Fortress (T10)** — 8 legs hidden while driving, golden reactor turret (rotates alone), 4 s charge (rings glow) → 5 s continuous melting beam, lightning from anchors, fires along the beam, shockwave when the beam ends, 2 triple-barrel batteries that slow enemies, heat glow, custom beam sounds.
- **Seraphim Orbital Cannon (T10)** — 6 struts, shield while anchored, 360° turret firing barrels 1-2-3 with per-barrel recoil and steam, orbital strike shells (marker → beam from orbit after 2 s), twin front guns.
- **Valkyrie Missile Citadel (T10)** — 8 legs, missile hatches slide open when anchored, 72 cells (8 × 3×3) → 72 homing missiles (cells go dark in launch order and relight while reloading), piercing centre cannon usable while driving, front guns.
- **Aurelius Land-Dreadnought (T11)** — 10 outriggers, ~3.6 s anchor / ~3.6 s unanchor, quad artillery locked forward while driving (travel cradle), 4-shell salvos + heat shockwave, twin railguns, missile blocks (2×15 + 2×16 = 62 cells), point defense, repair drones (mega), force field while anchored, 250k HP.
- **Orbital Foundry (11×11)** — builds Solaris/Hyperion/Seraphim/Valkyrie; layer-by-layer printing with hologram and scan line, gantry crane with welding trolley, 4 IK robot arms (fixed elbow side), blast doors that open for the output, spinning radars, blinking beacons, steam vents.
- **Dreadnought Dock (13×13)** — same machinery, builds Aurelius.
- Research: Tetrative Reconstructor → Orbital Foundry → Solaris → Hyperion/Seraphim/Valkyrie; Foundry → Dreadnought Dock → Aurelius.

## Systems
- `SiegeTankUnitType`: anchoring driven by the main weapon's warmup (AI) or by the player's Anchor/Drive toggle (on-screen button + K key, multiplayer packets "of-anchor"); anchored status stops movement; force field only while anchored; shockwave after beam or salvo; vent steam; dust when legs plant.
- `SiegeWeapon`: turret lock while driving, charge glow, salvo/bullet hooks (main weapon only).
- `MissilePodWeapon`: one missile per visible cell, launch flash/smoke, cells reload in order.
- `OFTankUnitType`: tread frame animation, spinners, exhaust smoke, track marks, wreck debris + secondary explosions.
- Team colour via `-cell` masks of the gold trim; `-full` icons include turrets.
- Custom synthesized sounds: reactor charge, beam start + hum, orbital strike, anchor clamp, missile launch.
- All in-game text English (`assets/bundles/bundle.properties`); README in English.

## Notable bugs found and fixed
- `mount.bullet` stays set for every weapon in Mindustry (cleared only for continuous ones) → tanks stayed anchored forever after a projectile shot. Now "beam active" = continuous && bullet != null.
- Fields of an anonymous `ShootBarrel` shadowed local variables → salvos fired 1 missile instead of all.
- IK arm elbow flipped when both solutions were equally far from the centre → fixed elbow side.
- Hyperion turret could not aim because the anchored status also stopped hull turning → turret rotates instead.

## Completed polish & remaining features
- **Upgraded factory quality**:
  - Redesigned all `orbital-foundry*` and `dreadnought-dock*` sprites (and cleaned `valkyrie-cover.png`) to match the shaded white-gold and gunmetal aesthetic of the faction art; added mod `icon.png`.
  - Fixed `OrbitalFoundry` IK arm reach scaling (`armUpper`/`armLower` scale with block `size`, so 11×11 reaches `42` units and 13×13 reaches `58.8` units instead of `28`).
  - Fixed hologram overlap while a completed unit rolls out, added blast door pre-opening with `Sounds.door`, pad progress arc, corner holo-projector beams, gantry plasma welding beam, port safety strobes, and factory ambient/create sounds.
  - Tuned factory durability (`9000 HP / 12 armor` for Orbital Foundry, `16000 HP / 16 armor` for Dreadnought Dock) and unit `fogRadius` values.
- **UI, controls & testing tools**:
  - Live anchoring/packing progress percentage on the `OFControls` Anchor/Drive button.
  - Orbital strike target radius preview reticle when a player controls Seraphim.
  - Collapsible `OFSandboxMenu` in Sandbox mode (spawn any of the 5 tanks for ally or enemy team, heal team, clear enemies).
  - Generated and verified the bundled showcase map `assets/maps/orbital-proving-grounds.msav` (**Orbital Proving Grounds**).

## How to spawn a unit
- Sandbox: build the Orbital Foundry / Dreadnought Dock, add a Power Source, select the unit (raise the unit build speed in the map rules to make it faster).
- Desktop console (enable "Console" in settings, press F8):
  `Vars.content.unit("orbital-rail-fortress-hyperion").spawn(Vars.player.team(), Vars.player.x, Vars.player.y)`
