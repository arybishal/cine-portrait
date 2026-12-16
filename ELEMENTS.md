# Cine Portrait — UI Elements (pre-planned)

Every reusable UI element, defined once here so any builder creates
exactly the same element everywhere. Each element has two states:
**Glass ON** (Liquid Glass via Backdrop library) and **Glass OFF**
(simple surface, same size/layout/behaviour). The user switches in
Settings → Liquid Glass. It is never turned off automatically, even on
small/weak phones. Switching changes only the surface material, never
position, size, text or function.

Library: Backdrop — https://github.com/Kyant0/AndroidLiquidGlass,
docs https://kyant.gitbook.io/backdrop, `io.github.kyant0:backdrop:<version>`.
Example components in that repo: LiquidButton, LiquidToggle, LiquidSlider,
LiquidBottomTabs. Tutorials: glass bottom bar, interactive glass bottom
bar, glass bottom sheet, glass slider, smoother rounded corners.

## Global tokens
- Colours: white / light cool-grey background, near-black text, deep teal
  accent. No yellow, no orange, no warm beige palette.
- Dark theme: near-black background, off-white text, same teal accent.
- Radius: cards 24dp, sheets 28dp top corners, buttons/pills fully round.
- Motion: soft spring 250–350ms; controls fade ~200ms.
- Glass material (ON): backdrop blur + refraction + bright edge highlight
  + soft shadow, content visible through it.
- Simple material (OFF): solid surface colour (white in light theme,
  #1C1C1F in dark) or flat translucent, 1dp subtle border, same shadow.

## Elements

### 1. Bottom navigation bar (Home · Movies · Reels · Folders)
- Floating pill, margins from screen edges, content scrolls underneath.
- ON: LiquidBottomTabs pattern, glass pill, selected tab teal icon+label
  with a soft glass highlight bubble that slides between tabs.
- OFF: solid white/dark pill, selected tab teal, no blur.

### 2. Player pill buttons (Reframe · Audio · Subtitles · More)
- Small floating pills over the movie, icon + short label.
- ON: glass pills, white text/icon, refraction over the film.
- OFF: dark translucent solid pills, white text/icon.

### 3. Play / pause button
- Large circle centre of player, appears on tap, fades out.
- ON: glass circle, white play/pause icon.
- OFF: dark translucent solid circle, white icon.

### 4. Seek bar
- Thick rounded track, large thumb, time labels, thumbnail preview while
  dragging, +10s/−10s ripple on double-tap.
- ON: glass track background, teal progress fill, glass thumb.
- OFF: grey track, teal progress fill, solid white thumb with shadow.
- Glass slider pattern from Backdrop tutorials is the reference.

### 5. Volume / brightness indicators
- Vertical slim pill at screen edge while swiping.
- ON: glass pill, teal level fill.
- OFF: dark translucent pill, teal level fill.

### 6. Bottom sheets (Audio, Subtitles, Reframe, More, File info, Delete)
- Slide up, 28dp top corners, drag handle, drag down / tap outside to
  dismiss, movie keeps playing dimmed behind.
- ON: glass sheet over the dimmed content.
- OFF: solid white/dark sheet.
- Selected option row: teal-tinted background + check, both states.

### 7. Toggle switch (Settings, incl. Liquid Glass on/off itself)
- Large rounded toggle, animated thumb.
- ON: LiquidToggle pattern, glass track, teal when on.
- OFF: flat track, teal when on, grey when off.
- Note: the Liquid Glass toggle itself always renders in the current
  state; flipping it re-renders all elements immediately.

### 8. Slider (speed, audio delay, subtitle size, follow strength)
- ON: LiquidSlider pattern, glass thumb/track.
- OFF: flat teal track, solid thumb.

### 9. Buttons (primary, secondary, destructive)
- Primary: teal pill, white text (same in both states; glass optional
  only when floating over content).
- Secondary floating (search, import, share, more): ON glass circle,
  OFF solid circle with border.
- Destructive (delete): red pill in a sheet, both states.

### 10. Cards (movie, continue watching, folder row, reel thumbnail)
- Cards themselves are content, not glass: solid surface, 24dp radius,
  thumbnail/poster, title, badges (1080p, Dual audio, Plays smoothly).
- Badges floating on thumbnails: ON small glass pill, OFF dark
  translucent pill, white text both states.
- Long-press lifts card + floating menu: ON glass menu, OFF solid menu.

### 11. Search bar
- Rounded pill at top of Movies/Folders.
- ON: glass pill over scrolling content.
- OFF: light grey solid pill.

### 12. Toast / confirmation pill
- Small floating pill bottom centre, auto-fade ("Subtitle added").
- ON: glass pill. OFF: dark solid pill. White text both states.

### 13. Mini-player pill
- Floating above bottom navigation when player is minimised; tap expands.
- ON: glass pill with thumbnail, title, play/pause.
- OFF: solid pill, same layout.

### 14. Progress indicators (Reels slim line, continue-watching bar)
- Teal fill on grey/glass track; identical in both states except track
  material follows the surface it sits on.

## Rules for builders
1. Build each element once as a shared component with a `glass: Boolean`
   parameter driven by the Settings toggle. Never fork layouts per state.
2. Default is Glass ON for every user and every phone. No automatic
   disabling based on device power; the Settings toggle is the only switch.
3. Glass only on small floating surfaces (nav, pills, sheets, menus) —
   never full-screen over the playing movie.
4. Text on glass must stay readable: add slight darkening behind white
   text when the backdrop is bright.
5. New element needed? Add it to this file first (both states), then build.
