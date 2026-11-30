# Keyboard interaction upgrades — development log

Base: `837a97f` (`fix/password-literal-mode`), branch `feature/keyboard-interaction-upgrades`.

## Implemented increments

- `e283602`: grouped tone and mixed-tone emoji variants and added an exact-sequence long-press menu. `EmojiVariants`, `EmojiCatalog`, `KeyboardPicker`; unit tests and data notes.
- `c0322a1`: offline emoji search and a shared query-only instance of the active themed keyboard layout. `EmojiSearch`, `PickerQueryKeyboard`, `KeyboardPicker`, `UnicodePanel`, and picker factory in `LatinIME`.
- `4e1152a`: bounded (24), persistent exact-variant recents with clearing, move-to-front, successful-selection-only recording, and sensitive/no-learning editor exclusions. `EmojiRecents`, `KeyboardPicker`, `LatinIME`.
- `1e1efc3`: radial punctuation selection during regular typing using the existing hold/cancel interaction with independent radial geometry and drawing. `ArabicKeyPopup`, `RadialSelection`, `RadialChoiceView`, `LatinIME`. Latin period opens the ring; Arabic comma opens localized punctuation; Arabic period keeps its existing diacritic strip.
- `51da849`: structurally verified neutral/gender grouping, catalog accessibility coverage, query cancellation/header layout, picker dismissal and lifecycle safeguards.
- `6f453e7`: pinned English CLDR 49 annotations and derived annotations, generated keyword table for all 3,972 entries, offline lookup, reproducible import and packaged license.
- Final refinements: second symbol page for query keyboards and guarded picker insertions after dismissal.

## Architecture and data

The picker owns its query listener and never obtains or writes an external `InputConnection` during query entry. Only selecting a result uses the existing picker insertion path. A fresh keyboard instance is created from the active language/layout and theme, not shared with the ordinary gesture view; there is no query-mode word recognition or dictionary learning. Password routing and editor policy are retained; no new password-field gestures were introduced.

Variant grouping uses pinned Unicode Emoji 18.0 names and exact stored sequences, with explicit skin-tone suffixes and a structurally checked neutral relationship for gender variants. Unmatched entries remain standalone. No runtime external dependencies were added. The existing Unicode data generator is unchanged; a separate CLDR 49 importer pins SHA-256 checksums of the two source XML files. See `tools/emoji/README.md` for regeneration and licenses.

The [AndroidX Emoji2 picker documentation](https://developer.android.com/jetpack/androidx/releases/emoji2) describes variant and recent selection support. Retaining our existing picker avoids introducing an additional library and retains the existing bundled Unicode version and font, custom emoticons, and Unicode-panel integration. [UTS #51](https://www.unicode.org/reports/tr51/) and the [Unicode 18.0 emoji files](https://www.unicode.org/Public/18.0.0/emoji/) describe the sequence sources. The [CLDR 49 release](https://cldr.unicode.org/downloads/cldr-49) supplies the English search annotations.

## Verification

Each increment was built and tested using `JAVA_HOME="$(mise where java@17)" ./gradlew assembleDebug testDebugUnitTest --offline` before committing. Final suite: 11 tests, zero failures/errors, including existing editor classification, variants (including full-catalog reachability), search, recents serialization and radial target/center/cancellation geometry. Verified `Engine.java`, `Matcher.java`, `Trace.java`, and `EditorInputPolicy.java` are byte-for-byte unchanged relative to `837a97f`. No Android device or emulator was listed by ADB.

Final debug APK: `app/build/outputs/apk/debug/RatsKey-debug.apk` (~15 MiB)

SHA-256: `a08bf2dc0fdd675b64af898bdf22841955837deb7abe3a5b59c9cb9e3078e198`

## Limitations and device acceptance checklist

- Password interaction remains unchanged; new radial punctuation is restricted to regular typing. Verify password classification, literal insertion, no candidates/autocorrection/learning, and previous alternate behavior in password editors.
- Touch interactions, visual positioning, rotation, and end-to-end IME routing still require device confirmation. Test a quick period tap, stationary long hold and release, slide to every ring item, slide outside to cancel, a second finger arriving during hold, and existing two-finger gestures before and after a popup. Test Arabic comma and existing Arabic period diacritics.
- Query entry uses tap typing with the active keyboard layout/theme, no gesture recognition, and results after explicit Search/Enter rather than a live results overlay. Check each symbol page, shift, backspace, cancellation, language/theme, and switching host editors during a query. Test Unicode queries like `U+03C0` and emoji names, keywords and exact code sequences. Confirm query input never appears in the active app; only deliberately selected results are inserted.
- Long-press thumbs up, mixed-tone handshake, gendered workers and runners; verify exact sequence output. Confirm unrelated family sequences remain accessible. Search for a variant name and choose the exact variant in the group menu.
- Select, repeat, restart and clear recents. In a no-learning editor ensure recents are hidden and no selections are stored.
- Verify the established two-finger gesture behavior and candidate scoring on device, including multilingual text; source equality is not a substitute for touch/device regression testing.

## Second revision — device feedback

- `abfedd3`: removed the independent radial-selection implementation and restored the original Arabic alternate popup. The existing punctuation hold display now draws theme-aware labels and highlights the result of the original direction calculation; pointer handling, thresholds, release interpretation and punctuation mappings are unchanged. Verified `calcSweepDirection` and `handleSweepFunction` are textually identical to the baseline.
- `48a6302`: relationship variants now use a canonical couple/kiss/family/holding-hands group, and tone descriptors embedded before other attributes are removed when identifying the unmodified base. Full-catalog test verifies all 3,972 entries are reachable exactly once and there are no multi-code-point skin-tone variants in the main grid. There are now 1,752 base tiles; the couple-with-heart and kiss groups each contain 104 exact sequences (including their base), and family contains 30.
- Live search revision: the original query-only themed keyboard now has a single toolbar with a keyboard exit icon, query text, and horizontally scrollable live result tiles (up to 80 preview matches; Enter opens the full grid). Emoji tiles support long-press alternatives in the toolbar; selecting a live tile keeps search open. Unicode preview lookup runs off the UI thread and discards stale results. The keyboard icon cancels and clears the query. Removed the separate Clear, Cancel and Search buttons. Styled the emoji search entry to match the keyboard palette.

This revision supersedes the earlier radial mechanism and the earlier search-after-submit-only limitation. The original gesture engine and password classification remain unchanged. Device verification is still pending: test original period hold/slides, all five visual directions, quick tap and ordinary two-finger swipes; test live emoji/Unicode results, horizontal scrolling, Enter, variant long-press, selection, and the keyboard exit icon.

Final revision APK SHA-256: `01fdf6bb537f8f2d188e90e1785911c68254d14e0e0ea5e8f6046959000ee631`. Full debug build and 11 unit tests passed; APK signature verified.
