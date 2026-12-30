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
4. In ClickGUI, open the HUD module. Toggle **Vitals**, **Hotbar Animations**, **Inventory Animations**, **Notification Animations** and the HUD grid snap controls. Check the vitals element with HP, hunger, XP and armor rows individually enabled/disabled.
5. Open HUD element editing and inspect the custom hotbar settings: slot size, spacing, glass opacity, animation speed, item scale, rounding, selection pulse, item pop, offhand, attack indicator and slot numbers. Drag the hotbar, use the new **Center** button, adjust snap threshold/guide opacity, and change GUI scale.
6. Enable Inventory HUD. Test empty-slot visibility, optional fourth hotbar row, selected-slot highlight, slot size/spacing, opacity and item reveal animation. Turn its global animation switch off and on from ClickGUI.
7. Trigger notifications by enabling/disabling modules and saving/loading a config. Test opacity, speed, visible count, icons, module-state toggles and marquee text; turn global notification animation off/on.
8. Open player inventory, chest, shulker, dispenser, hopper, crafting table, furnace and anvil. Check custom graphite slot tiles and silver hover outlines. Confirm item icons, stack counts, tooltips, special screens (player preview, furnace progress, anvil rename field) remain readable. Test normal click, shift-click, split stacks, drag-to-distribute and quick-move.
9. Hover items and controls to verify the glass tooltip plate preserves the full tooltip text and item image. Toggle Glass Tooltips and adjust opacity in Theme.
10. Open Pause, Options, Title, Select World and Multiplayer screens. Check glass buttons, slider handles, hover response and screen entrance animation. Toggle Glass Screens and Screen Animations in Theme to verify fallbacks.
11. Test ClickGUI search from the middle of a scrolled module list. Search Russian names, English names and IDs (for example `custom_hitbox`); results should jump to the top and remain selectable.
12. Enable **Custom Hitbox**, then **ShaderPlayer** with contour, then **Trails**, separately. Check for render crashes and missing effects after each toggle.
13. Test grass, flowers and leaves in a local world with the default resource pack. In Optimization, keep **Упрощённая листва** and **Быстрая графика** off for the first comparison. Repeat on the NVIDIA GPU; record whether the shaking disappears.
14. Enable and disable Atmosphere, ShaderHands, Attack Effect and MotionBlur one by one. Watch for black frames, missing textures, freezes and FPS drops.
15. Enable WebPanels, create one panel, wait for Chromium to initialize, navigate to a simple HTTPS page, switch tabs, resize/close it, then test browser audio.
16. Only after local checks, test screen sharing with another client. Do not use shared-frame transport as the first browser test.

## Known beta limitations

- The old `EquipmentRendererMixin` remains disabled because it previously caused a fatal Mixin startup failure. Armor hit-color support through that hook is therefore not restored yet.
- ShaderPlayer currently uses glow/smoke particles and a bounding-box contour, not an exact pixel silhouette.
- ShaderHands uses camera-relative accents, not exact hand/item masking or framebuffer blur.
- MotionBlur is a low-resolution temporal ghost, not full-resolution motion-vector blur.
- Atmosphere currently applies fog tint and distance only; god rays and volumetric light scattering are disabled and should be treated as unfinished functionality.
- AttackEffect has Torus and Plasma geometry; the old framebuffer refraction pass is not restored.
- WebPanels chrome is a generated raster atlas, not the original curved MSDF chrome.
- Local AI Helper is included in this beta as a ClickGUI tool page, using an OpenAI-compatible localhost endpoint.
- The custom hotbar is an in-game replacement and now has its own slot-size, spacing, opacity, item-scale, animation and visibility options.
- Inventory HUD is a movable preview grid, separate from the interactive player inventory screen.
- Plain texture-only container screens (generic chest, shulker, dispenser, hopper and crafting table) get a full graphite-glass background replacement. More complex screens (player/creative inventory, furnace, anvil, smithing, beacon and similar) keep special vanilla background elements such as the player preview, tabs, progress indicators and rename fields, with a transparent glass glaze over them.
- Container slot positions, recipes, tooltip contents, click/shift-click, carried stacks and drag-and-drop remain vanilla. The visuals replace the slot surface and hover frame, not the underlying menu geometry or server behavior.
- Vitals HUD is a movable display only; it does not change player health, hunger, XP or armor.
- HUD editor keeps the existing drag-and-drop and saved coordinates. The new Center command and snap controls are convenience tools, not a new layout editor with arbitrary slot reflow.
- Glass styling for pause/options/title and world/server selection is applied to supported vanilla widgets. It does not replace each screen's underlying content or layout.
- Native GUI stratum blur is applied to supported menus and container backgrounds. It is screen-background blur, not independent per-panel refraction or a fully refractive Liquid Glass shader.
- ColorPlus now uses 26.3's native world post-effect list with ten packaged color-grade presets and strength tiers from 25% to 100%. Its effect applies to the rendered world after the hand and before the GUI; HUD, menus and chat are not color-graded by this API.

## Local AI assistant

The beta now includes an **ИИ-помощник** page in the existing ClickGUI tool navigation.

1. Start a local model server before opening Minecraft. The assistant does not download models.
2. With Ollama, use the local base URL `http://127.0.0.1:11434`. The client appends `/v1/chat/completions`.
3. With LM Studio, start its local server and enter its base URL, typically `http://127.0.0.1:1234/v1` (use the actual port shown by LM Studio).
4. Enter the exact installed model name in the Model field.
5. Open ClickGUI → ИИ-помощник, enter a question and press Enter or Send.
6. Ask for a visual preset, for example: `Сделай сдержанный графитовый Liquid Glass с серебряными бликами`. The assistant prepares a preset; you must press **Применить тему** before settings are changed.

The client only accepts HTTP loopback hosts (`localhost`, `127.0.0.1`, `::1`), does not follow redirects, and does not send the conversation to a cloud API. It does not expose file access, shell commands or game-mechanic toggles. The game itself does not provide the assistant with the world, inventory or server state. Endpoint and model name are stored locally in `enoughvisuals/ai-assistant.json` under the game directory; chat history is not persisted.

## ColorPlus

ColorPlus is a world-only 26.3 post-effect. Choose one of ten presets and a strength of 0%, 25%, 50%, 75% or 100%. The GPU effect runs after the hand and held item but before the GUI; it does not recolor the HUD, menus or chat. The ten presets and four nonzero strengths use prebuilt resource chains. Per-channel custom controls, bloom and CAS are intentionally hidden rather than shown as nonfunctional controls.

## Additional beta notes

- Supported menu, title and container backgrounds now request Minecraft 26.3's native GUI stratum blur. It is screen-background blur, not independent per-panel refraction or a fully refractive Liquid Glass shader.
- MSDF validation now checks each atlas independently and verifies its packaged PNG dimensions against its JSON descriptor during `check`. One missing/corrupt atlas should fall back without disabling unrelated font atlases.
- Local AI UI and transport are compile/CI guarded; successful compilation does not prove a running Ollama/LM Studio connection on every machine.

## If it crashes

Do not repeatedly relaunch with the same failing configuration. Keep the instance folder and send:

- `logs/latest.log`
- the newest file from `crash-reports/`, if one was created
- the exact action immediately before the crash (launch, joining a world, opening ClickGUI, enabling a named module, opening WebPanels, etc.)

The first useful failure is generally the most informative. Redact account tokens or other private data before sharing logs.
