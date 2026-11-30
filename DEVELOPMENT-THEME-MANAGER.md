# Theme Manager and gradients

Branch: `feature/theme-manager`, based on merged `main` at `411a353`.

## Implementation

- `f241257`: consolidated the two appearance entries into Appearance & Themes. Built-in themes remain selectable; custom profiles can be created, edited, renamed, duplicated, activated, reset, and deleted. Three custom profiles are seeded on first use. Legacy custom colors are migrated into the first profile and the active legacy selection is preserved. Editing an inactive profile never changes the current keyboard; deleting an active profile activates Graphite.
- Gradient milestone: native linear and radial shader rendering for deck, key faces and modifier faces, with stored angle, radial center and radius, 2–12 stops, stop opacity and adjustable interior positions, reverse/add/remove controls. A key gradient can be per key or continuous across the whole field; a configured modifier gradient overrides the common gradient. Pressed keys retain their independent solid feedback color. Shader caches are invalidated by palette/geometry changes. The same profile appearance flows into picker and toolbar surfaces, with preview tabs for keyboard, picker, search and punctuation.
- Profiles persist in local preferences under independent UUIDs, including an immutable reset baseline. Only the active profile is mirrored into the legacy global palette fields that the IME reads. Built-in bitmap-backed themes remain intact; duplicating one uses a matching editable color approximation rather than cloning the original texture artwork.

## Verification

Build: `JAVA_HOME="$(mise where java@17)" ./gradlew assembleDebug testDebugUnitTest --offline` succeeded. All 16 unit tests passed, including 5 new tests covering profile migration/activation/deletion/duplication and gradient serialization, stop editing and geometry. `Engine.java`, `Matcher.java`, `Trace.java` and `EditorInputPolicy.java` are unchanged from base. Changes in `LatinIME.java` only assign gradient backgrounds to existing appearance views.

Debug APK: `app/build/outputs/apk/debug/RatsKey-debug.apk`
SHA-256: `8e184b3384ed8d145832ab3a5f1e993a8fc001932e58583b927f2840fb519ad1`

## Device acceptance checks

No Android device or emulator was attached during development; these checks remain pending.

1. Upgrade an existing installation with an active legacy custom palette. Confirm it appears in the first custom profile unchanged and remains active.
2. Activate each built-in and a custom profile. Edit and save another profile while the first remains active; verify persistence after restarting the app. Duplicate, rename, reset and delete profiles; deleting an active profile should select Graphite.
3. Configure solid, linear and radial fills independently for background, regular keys and modifier keys. Adjust angle, radial coordinates/radius, color stop count, opacity, position, and reverse. Confirm cancel discards draft changes and Save retains them. Verify both individual key and across-all-keys rendering, with a separate modifier gradient override. Pressed-key feedback remains visible.
4. Check keyboard/picker/search/punctuation previews, rotation, keyboard height changes, theme switching, dark/light palettes and text contrast. The enhanced theme previews are illustrative; the actual keyboard preview uses the same painter as the keyboard.
5. Repeat ordinary tap and two-finger gesture typing, picker search, punctuation swipes and password privacy regression checks.
