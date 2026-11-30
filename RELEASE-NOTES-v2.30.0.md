# RatsKey v2.30.0

RatsKey's first officially signed GitHub release brings several improvements to the existing two-finger gesture keyboard, without replacing its recognition engine.

## What's new

- **Appearance & Themes:** one unified manager for built-in themes and independent custom profiles. Create, rename, duplicate, reset, activate or delete a profile; edit colors without changing the active keyboard.
- **Gradients and previews:** optional linear and radial fills for the keyboard background, keys and modifier keys. Adjust angle, center, radius, colors, stops, opacity and individual-key or shared scope. Preview the keyboard, picker, search and punctuation appearance.
- **Emoji picker:** grouped skin-tone, gender and relationship variants, long-press alternatives, exact-sequence recents and offline search using Unicode CLDR annotations.
- **Live Unicode and emoji search:** type with the full-sized keyboard, browse matches in a scrolling toolbar, and press Enter for the full results grid. Search input is isolated from the receiving app.
- **Punctuation:** themed visual feedback for the existing directional period gestures.
- **Password mode:** literal input and protection against word recognition, autocorrection and personalized learning in password fields.

## Installation

Download the signed `RatsKey-v2.30.0.apk` from the release assets and install it on Android 6.0 or later. Enable RatsKey in Android's keyboard settings, then select it as your input method.

The public package is `com.ratskey.keyboard`; development builds with the `.debug` suffix can coexist. If an older build with the public package was installed using a different signing key, Android may require that build to be uninstalled before installing this release. Back up any important app settings first.

The original two-finger recognition, scoring and ranking engine remains unchanged. The release is offline-capable.
