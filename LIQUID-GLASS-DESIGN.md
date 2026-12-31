# Enough Visuals — Liquid Glass UI

## Visual direction

The ClickGUI uses a premium, restrained liquid-glass language: deep graphite surfaces, near-black backgrounds, soft silver typography, polished edge highlights and very subtle cool-white reflections. The reference image is a visual target, not a reason to replace the existing navigation, module registry, settings model or interaction architecture.

## Palette

- Background: near-black graphite (#080C12)
- Panels: deep graphite (#10161E to #131A23)
- Raised / hover surfaces: cool charcoal (#1A232E)
- Main text: soft white (#F1F3F6)
- Secondary text: muted silver (#BBC2CC)
- Accent: neutral silver (#DCE2EA)
- Allowed reflections: very low-opacity cool silver / pearl; no saturated RGB accents by default

## Surface rules

- Rounded, translucent panel fills with low-contrast silver edge reflections.
- Keep highlights narrow and sparse; never chrome-fill every surface.
- Use glass-like materials on the window, navigation selection, search field and module cards.
- Preserve readable text contrast and visible interactive states.
- Keep animation subtle and avoid per-frame blur kernels, framebuffer readback or extra render targets for decorative effects.

## Compatibility rules

- Preserve the existing MenuScreen, ModuleCard, setting types, input handling, keybinds, search, scrolling and tool pages.
- Minecraft 26.3's GUI extraction is deferred. Do not call legacy immediate OpenGL or framebuffer capture from GUI extraction callbacks.
- The current 26.3 glass surface is a lightweight translucent + specular treatment. True backdrop blur, distortion and refraction require a separately verified render-graph implementation.


## Main menu and HUD editor interaction

- Main-menu buttons use the same graphite glass surface as the ClickGUI. The selected state is neutral silver/ice rather than a saturated purple accent.
- The HUD editor is available in-world while the HUD module is enabled:
  - **Shift + left-drag** moves a hovered HUD element.
  - **Right-click** a HUD element to open its settings popover.
  - **Shift + right-click** empty space to add a HUD element.
- The editor uses Minecraft scaled GUI coordinates for pointer input, drag targets and popovers. Normal left-click, right-click and block placement remain unchanged unless an editor target or modifier gesture is used.
- The hover outline and settings popover are rendered in the deferred GUI pass. No framebuffer blur or raw OpenGL state is required.


## ClickGUI dashboard layout

- The ClickGUI uses a wider 16:9 composition with a left module navigation, central module/settings area, and a right information rail.
- The right rail shows the client identity/version, live FPS derived from the frame delta, and Java heap usage/max. It does not fabricate CPU or GPU load figures.
- Four selectable visual presets are shown below the central content: Standard, Premium, Atmospheric and Minimal. Selecting a card marks it; the right-side Apply action applies the chosen accent and Liquid Glass material values. Reset returns to Standard.
- The AI Assistant can be opened directly from the quick-actions rail.
- The panel uses the existing lightweight glass renderer; no framebuffer blur or per-widget render targets are introduced.
