---
name: liquid-glass-ui
description: Implement Cine Portrait Liquid Glass UI with the Backdrop library — glass bottom navigation, player pills, bottom sheets, toggles and sliders, Glass ON/OFF states from ELEMENTS.md, Settings toggle, never auto-off. Use for any UI element or glass work.
---

# Liquid Glass UI

Read `../../ELEMENTS.md` (the element catalogue) and
`../../DESIGN.md` §2, §8, §12 first. Every element is pre-planned in
Glass ON and Glass OFF states; build exactly those elements.

## Library

Backdrop — https://github.com/Kyant0/AndroidLiquidGlass
(Apache-2.0, Compose Multiplatform), documentation
https://kyant.gitbook.io/backdrop, Maven
`io.github.kyant0:backdrop:<version>`. Pin the version in
`gradle/libs.versions.toml`; check minimum Android/Compose
requirements against the low-end target before adding/upgrading.

It draws a copy of the background into the foreground with effects
(blur, refraction, edge highlight). It ships **no high-level
components**; build from its example components (LiquidBottomTabs,
LiquidButton, LiquidToggle, LiquidSlider) and tutorials (glass
bottom bar, interactive glass bottom bar, glass bottom sheet, glass
slider, smoother rounded corners).

## Rules (hard)

1. **Never auto-off.** Glass defaults ON for every user and every
   phone, however weak, so everyone experiences it even if slower.
   The only switch is Settings → Liquid Glass. Never disable based
   on device power, frame rate or battery.
2. **One parameter.** Each element is a shared component taking
   `glass: Boolean` from the single settings value. Switching
   changes material only — never position, size, text or function.
   Never fork layouts per state.
3. **Small floating surfaces only:** bottom navigation pill, player
   pill buttons, play/pause circle, seek bar, volume/brightness
   pills, bottom sheets, toggles, sliders, floating menus, search
   bar, badges, toasts, mini-player. Never full-screen blur over a
   playing movie.
4. **Palette:** white / light cool-grey, near-black text, deep teal
   accent. No yellow, no orange, no warm beige. Dark theme near-black,
   same accent. Glass OFF = solid surface (white / `#1C1C1F`) or flat
   translucent, 1dp subtle border, same shadow.
5. **Readability:** white text on glass gets slight darkening behind
   it when the backdrop is bright. Selected states stay obvious
   (teal + check in sheets; teal icon/label + highlight bubble in nav).
6. **Tokens:** cards 24dp radius, sheets 28dp top corners, pills fully
   round, spring motion 250–350ms, controls fade ~200ms and auto-hide
   after 3s in the player.
7. **New element?** Add it to `ELEMENTS.md` with both states first,
   then build it.

## Where glass applies (summary; ELEMENTS.md is authoritative)

Bottom navigation (LiquidBottomTabs pattern, content scrolls
underneath), player pills (Reframe · Audio · Subtitles · More),
play/pause, seek bar (glass slider pattern), volume/brightness
indicators, bottom sheets, toggles (LiquidToggle), sliders
(LiquidSlider), secondary floating buttons, thumbnail badges,
long-press menus, search bar, toast pills, mini-player. Cards
themselves are solid content, not glass. Primary buttons are teal
pills in both states.

## Performance

Glass is GPU work. Keep surfaces small, shadows simple on low-end
phones, and motion at 60fps where possible — but optimise the
surface, never remove the effect automatically. Verify on the
low-end test phone with a movie playing and reframe analysis running;
record device and result. Reduced-motion setting turns spring motion
into a gentle fade; it does not disable glass.
