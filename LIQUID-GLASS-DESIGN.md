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
