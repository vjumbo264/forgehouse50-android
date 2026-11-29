# FORGEHOUSE 50: READER UI REDESIGN (section `reader_ui_nov29`)

Condensed copy of the task prompt Victor issued on Nov 29, 2026 (credentials intentionally omitted; never store secrets in the repo).

Scope: ONLY the Reader screen and its audio player. Queue u0..u7:
- u0 Orientation: map in docs/READER_UI_MAP.md, regression guard tests for the completion gate (5 min AND real user scroll to end; programmatic scroll never counts).
- u1 Smooth progress with the OFFICIAL Material 3 Expressive LinearWavyProgressIndicator (no custom drawing), derivedStateOf + animateFloatAsState, thin full-width line pinned to the top of the reading area, visible even when bars hide, respects remove-animations.
- u2 Immersive layout: edge-to-edge reading, one slim top bar (back, "Acts 12 · 1/5" title, KJV chip, more button), auto-hide on user scroll (never on programmatic jumps), Reader modal sheet (day switcher, chapter list with checks, verses/chapters left, Aa, notes, audio entry). Chrome <= ~15% height when shown.
- u3 Bottom bar: compact opaque floating bar (56dp, 16dp sides, 12dp bottom, 28dp corners): time ring + "4:43 left", Mark complete button; disabled helper shows only the missing part; enabled bar never auto-hides; completed state shows "Day N complete" + existing quiz/next-day flow.
- u4 Movable audio: 48dp draggable bubble snapping to left/right edge, position remembered per orientation, never covers Mark complete; tap expands to ~300dp mini-player card (title, wavy seek slider, times, play/pause, -10s/+10s, speed chip 0.75/1/1.25/1.5, minimize, close, download/progress/error/resume rows). Audio rules unchanged (KJV/NIV/TLB/GW/VOICE, manual download, foreground only, stops at chapter end, no auto-advance/scroll, no reading credit).
- u5 Typography: readable serif/chosen typeface, line height 1.5-1.6, AA contrast, intros small italic secondary colour, quiet attribution footer once at the end of the day.
- u6 Transitions/performance: 200-300 ms springs, stable keys, timer ticks must not recompose verse items, respect reduce-motion.
- u7 Screenshot tests in Actions (1080x2400 and 720x1440, font 1.0/1.3, light/dark, all states), PNGs in docs/screenshots/reader/, held (never `everyone`) signed release, What's new text, state/docs updates.

Out of scope: points, install/update, login, chat, notifications, offline mode, backend, other screens, themes, reading rules, releasing to everyone, ForgeBuild bridge.
Signing: certificate SHA-256 80:DA:9D:1C:...:03:F0, same applicationId, increasing versionCode, earlier releases never touched.
