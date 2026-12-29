# EnoughVisuals 2.6 — Minecraft 26.3 beta

This branch builds a **test beta**, not a stable release. It targets Minecraft 26.3, Fabric Loader 0.20.1+, Fabric API 0.170.0+26.3 and Java 25.

## Install safely

1. Create a separate Prism Launcher instance for Minecraft 26.3.
2. Use Fabric Loader 0.20.1 or newer and Fabric API 0.170.0+26.3 or newer.
3. Use Java 25. Do not copy this beta over the old 1.21.4 installation and do not keep two EnoughVisuals JARs in the same mods folder.
4. Put the beta JAR in the new instance's `mods` folder. MCEF Modern is embedded in the JAR; do not install the legacy MCEF mod alongside it.
5. Keep the old instance and its JAR unchanged so you can switch back immediately.

## First test sequence

Please test in this order and enable one visual module at a time:

1. Launch to the title screen. Confirm that the ClickGUI opens and closes.
2. Create a new single-player test world; walk around for a minute and open inventory, chat and pause menu.
3. Open ClickGUI and test ordinary HUD/UI functions.
4. Enable and disable Atmosphere, ShaderPlayer, ShaderHands, Attack Effect and MotionBlur one by one. Watch for black frames, missing textures, freezes and FPS drops.
5. Enable WebPanels, create one panel, wait for Chromium to initialize, navigate to a simple HTTPS page, switch tabs, resize/close it, then test browser audio.
6. Only after local checks, test screen sharing with another client. Do not use shared-frame transport as the first browser test.

## Known beta limitations

- The old `EquipmentRendererMixin` remains disabled because it previously caused a fatal Mixin startup failure. Armor hit-color support through that hook is therefore not restored yet.
- ShaderPlayer currently uses glow/smoke particles and a bounding-box contour, not an exact pixel silhouette.
- ShaderHands uses camera-relative accents, not exact hand/item masking or framebuffer blur.
- MotionBlur is a low-resolution temporal ghost, not full-resolution motion-vector blur.
- Atmosphere has palette fog and soft light rays, not shadowed volumetric scattering.
- AttackEffect has Torus and Plasma geometry; the old framebuffer refraction pass is not restored.
- WebPanels chrome is a generated raster atlas, not the original curved MSDF chrome.
- AI Helper was not present in the source files/history reviewed for this port, so it is not included in this beta.

## If it crashes

Do not repeatedly relaunch with the same failing configuration. Keep the instance folder and send:

- `logs/latest.log`
- the newest file from `crash-reports/`, if one was created
- the exact action immediately before the crash (launch, joining a world, opening ClickGUI, enabling a named module, opening WebPanels, etc.)

The first useful failure is generally the most informative. Redact account tokens or other private data before sharing logs.
